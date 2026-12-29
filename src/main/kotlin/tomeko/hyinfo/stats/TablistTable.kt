package tomeko.hyinfo.stats

import kotlin.math.ceil
import kotlin.math.floor

class TablistTable<P, T>(
    private val canvas: Canvas<P, T>
) {
    companion object {
        const val STARS = 0
        const val NAME = 1
        const val SCORE = 2
        const val KDR = 3
        const val WLR = 4

        private const val COLUMNS = 5

        private const val LINE_HEIGHT = 9
        private const val PAD = 3
        private const val GAP = 4
        private const val HEAD = 10
        private const val PING = 13
        private const val TABLE_GAP = 6
        private const val PING_GAP = 6
        private const val TOP = 10
        private const val MARGIN = 10

        private const val TEXT_COLOR = -1
        private const val SPECTATOR_COLOR = 0x90FFFFFF.toInt()

        private fun height(lines: List<*>?): Int =
            lines?.let { it.size * LINE_HEIGHT + 1 } ?: 0

        private fun perTable(rows: Int, tables: Int): Int =
            (rows + tables - 1) / tables
    }

    interface Canvas<P, T> {
        var style: TablistStyle

        fun width(text: T): Int

        fun literal(text: String): T

        fun text(text: T, x: Int, y: Int, color: Int)

        fun panel(left: Int, top: Int, right: Int, bottom: Int, color: Int, bounds: IntArray)

        fun row(
            left: Int, top: Int, right: Int, bottom: Int, color: Int,
            bounds: IntArray, radius: Int
        )

        fun latency(player: P): Int

        fun badgeWidth(player: P): Int

        fun badges(player: P, x: Int, y: Int, color: Int)

        fun head(player: P, x: Int, y: Int)

        fun push(x: Float, y: Float, scale: Float)

        fun pop()

        fun enableClip(left: Int, top: Int, right: Int, bottom: Int)

        fun disableClip()
    }

    fun interface PingPainter<P> {
        fun draw(player: P, x: Int, y: Int, width: Int)
    }

    class Row<P, T>(
        val player: P,
        val cells: Array<T?>,
        val spectator: Boolean
    )

    private val widths = IntArray(COLUMNS)
    private var badgeWidths = IntArray(0)
    private var tableWidth = 0
    private var pingWidth = 0
    private var style = TablistStyle()

    private var rowStep = 11
    private var textOffset = 1

    private val rowBounds = IntArray(4)
    private var rowRadius = 0

    fun draw(
        rows: List<Row<P, T>>,
        titles: Array<T?>,
        headerLines: List<T>?,
        footerLines: List<T>?,
        ping: PingPainter<P>,
        screenWidth: Int,
        screenHeight: Int
    ) {
        if (rows.isEmpty()) return

        style = VanillaHudCompat.current()
        canvas.style = style
        rowStep = if (style.hud != null) 9 else 11
        textOffset = if (style.hud != null) 0 else 1

        val header = headerLines.takeIf { style.showHeader }
        val footer = footerLines.takeIf { style.showFooter }

        measure(rows, titles)

        val maxWidth = maxOf(1, screenWidth - 2 * MARGIN)
        val headerHeight = height(header)
        val footerHeight = height(footer)
        val maxHeight = maxOf(1, screenHeight - TOP - MARGIN - headerHeight - footerHeight)

        var tables = 1
        var scale = 0f
        val minScale = 0.65f
        var fallbackTables = 1
        var fallbackScale = 0f

        for (count in 1..rows.size) {
            val width = count * tableWidth + (count - 1) * TABLE_GAP
            val tableHeight = (perTable(rows.size, count) + 1) * rowStep
            val fit = minOf(1f, maxWidth.toFloat() / width, maxHeight.toFloat() / tableHeight)

            if (fit > fallbackScale) {
                fallbackScale = fit
                fallbackTables = count
            }
            if (fit >= minScale && fit > scale) {
                scale = fit
                tables = count
            }
        }

        if (scale == 0f) {
            scale = fallbackScale
            tables = fallbackTables
        }


        val rowsPerTable = perTable(rows.size, tables)
        val bodyWidth = tables * tableWidth + (tables - 1) * TABLE_GAP
        val bodyHeight = ceil((rowsPerTable + 1) * rowStep * scale).toInt()

        val panelWidth = maxOf(ceil(bodyWidth * scale).toInt(), widest(header), widest(footer))
        val center = screenWidth / 2
        val left = center - panelWidth / 2 - 4
        val right = center + panelWidth / 2 + 4

        VanillaHudCompat.setWidth(style, right - left)

        val bodyTop = TOP - 1 + headerHeight
        val bodyBottom = bodyTop + bodyHeight + 1
        val hasHeader = header != null && style.headerColor ushr 24 != 0
        val hasFooter = footer != null && style.footerColor ushr 24 != 0

        val panelTop = if (hasHeader) TOP - 1 else bodyTop
        val panelBottom = if (hasFooter) bodyBottom + footerHeight else bodyBottom
        val panelBounds = intArrayOf(left, panelTop, right, panelBottom)

        val slide = VanillaHudCompat.slideFraction(style)
        if (slide != null) {
            val fullHeight = bodyBottom + footerHeight - (TOP - 1)
            canvas.disableClip()
            canvas.enableClip(left, TOP - 1, right, TOP - 1 + ceil(fullHeight * slide).toInt())
        }

        if (hasHeader) canvas.panel(left, TOP - 1, right, bodyTop, style.headerColor, panelBounds)
        if (style.bodyColor ushr 24 != 0) {
            canvas.panel(left, bodyTop, right, bodyBottom, style.bodyColor, panelBounds)
        }
        if (hasFooter) canvas.panel(left, bodyBottom, right, bodyBottom + footerHeight, style.footerColor, panelBounds)

        drawCentered(header, center, TOP)

        val originX = center - bodyWidth * scale / 2f
        val originY = TOP + headerHeight

        rowBounds[0] = floor((left - originX) / scale).toInt()
        rowBounds[1] = floor((panelTop - originY) / scale).toInt()
        rowBounds[2] = ceil((right - originX) / scale).toInt()
        rowBounds[3] = ceil((panelBottom - originY) / scale).toInt()
        rowRadius = ceil(style.radius / scale).toInt()

        canvas.push(originX, originY.toFloat(), scale)

        for (table in 0 until tables) {
            val x = table * (tableWidth + TABLE_GAP)

            drawTitles(titles, x)

            val end = minOf(rows.size, (table + 1) * rowsPerTable)

            for (i in table * rowsPerTable until end) {
                drawRow(rows[i], badgeWidths[i], x, (i - table * rowsPerTable + 1) * rowStep, ping)
            }
        }

        canvas.pop()

        drawCentered(footer, center, bodyBottom + 1)

        if (slide != null) {
            canvas.disableClip()
            canvas.enableClip(-10000, -10000, 10000, 10000)
        }
    }

    private fun measure(
        rows: List<Row<P, T>>,
        titles: Array<T?>
    ) {
        pingWidth = when {
            !style.showPing -> 0
            style.numberPing && !style.smallPing -> maxOf(PING, canvas.width(canvas.literal("999")) + 3)
            else -> PING
        }
        tableWidth = if (pingWidth == 0) 0 else pingWidth + PING_GAP
        badgeWidths = IntArray(rows.size) { canvas.badgeWidth(rows[it].player) }

        for (column in 0 until COLUMNS) {
            var widest = 0

            for ([i, row] in rows.withIndex()) {
                val cell = row.cells[column] ?: continue
                val badges = if (column == NAME) badgeWidths[i] else 0
                widest = maxOf(widest, canvas.width(cell) + badges)
            }

            if (widest > 0 && titles[column] != null) {
                widest = maxOf(widest, canvas.width(titles[column]!!))
            }

            if (widest > 0 && column == NAME && style.showHead) {
                widest += HEAD
            }

            widths[column] = if (widest == 0) 0 else widest + 2 * PAD

            if (widths[column] > 0) {
                tableWidth += widths[column] + GAP
            }
        }
    }

    private fun background(x: Int, y: Int) {
        if (style.rowColor ushr 24 == 0) return
        canvas.row(x, y, x + tableWidth, y + rowStep - 1, style.rowColor, rowBounds, rowRadius)
    }

    private fun drawTitles(titles: Array<T?>, x: Int) {
        background(x, 0)

        var currentX = x

        for (column in 0 until COLUMNS) {
            if (widths[column] == 0) continue

            drawCell(column, titles[column], currentX, textOffset, TEXT_COLOR, 0)
            currentX += widths[column] + GAP
        }
    }

    private fun drawRow(
        row: Row<P, T>,
        badgeWidth: Int,
        x: Int,
        y: Int,
        ping: PingPainter<P>
    ) {
        background(x, y)

        val color = if (row.spectator) SPECTATOR_COLOR else TEXT_COLOR
        val textY = y + textOffset
        var currentX = x

        for (column in 0 until COLUMNS) {
            if (widths[column] == 0) continue

            var offset = 0
            if (column == NAME) {
                if (style.showHead) canvas.head(row.player, currentX + PAD, textY)
                if (badgeWidth > 0) {
                    canvas.badges(row.player, currentX + PAD + if (style.showHead) HEAD else 0, textY, color)
                    offset = badgeWidth
                }
            }

            drawCell(column, row.cells[column], currentX, textY, color, offset)
            currentX += widths[column] + GAP
        }

        if (pingWidth > 0) drawPing(row.player, x + tableWidth - pingWidth, textY, ping)
    }

    private fun drawPing(player: P, x: Int, y: Int, bars: PingPainter<P>) {
        if (!style.numberPing) {
            bars.draw(player, x, y, pingWidth)
            return
        }

        val latency = canvas.latency(player)
        if (VanillaHudCompat.hidesPing(style, latency)) return

        val text = canvas.literal(latency.toString())
        val color = VanillaHudCompat.pingColor(style, latency)
        val right = x + pingWidth - 1

        if (style.smallPing) {
            canvas.push(right - canvas.width(text) / 2f, y + 2f, 0.5f)
            canvas.text(text, 0, 0, color)
            canvas.pop()
        } else {
            canvas.text(text, right - canvas.width(text), y, color)
        }
    }

    private fun drawCell(
        column: Int,
        text: T?,
        x: Int,
        y: Int,
        color: Int,
        offset: Int
    ) {
        if (text == null) return

        val textX = if (column == NAME) {
            x + PAD + (if (style.showHead) HEAD else 0) + offset
        } else {
            x + widths[column] - PAD - canvas.width(text)
        }

        canvas.text(text, textX, y, color)
    }

    private fun drawCentered(lines: List<T>?, center: Int, y: Int) {
        if (lines == null) return

        var currentY = y

        for (line in lines) {
            canvas.text(line, center - canvas.width(line) / 2, currentY, TEXT_COLOR)
            currentY += LINE_HEIGHT
        }
    }

    private fun widest(lines: List<T>?): Int = lines?.maxOfOrNull { canvas.width(it) } ?: 0
}