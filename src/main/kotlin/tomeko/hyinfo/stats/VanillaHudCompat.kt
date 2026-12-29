package tomeko.hyinfo.stats

import java.lang.reflect.Proxy

class TablistStyle(
    val showHeader: Boolean = true,
    val showFooter: Boolean = true,
    val showHead: Boolean = true,
    val showPing: Boolean = true,
    val numberPing: Boolean = false,
    val smallPing: Boolean = false,
    val shadow: Boolean = true,
    val headerColor: Int = 0x80000000.toInt(),
    val bodyColor: Int = 0x80000000.toInt(),
    val footerColor: Int = 0x80000000.toInt(),
    val rowColor: Int = 0x20FFFFFF,
    val radius: Int = 0,
    val playerLimit: Int = 80,
    val selfAtTop: Boolean = false,
    val hud: Any? = null
)

object VanillaHudCompat {
    private const val PACKAGE = "org.polyfrost.vanillahud"

    private fun find(name: String): Class<*>? = try {
        Class.forName("$PACKAGE.$name")
    } catch (_: Throwable) {
        null
    }

    private val huds by lazy { find("hud.Huds") }
    private val rounded by lazy { find("render.TextBackdrop")?.methods }
    private val clipMethod by lazy { rounded?.firstOrNull { it.name == "roundedClip" && it.parameterCount == 13 } }
    private val headMethod by lazy {
        find("render.HudCapture")?.methods?.firstOrNull { it.name == "head" && it.parameterCount in 7..8 }
    }

    private val legacyContext by lazy { find("compat.LegacyDrawContext")?.getField("INSTANCE")?.get(null) }

    private fun call(target: Any, name: String, vararg args: Any): Any? = try {
        target.javaClass.methods.first { it.name == name && it.parameterCount == args.size }.invoke(target, *args)
    } catch (_: Throwable) {
        null
    }

    fun current(): TablistStyle {
        val hud = try {
            val type = huds ?: return TablistStyle()
            type.getMethod("getTabList").invoke(type.getField("INSTANCE").get(null))
        } catch (_: Throwable) {
            null
        } ?: return TablistStyle()

        if (call(hud, "isDrawnAsVanilla") == true) return TablistStyle()

        fun bool(name: String, default: Boolean) = call(hud, name) as? Boolean ?: default
        fun int(name: String, default: Int) = call(hud, name) as? Int ?: default

        return TablistStyle(
            showHeader = bool("getShowHeader", true),
            showFooter = bool("getShowFooter", true),
            showHead = bool("getShowHead", true),
            showPing = bool("getShowPing", true),
            numberPing = bool("getNumberPing", false),
            smallPing = int("getPingType", 1) == 0,
            shadow = bool("getShowShadow", true),
            headerColor = int("getHeaderBgArgb", 0x80000000.toInt()),
            bodyColor = int("getBodyBgArgb", 0x80000000.toInt()),
            footerColor = int("getFooterBgArgb", 0x80000000.toInt()),
            rowColor = int("getTabWidgetArgb", 0x20FFFFFF),
            radius = int("getRadius", 0),
            playerLimit = int("getPlayerLimit", 80),
            selfAtTop = bool("getSelfAtTop", false),
            hud = hud
        )
    }

    fun hidesPing(style: TablistStyle, ping: Int): Boolean =
        style.hud?.let { call(it, "hidesPing", ping) } == true

    fun pingColor(style: TablistStyle, ping: Int): Int =
        style.hud?.let { call(it, "pingColor", ping) as? Int } ?: -1

    fun setWidth(style: TablistStyle, width: Int) {
        val hud = style.hud ?: return
        if (call(hud, "isDrawnAsVanilla") == true) return
        call(hud, "setRenderedWidth", width)
    }

    private fun rectFill(type: Class<*>, fill: (Int, Int, Int, Int) -> Unit): Any =
        Proxy.newProxyInstance(type.classLoader, arrayOf(type)) { _, _, args ->
            fill(args[0] as Int, args[1] as Int, args[2] as Int, args[3] as Int)
            null
        }

    fun clipped(
        context: Any?, left: Int, top: Int, right: Int, bottom: Int, bounds: IntArray, radius: Int,
        fill: (Int, Int, Int, Int) -> Unit
    ) {
        val method = clipMethod
        if (method == null || radius <= 0) return fill(left, top, right, bottom)
        method.invoke(
            null, context ?: legacyContext, left, top, right, bottom,
            bounds[0], bounds[1], bounds[2], bounds[3], radius,
            true, true, rectFill(method.parameterTypes[12], fill)
        )
    }

    fun head(style: TablistStyle, context: Any?, texture: Any, x: Int, y: Int, hat: Boolean): Boolean {
        val hud = style.hud ?: return false
        val method = headMethod ?: return false
        return try {
            val headStyle = call(hud, "headStyle", hat)
            val args = mutableListOf(context ?: legacyContext, texture, x, y, 8, headStyle, false)
            if (method.parameterCount == 8) args.add(-1)
            method.invoke(null, *args.toTypedArray()) == true
        } catch (_: Throwable) {
            false
        }
    }

    private fun scissorField(name: String) =
        find("render.HudTransform")?.getDeclaredField(name)?.apply { isAccessible = true }

    private val scissorStates by lazy { scissorField("scissors") }
    private val scissorDepth by lazy { scissorField("scissorDepth") }

    fun slideFraction(style: TablistStyle): Float? = try {
        val hud = style.hud
        val depth = scissorDepth?.getInt(null) ?: 0
        // 1 is HudTransform's SCISSORED state
        if (hud == null || depth == 0 || (scissorStates?.get(null) as IntArray)[depth - 1] != 1) null
        else call(hud, "clipFraction") as? Float
    } catch (_: Throwable) {
        null
    }

    fun legacyScissor(x0: Int, y0: Int, x1: Int, y1: Int) {
        legacyContext?.let { call(it, "enableScissor", x0, y0, x1, y1) }
    }

    fun legacyScissorEnd() {
        legacyContext?.let { call(it, "disableScissor") }
    }
}