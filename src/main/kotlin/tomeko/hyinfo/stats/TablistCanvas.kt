package tomeko.hyinfo.stats

//? if 1.8.9 {
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Gui
import net.minecraft.client.network.NetworkPlayerInfo
import net.minecraft.client.renderer.GlStateManager
import net.minecraft.entity.player.EntityPlayer
import net.minecraft.entity.player.EnumPlayerModelParts

class TablistCanvas : TablistTable.Canvas<NetworkPlayerInfo, String> {

    private val mc = Minecraft.getMinecraft()

    override var style = TablistStyle()

    override fun width(text: String): Int = mc.fontRendererObj.getStringWidth(text)

    override fun literal(text: String): String = text

    override fun text(text: String, x: Int, y: Int, color: Int) {
        GlStateManager.enableBlend()
        mc.fontRendererObj.drawString(text, x.toFloat(), y.toFloat(), color, style.shadow)
    }

    override fun panel(left: Int, top: Int, right: Int, bottom: Int, color: Int, roundTop: Boolean, roundBottom: Boolean) {
        VanillaHudCompat.segment(null, left, top, right, bottom, style.radius, roundTop, roundBottom) { a, b, c, d ->
            Gui.drawRect(a, b, c, d, color)
        }
    }

    override fun row(
        left: Int, top: Int, right: Int, bottom: Int, color: Int,
        bounds: IntArray, roundTop: Boolean, roundBottom: Boolean
    ) {
        VanillaHudCompat.clipped(null, left, top, right, bottom, bounds, style.radius, roundTop, roundBottom) { a, b, c, d ->
            Gui.drawRect(a, b, c, d, color)
        }
    }

    override fun latency(player: NetworkPlayerInfo): Int = player.responseTime

    override fun badgeWidth(player: NetworkPlayerInfo): Int = TablistBadges.width(player)

    override fun badges(player: NetworkPlayerInfo, x: Int, y: Int, color: Int) =
        TablistBadges.draw(player, x, y, color)

    override fun head(player: NetworkPlayerInfo, x: Int, y: Int) {
        val entity: EntityPlayer? = mc.theWorld.getPlayerEntityByUUID(player.gameProfile.id)
        val hat = entity == null || entity.isWearing(EnumPlayerModelParts.HAT)

        GlStateManager.color(1f, 1f, 1f, 1f)
        GlStateManager.enableBlend()
        if (VanillaHudCompat.head(style, null, player.locationSkin, x, y, hat)) return

        mc.textureManager.bindTexture(player.locationSkin)
        Gui.drawScaledCustomSizeModalRect(x, y, 8f, 8f, 8, 8, 8, 8, 64f, 64f)
        if (hat) Gui.drawScaledCustomSizeModalRect(x, y, 40f, 8f, 8, 8, 8, 8, 64f, 64f)
    }

    override fun push(x: Float, y: Float, scale: Float) {
        GlStateManager.pushMatrix()
        GlStateManager.translate(x, y, 0f)
        GlStateManager.scale(scale, scale, 1f)
    }

    override fun pop() {
        GlStateManager.popMatrix()
        GlStateManager.color(1f, 1f, 1f, 1f)
    }
}
//?} else {
/*import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.PlayerFaceExtractor
import net.minecraft.client.multiplayer.PlayerInfo
import net.minecraft.network.chat.Component
import net.minecraft.util.FormattedCharSequence

class TablistCanvas(
    private val graphics: GuiGraphicsExtractor
) : TablistTable.Canvas<PlayerInfo, FormattedCharSequence> {

    private val font: Font = Minecraft.getInstance().font

    override var style = TablistStyle()

    override fun width(text: FormattedCharSequence): Int = font.width(text)

    override fun literal(text: String): FormattedCharSequence = Component.literal(text).visualOrderText

    override fun text(text: FormattedCharSequence, x: Int, y: Int, color: Int) {
        graphics.text(font, text, x, y, color, style.shadow)
    }

    override fun panel(left: Int, top: Int, right: Int, bottom: Int, color: Int, roundTop: Boolean, roundBottom: Boolean) {
        VanillaHudCompat.segment(graphics, left, top, right, bottom, style.radius, roundTop, roundBottom) { a, b, c, d ->
            graphics.fill(a, b, c, d, color)
        }
    }

    override fun row(
        left: Int, top: Int, right: Int, bottom: Int, color: Int,
        bounds: IntArray, roundTop: Boolean, roundBottom: Boolean
    ) {
        VanillaHudCompat.clipped(graphics, left, top, right, bottom, bounds, style.radius, roundTop, roundBottom) { a, b, c, d ->
            graphics.fill(a, b, c, d, color)
        }
    }

    override fun latency(player: PlayerInfo): Int = player.latency

    override fun badgeWidth(player: PlayerInfo): Int = TablistBadges.width(player)

    override fun badges(player: PlayerInfo, x: Int, y: Int, color: Int) =
        TablistBadges.draw(graphics, player, x, y)

    override fun head(player: PlayerInfo, x: Int, y: Int) {
        val texture = player.skin.body().texturePath()
        if (VanillaHudCompat.head(style, graphics, texture, x, y, player.showHat())) return
        PlayerFaceExtractor.extractRenderState(graphics, texture, x, y, 8, player.showHat(), false, -1)
    }

    override fun push(x: Float, y: Float, scale: Float) {
        graphics.pose().pushMatrix()
        graphics.pose().translate(x, y)
        graphics.pose().scale(scale, scale)
    }

    override fun pop() {
        graphics.pose().popMatrix()
    }
}
*///?}