package tomeko.hyinfo.huds

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
//? if 1.8.9 {
import net.minecraft.client.Minecraft
import net.minecraft.scoreboard.IScoreObjectiveCriteria
import net.minecraft.scoreboard.ScorePlayerTeam
import net.minecraft.util.IChatComponent as Component
import net.minecraft.world.WorldSettings
//?} else {
/*import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.FormattedText
import net.minecraft.network.chat.Style
import net.minecraft.world.level.GameType
import net.minecraft.world.scores.DisplaySlot
import net.minecraft.world.scores.PlayerTeam
import net.minecraft.world.scores.ScoreHolder
import net.minecraft.world.scores.criteria.ObjectiveCriteria
import java.util.Optional
*///?}
import org.polyfrost.compose.composables.NodeBox
import org.polyfrost.compose.composables.NodeCanvas
import org.polyfrost.compose.composables.NodeColumn
import org.polyfrost.compose.composables.NodeMcText
import org.polyfrost.compose.composables.NodeRow
import org.polyfrost.compose.composables.PolyModifier
import org.polyfrost.compose.composables.absoluteAt
import org.polyfrost.compose.composables.padding
import org.polyfrost.compose.composables.size
import org.polyfrost.compose.layout.PolyInsets
import org.polyfrost.compose.mc.McFontQueue
import org.polyfrost.compose.render.FilterQuality
import org.polyfrost.compose.render.PolyColor
import org.polyfrost.oneconfig.api.config.v1.annotations.*
import org.polyfrost.oneconfig.api.hud.v1.Hud
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import tomeko.hyinfo.location.HypixelPackets
import tomeko.hyinfo.stats.TablistCells
import tomeko.hyinfo.stats.TablistTable
import tomeko.hyinfo.utils.Constants

class PlayerStatsHUD : Hud("${Constants.MOD_ID}_player_stats.json", "Hypixel Player Stats", Category.COMBAT) {
    private class Segment(val text: String, val color: Int?)

    private class Row(
        val cells: List<List<Segment>>,
        val ping: Int?,
        val spectator: Boolean,
        val skin: SkinId? = null
    )

    companion object {
        private const val COLUMNS = 5
        private const val COLUMN_GAP = 6f
        private const val ROW_GAP = 2f
        private const val HEAD_SIZE = 8f
        private const val LEGACY_CODES = "0123456789abcdef"
        private val LEGACY_RGB = intArrayOf(
            0xFF000000.toInt(), 0xFF0000AA.toInt(), 0xFF00AA00.toInt(), 0xFF00AAAA.toInt(),
            0xFFAA0000.toInt(), 0xFFAA00AA.toInt(), 0xFFFFAA00.toInt(), 0xFFAAAAAA.toInt(),
            0xFF555555.toInt(), 0xFF5555FF.toInt(), 0xFF55FF55.toInt(), 0xFF55FFFF.toInt(),
            0xFFFF5555.toInt(), 0xFFFF55FF.toInt(), 0xFFFFFF55.toInt(), 0xFFFFFFFF.toInt()
        )
        private const val SPECTATOR = 0x90FFFFFF.toInt()

        fun register() {
            PlayerFaces.register()
            HudManager.register(PlayerStatsHUD(), Constants.MOD_ID, Constants.MOD_ICON)
        }

        private fun addLegacy(out: MutableList<Segment>, text: String, base: Int? = null) {
            var color = base
            var start = 0
            var i = 0
            while (i < text.length) {
                if (text[i] != '§' || i + 1 >= text.length) {
                    i++
                    continue
                }
                if (i > start) out.add(Segment(text.substring(start, i), color))
                val code = text[i + 1].lowercaseChar()
                val index = LEGACY_CODES.indexOf(code)
                if (index >= 0) color = LEGACY_RGB[index] else if (code == 'r') color = base
                i += 2
                start = i
            }
            if (start < text.length) out.add(Segment(text.substring(start), color))
        }

        private fun legacy(text: String): List<Segment> =
            mutableListOf<Segment>().also { addLegacy(it, text) }

        private fun segments(component: Component?): List<Segment> {
            if (component == null) return emptyList()
            //? if 1.8.9 {
            return legacy(component.formattedText)
            //?} else {
            /*val out = mutableListOf<Segment>()
            //? if >=26.4
            //component.visitUnbounded({ style, text ->
                //? else
                component.visit(FormattedText.StyledContentConsumer<Unit> { style, text ->
                addLegacy(out, text, style.color?.let { 0xFF000000.toInt() or it.value })
                Optional.empty()
            }, Style.EMPTY)
            return out
            *///?}
        }

        private fun example(stars: String, name: String, hp: Int, kdr: String, wlr: String, ping: Int) =
            Row(listOf(stars, name, "§e$hp", kdr, wlr).map(::legacy), ping, false)

        private val EXAMPLE = listOf(
            example("§6[312✫]", "§cPlayerOne", 20, "§63.41", "§f1.20", 40),
            example("§7[12✫]", "§9PlayerTwo", 14, "§70.62", "§70.30", 180),
            example("§c[640✫]", "§aPlayerThree", 7, "§c6.80", "§63.05", 90)
        )
    }

