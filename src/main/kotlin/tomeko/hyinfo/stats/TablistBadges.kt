package tomeko.hyinfo.stats

//? if 1.8.9 {
import net.minecraft.client.Minecraft
import net.minecraft.client.network.NetworkPlayerInfo as Info
//?} else {
/*import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.multiplayer.PlayerInfo as Info
*///?}
import java.lang.reflect.Method

object TablistBadges {
    private class PolyPlus(val should: Method, val blit: Method, val advance: Int)

    private val polyPlus: PolyPlus? by lazy {
        try {
            val type = Class.forName("org.polyfrost.polyplus.client.PolyPlusBadge")
            val int = Int::class.javaPrimitiveType!!
            PolyPlus(
                type.getMethod("shouldBadgeTab", Info::class.java),
                //? if 1.8.9 {
                type.getMethod("blitTab", int, int),
                //?} else {
                /*type.getMethod("blitTab", GuiGraphicsExtractor::class.java, int, int),
                *///?}
                type.getField("BADGE_ADVANCE").getInt(null)
            )
        } catch (_: Throwable) {
            null
        }
    }

    private fun badged(info: Info): PolyPlus? = try {
        polyPlus?.takeIf { it.should.invoke(null, info) == true }
    } catch (_: Throwable) {
        null
    }

    //? if 1.8.9 {
    private class ClientTag(val pad: Method, val draw: Method)

    private val clientTag: ClientTag? by lazy {
        try {
            val type = Class.forName("com.ootruffle.clienttag.legacy.render.TabIconRenderer")
            val float = Float::class.javaPrimitiveType!!
            ClientTag(
                type.getMethod("padName", Info::class.java, String::class.java),
                type.getMethod("drawPendingIcons", float, float, Int::class.javaPrimitiveType!!)
            )
        } catch (_: Throwable) {
            null
        }
    }

    private fun clientTagWidth(info: Info): Int = try {
        val padding = clientTag?.pad?.invoke(null, info, "") as? String
        if (padding == null) 0 else Minecraft.getMinecraft().fontRendererObj.getStringWidth(padding)
    } catch (_: Throwable) {
        0
    }

    fun width(info: Info): Int = (badged(info)?.advance ?: 0) + clientTagWidth(info)

    fun draw(info: Info, x: Int, y: Int, color: Int) {
        var currentX = x
        badged(info)?.let {
            runCatching { it.blit.invoke(null, currentX, y) }
            currentX += it.advance
        }
        if (clientTagWidth(info) > 0) {
            runCatching { clientTag?.draw?.invoke(null, currentX.toFloat(), y.toFloat(), color) }
        }
    }
    //?} else {
    /*fun width(info: Info): Int = badged(info)?.advance ?: 0

    fun draw(graphics: GuiGraphicsExtractor, info: Info, x: Int, y: Int) {
        badged(info)?.let { runCatching { it.blit.invoke(null, graphics, x, y) } }
    }
    *///?}
}