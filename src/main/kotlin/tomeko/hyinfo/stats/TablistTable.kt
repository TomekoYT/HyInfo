package tomeko.hyinfo.stats

import kotlin.math.ceil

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

        private const val ROW_STEP = 11
        private const val LINE_HEIGHT = 9
        private const val PAD = 3
        private const val GAP = 4
        private const val HEAD = 10
        private const val PING = 13
        private const val TABLE_GAP = 6
        private const val PING_GAP = 6
        private const val TOP = 10
        private const val MARGIN = 10

        private const val PANEL_COLOR = 0x80000000.toInt()
        private const val ROW_COLOR = 0x20FFFFFF
        private const val TEXT_COLOR = -1
        private const val SPECTATOR_COLOR = 0x90FFFFFF.toInt()

        private fun height(lines: List<*>?): Int =
            lines?.let { it.size * LINE_HEIGHT + 1 } ?: 0

        private fun perTable(rows: Int, tables: Int): Int =
            (rows + tables - 1) / tables
    }

    interface Canvas<P, T> {
        fun width(text: T): Int

        fun text(text: T, x: Int, y: Int, color: Int)

        fun fill(left: Int, top: Int, right: Int, bottom: Int, color: Int)

        fun head(player: P, x: Int, y: Int)

        fun push(x: Float, y: Float, scale: Float)

        fun pop()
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
    private var tableWidth = 0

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

        measure(rows, titles)

        val maxWidth = maxOf(1, screenWidth - 2 * MARGIN)
        val textHeight = height(headerLines) + height(footerLines)
        val maxHeight = maxOf(1, screenHeight - TOP - MARGIN - textHeight)

        var tables = 1
        var scale = 0f

        for (count in 1..rows.size) {
            val width = count * tableWidth + (count - 1) * TABLE_GAP
            val tableHeight = (perTable(rows.size, count) + 1) * ROW_STEP

            val fit = minOf(
                1f,
                minOf(
                    maxWidth.toFloat() / width,
                    maxHeight.toFloat() / tableHeight
                )
            )

            if (fit > scale) {
                scale = fit
                tables = count
            }
        }

        val rowsPerTable = perTable(rows.size, tables)
        val bodyWidth = tables * tableWidth + (tables - 1) * TABLE_GAP
        val bodyHeight = ceil(
            (rowsPerTable + 1) * ROW_STEP * scale
        ).toInt()

        val panelWidth = maxOf(
            ceil(bodyWidth * scale).toInt(),
            maxOf(widest(headerLines), widest(footerLines))
        )

        val center = screenWidth / 2

        canvas.fill(
            center - panelWidth / 2 - 4,
            TOP - 2,
            center + panelWidth / 2 + 4,
            TOP + textHeight + bodyHeight + 2,
            PANEL_COLOR
        )

        val y = drawCentered(headerLines, center, TOP)

        canvas.push(
            center - bodyWidth * scale / 2f,
            y.toFloat(),
            scale
        )

        for (table in 0 until tables) {
            val x = table * (tableWidth + TABLE_GAP)

            drawTitles(titles, x)

            val end = minOf(rows.size, (table + 1) * rowsPerTable)

            for (i in table * rowsPerTable until end) {
                drawRow(
                    rows[i],
                    x,
                    (i - table * rowsPerTable + 1) * ROW_STEP,
                    ping
                )
            }
        }

        canvas.pop()

        drawCentered(footerLines, center, y + bodyHeight)
    }

    private fun measure(
        rows: List<Row<P, T>>,
        titles: Array<T?>
    ) {
        tableWidth = PING + PING_GAP

        for (column in 0 until COLUMNS) {
            var widest = 0

            for (row in rows) {
                val cell = row.cells[column]
                if (cell != null) {
                    widest = maxOf(widest, canvas.width(cell))
                }
            }

            if (widest > 0 && titles[column] != null) {
                widest = maxOf(widest, canvas.width(titles[column]!!))
            }

            if (widest > 0 && column == NAME) {
                widest += HEAD
            }

            widths[column] = if (widest == 0) 0 else widest + 2 * PAD

            if (widths[column] > 0) {
                tableWidth += widths[column] + GAP
            }
        }
    }

    private fun drawTitles(titles: Array<T?>, x: Int) {
        canvas.fill(
            x,
            0,
            x + tableWidth,
            ROW_STEP - 1,
            ROW_COLOR
        )

        var currentX = x

        for (column in 0 until COLUMNS) {
            if (widths[column] == 0) continue

            drawCell(column, titles[column], currentX, 1, TEXT_COLOR)
            currentX += widths[column] + GAP
        }
    }

    private fun drawRow(
        row: Row<P, T>,
        x: Int,
        y: Int,
        ping: PingPainter<P>
    ) {
        val left = x

        canvas.fill(
            x,
            y,
            x + tableWidth,
            y + ROW_STEP - 1,
            ROW_COLOR
        )

        var currentX = x

        for (column in 0 until COLUMNS) {
            if (widths[column] == 0) continue

            if (column == NAME) {
                canvas.head(row.player, currentX + PAD, y + 1)
            }

            drawCell(
                column,
                row.cells[column],
                currentX,
                y + 1,
                if (row.spectator) SPECTATOR_COLOR else TEXT_COLOR
            )

            currentX += widths[column] + GAP
        }

        ping.draw(
            row.player,
            left + tableWidth - PING,
            y + 1,
            PING
        )
    }

    private fun drawCell(
        column: Int,
        text: T?,
        x: Int,
        y: Int,
        color: Int
    ) {
        if (text == null) return

        val textX = if (column == NAME) {
            x + PAD + HEAD
        } else {
            x + widths[column] - PAD - canvas.width(text)
        }

        canvas.text(text, textX, y, color)
    }

    private fun drawCentered(
        lines: List<T>?,
        center: Int,
        y: Int
    ): Int {
        if (lines == null) return y

        var currentY = y

        for (line in lines) {
            canvas.text(
                line,
                center - canvas.width(line) / 2,
                currentY,
                TEXT_COLOR
            )
            currentY += LINE_HEIGHT
        }

        return currentY + 1
    }

    private fun widest(lines: List<T>?): Int {
        var widest = 0

        if (lines != null) {
            for (line in lines) {
                widest = maxOf(widest, canvas.width(line))
            }
        }

        return widest
    }
}