    @Switch(title = "Show Titles", description = "Show the column names.")
    var showTitles = true

    @Switch(title = "Show Player Head", description = "Show each player's skin face next to their name.")
    var showHead = true

    @Switch(title = "Show Ping", description = "Show each player's connection bars.")
    var showPing = true

    @Slider(
        title = "Max Players Shown",
        description = "The most players the HUD will list at once.",
        min = 1f, max = 80f, step = 1f
    )
    var maxPlayers = 16f

    private var rowsState: MutableState<List<Row>> = mutableStateOf(EXAMPLE)

    //? if 1.8.9 {
    private fun collect(): List<Row> {
        if (!HypixelPackets.onHypixel) return emptyList()
        val mc = Minecraft.getMinecraft()
        val world = mc.theWorld ?: return emptyList()
        val connection = mc.thePlayer?.sendQueue ?: return emptyList()
        val scoreboard = world.scoreboard
        val objective = scoreboard.getObjectiveInDisplaySlot(0)
        val hearts = objective?.renderType == IScoreObjectiveCriteria.EnumRenderType.HEARTS
        var hasStats = false

        val rows = connection.playerInfoMap
            .sortedWith(
                compareBy(
                    { it.gameType == WorldSettings.GameType.SPECTATOR },
                    { it.playerTeam?.registeredName ?: "" },
                    { it.gameProfile.name })
            )
            .take(maxPlayers.toInt())
            .map { info ->
                val cells = TablistCells.cells(info.gameProfile.id)
                if (cells.any { it != null }) hasStats = true

                val spectator = info.gameType == WorldSettings.GameType.SPECTATOR
                val player = info.gameProfile.name
                val name = info.displayName?.formattedText
                    ?: ScorePlayerTeam.formatPlayerName(info.playerTeam, player)
                val score = if (objective != null && !spectator && scoreboard.entityHasObjective(player, objective)) {
                    (if (hearts) "§c" else "§e") + scoreboard.getValueFromObjective(player, objective).scorePoints
                } else ""

                Row(
                    listOf(segments(cells[0]), legacy(name), legacy(score), segments(cells[1]), segments(cells[2])),
                    info.responseTime,
                    spectator,
                    info.locationSkin
                )
            }
        return if (hasStats) rows else emptyList()
    }
    //?} else {
    /*private fun collect(): List<Row> {
        if (!HypixelPackets.onHypixel) return emptyList()
        val mc = Minecraft.getInstance()
        val level = mc.level ?: return emptyList()
        val connection = mc.connection ?: return emptyList()
        val scoreboard = level.scoreboard
        val objective = scoreboard.getDisplayObjective(DisplaySlot.LIST)
        val hearts = objective?.renderType == ObjectiveCriteria.RenderType.HEARTS
        var hasStats = false

        val rows = connection.listedOnlinePlayers
            .sortedWith(
                compareBy(
                    { -it.tabListOrder },
                    { it.gameMode == GameType.SPECTATOR },
                    { it.team?.name ?: "" },
                    { it.profile.name.lowercase() })
            )
            .take(maxPlayers.toInt())
            .map { info ->
                val cells = TablistCells.cells(info.profile.id)
                if (cells.any { it != null }) hasStats = true

                val spectator = info.gameMode == GameType.SPECTATOR
                val name = info.tabListDisplayName
                    ?: PlayerTeam.formatNameForTeam(info.team, Component.literal(info.profile.name))
                val points = if (objective != null && !spectator) {
                    scoreboard.getPlayerScoreInfo(ScoreHolder.fromGameProfile(info.profile), objective)
                } else null
                val score = if (points != null) (if (hearts) "§c" else "§e") + points.value() else ""

                //? if >=26.4
                //PlayerFaces.remember(info.skin.body())

                Row(
                    listOf(segments(cells[0]), segments(name), legacy(score), segments(cells[1]), segments(cells[2])),
                    info.latency,
                    spectator,
                    info.skin.body().texturePath()
                )
            }
        return if (hasStats) rows else emptyList()
    }
    *///?}

