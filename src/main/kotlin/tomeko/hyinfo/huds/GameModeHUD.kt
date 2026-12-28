package tomeko.hyinfo.huds

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import org.polyfrost.oneconfig.api.hud.v1.Hud
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import org.polyfrost.oneconfig.api.hud.v1.TextHud
import tomeko.hyinfo.location.DuelsMode
import tomeko.hyinfo.location.HypixelPackets
import tomeko.hyinfo.utils.Constants

class GameModeHUD : TextHud(
    "${Constants.MOD_ID}_game_mode.json",
    "Hypixel Game Mode",
    Category.INFO,
    "Mode: "
) {
    companion object {
        fun modeName(): String? {
            if (HypixelPackets.inDuels)
                return if (HypixelPackets.duelsMode == DuelsMode.OVERALL) null
                else HypixelPackets.duelsMode.modeRawName
            if (HypixelPackets.inSkywars) return HypixelPackets.skywarsMode?.modeName
            if (HypixelPackets.inBedwars) return HypixelPackets.bedwarsMode?.modeName
            return null
        }

        fun register() {
            HudManager.register(GameModeHUD(), Constants.MOD_ID, Constants.MOD_ICON)
        }
    }

    override val description: String = "The name of the mode you're playing on."

    private var visibleState: MutableState<Boolean> = mutableStateOf(true)

    private val example: Boolean
        get() = !isReal || HudManager.isEditing

    private fun value(example: Boolean): String? =
        modeName() ?: if (example) "BedWars 4v4v4v4" else null

    override fun getText(): String? {
        val example = example
        if (!example && !(HypixelPackets.inBedwars || HypixelPackets.inSkywars || HypixelPackets.inDuels)) return null
        return value(example)
    }

    override fun update(): Boolean {
        visibleState.value = getText() != null
        return super.update()
    }

    override fun updateFrequency(): Long = 50_000_000L

    override fun hasBackground(): Boolean = visibleState.value

    @Composable
    override fun Content() {
        if (visibleState.value) super.Content()
    }

    override fun multipleInstancesAllowed(): Boolean = true
    override fun deletable(): Boolean = true

    override fun clone(): Hud = (super.clone() as GameModeHUD).also {
        it.visibleState = mutableStateOf(visibleState.value)
    }
}