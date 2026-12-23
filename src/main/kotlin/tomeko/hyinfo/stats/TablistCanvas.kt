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

    override fun width(text: String): Int {
        return mc.fontRendererObj.getStringWidth(text)
    }

    override fun text(text: String, x: Int, y: Int, color: Int) {
        GlStateManager.enableBlend()
        mc.fontRendererObj.drawStringWithShadow(text, x.toFloat(), y.toFloat(), color)
    }

    override fun fill(left: Int, top: Int, right: Int, bottom: Int, color: Int) {
        Gui.drawRect(left, top, right, bottom, color)
    }

    override fun head(info: NetworkPlayerInfo, x: Int, y: Int) {
        val player: EntityPlayer? =
            mc.theWorld.getPlayerEntityByUUID(info.gameProfile.id)

        mc.textureManager.bindTexture(info.locationSkin)

        GlStateManager.color(1f, 1f, 1f, 1f)
        GlStateManager.enableBlend()

        Gui.drawScaledCustomSizeModalRect(
            x, y,
            8f, 8f,
            8, 8,
            8, 8,
            64f, 64f
        )

        if (player == null || player.isWearing(EnumPlayerModelParts.HAT)) {
            Gui.drawScaledCustomSizeModalRect(
                x, y,
                40f, 8f,
                8, 8,
                8, 8,
                64f, 64f
            )
        }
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
import net.minecraft.util.FormattedCharSequence

class TablistCanvas(
    private val graphics: GuiGraphicsExtractor
) : TablistTable.Canvas<PlayerInfo, FormattedCharSequence> {

    private val font: Font = Minecraft.getInstance().font

    override fun width(text: FormattedCharSequence): Int {
        return font.width(text)
    }

    override fun text(
        text: FormattedCharSequence,
        x: Int,
        y: Int,
        color: Int
    ) {
        graphics.text(font, text, x, y, color)
    }

    override fun fill(left: Int, top: Int, right: Int, bottom: Int, color: Int) {
        graphics.fill(left, top, right, bottom, color)
    }

    override fun head(info: PlayerInfo, x: Int, y: Int) {
        PlayerFaceExtractor.extractRenderState(
            graphics,
            info.skin.body().texturePath(),
            x, y,
            8,
            info.showHat(),
            false,
            -1
        )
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