    private fun titles(): Row {
        val titles = arrayOfNulls<String>(COLUMNS)
        titles[TablistTable.STARS] = if (HypixelPackets.inDuels) "Division" else "Stars"
        titles[TablistTable.NAME] = "Name"
        titles[TablistTable.SCORE] = "HP"
        titles[TablistTable.KDR] = if (HypixelPackets.inBedwars) "FKDR" else "KDR"
        titles[TablistTable.WLR] = "WLR"
        return Row(titles.map { legacy(it.orEmpty()) }, null, false)
    }

    init {
        padLeft = 4f
        padRight = 4f
        padTop = 4f
        padBottom = 4f
        staticWidth = false
    }

    override val description: String = "The tablist's stats list, always on screen."

    override fun update(): Boolean {
        rowsState.value = if (!isReal || HudManager.isEditing) {
            EXAMPLE.map { Row(it.cells, it.ping, it.spectator, it.skin) }
        } else collect()
        return true
    }

    override fun updateFrequency(): Long = 100_000_000L

    override fun setup() {
        super.setup()
        update()
    }

    override fun hasBackground(): Boolean = rowsState.value.isNotEmpty()

    @Composable
    override fun Content() {
        val players = rowsState.value
        if (players.isEmpty()) return

        val rows = if (showTitles) listOf(titles()) + players else players
        val scale = textScale
        val color = PolyColor(textColor, textChroma, textChromaSpeed)
        val shadow = showShadow
        val height = McFontQueue.measureTextHeight(scale)

        NodeBox(modifier = hudBackground().padding(PolyInsets(padLeft, padTop, padRight, padBottom))) {
            NodeRow(gap = COLUMN_GAP * scale) {
                for (column in 0 until COLUMNS) {
                    // Like the tablist, leave out columns no player has a value for
                    if (players.all { it.cells[column].isEmpty() }) continue

                    val widths = rows.map { row ->
                        var width = 0f
                        for (segment in row.cells[column]) width += McFontQueue.measureTextWidth(segment.text, scale)
                        width
                    }
                    val columnWidth = widths.maxOrNull() ?: 0f

                    if (column == TablistTable.NAME && showHead) {
                        NodeColumn(gap = ROW_GAP * scale) {
                            // The title row has no ping, and gets an empty cell instead of a head
                            for (row in rows) Head(row.skin, row.ping != null, scale, height)
                        }
                    }

                    NodeColumn(gap = ROW_GAP * scale) {
                        for ([i, row] in rows.withIndex()) {
                            val offset = if (column == TablistTable.NAME) 0f else columnWidth - widths[i]
                            NodeBox(modifier = PolyModifier.size(columnWidth, height)) {
                                NodeBox(modifier = PolyModifier.absoluteAt(offset, 0f)) {
                                    NodeRow(gap = 0f) {
                                        for (segment in row.cells[column]) {
                                            val own = if (row.spectator) SPECTATOR else segment.color
                                            NodeMcText(
                                                segment.text,
                                                color = own?.let(::PolyColor) ?: color,
                                                shadow = shadow,
                                                scale = scale
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (showPing) {
                    NodeColumn(gap = ROW_GAP * scale) {
                        for (row in rows) PingBars(row.ping, scale, height)
                    }
                }
            }
        }
    }

    /** Keeps its space while the skin is still loading. */
    @Composable
    private fun Head(skin: SkinId?, visible: Boolean, scale: Float, height: Float) {
        val face = if (visible) PlayerFaces.get(skin) else null
        val size = HEAD_SIZE * scale
        NodeCanvas(modifier = PolyModifier.size(size, height)) { x, y, _, _ ->
            if (face == null) return@NodeCanvas
            image(face, x, y, size, size, 0f, 0f, 1f, 1f, PolyColor.WHITE, FilterQuality.None)
        }
    }

    @Composable
    private fun PingBars(ping: Int?, scale: Float, height: Float) {
        NodeCanvas(modifier = PolyModifier.size(10f * scale, height)) { x, y, _, _ ->
            if (ping == null) return@NodeCanvas
            val bars = when {
                ping < 0 -> 0
                ping < 150 -> 5
                ping < 300 -> 4
                ping < 600 -> 3
                ping < 1000 -> 2
                else -> 1
            }
            for (i in 0 until 5) {
                val argb = if (i < bars) LEGACY_RGB[10] else LEGACY_RGB[8]
                rect(x + i * 2 * scale, y + (6 - i) * scale, scale, (i + 2) * scale, PolyColor(argb))
            }
        }
    }

    override fun minimumSize(): Pair<Float, Float> =
        (padLeft + padRight + 2f) to (padTop + padBottom + 2f)

    override fun defaultPosition(): Pair<Float, Float> = 10f to 40f
    override fun multipleInstancesAllowed(): Boolean = true
    override fun deletable(): Boolean = true

    override fun clone(): Hud = (super.clone() as PlayerStatsHUD).also {
        it.rowsState = mutableStateOf(rowsState.value)
    }
}