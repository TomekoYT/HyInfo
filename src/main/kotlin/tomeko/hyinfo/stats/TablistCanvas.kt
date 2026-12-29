package tomeko.hyinfo.stats

//? if 1.8.9 {
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Gui
import net.minecraft.client.network.NetworkPlayerInfo
import net.minecraft.client.renderer.GlStateManager
import net.minecraft.entity.player.EntityPlayer
import net.minecraft.entity.player.EnumPlayerModelParts
import org.lwjgl.BufferUtils
import org.lwjgl.opengl.GL11
import kotlin.math.ceil
import kotlin.math.floor
//?} else {
/*import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.PlayerFaceExtractor
import net.minecraft.client.multiplayer.PlayerInfo
import net.minecraft.network.chat.Component
import net.minecraft.util.FormattedCharSequence
*///?}

//? if 1.8.9 {
class TablistCanvas : TablistTable.Canvas<NetworkPlayerInfo, String> {
//?} else {
    /*class TablistCanvas(
        private val graphics: GuiGraphicsExtractor
    ) : TablistTable.Canvas<PlayerInfo, FormattedCharSequence> {
    *///?}

    //? if 1.8.9
    private val mc = Minecraft.getMinecraft()
    //? else
    //private val font: Font = Minecraft.getInstance().font

    override var style = TablistStyle()

    //? if 1.8.9
    override fun width(text: String): Int = mc.fontRendererObj.getStringWidth(text)
    //? else
    //override fun width(text: FormattedCharSequence): Int = font.width(text)

    //? if 1.8.9
    override fun literal(text: String): String = text
    //? else
    //override fun literal(text: String): FormattedCharSequence = Component.literal(text).visualOrderText

    //? if 1.8.9 {
    override fun text(text: String, x: Int, y: Int, color: Int) {
        GlStateManager.enableBlend()
        mc.fontRendererObj.drawString(text, x.toFloat(), y.toFloat(), color, style.shadow)
    }
    //?} else {
    /*override fun text(text: FormattedCharSequence, x: Int, y: Int, color: Int) {
        graphics.text(font, text, x, y, color, style.shadow)
    }
    *///?}

    override fun panel(left: Int, top: Int, right: Int, bottom: Int, color: Int, bounds: IntArray) {
        VanillaHudCompat.clipped(null, left, top, right, bottom, bounds, style.radius) { a, b, c, d ->
            //? if 1.8.9
            Gui.drawRect(a, b, c, d, color)
            //? else
            //graphics.fill(a, b, c, d, color)
        }
    }

    override fun row(left: Int, top: Int, right: Int, bottom: Int, color: Int, bounds: IntArray, radius: Int) {
        VanillaHudCompat.clipped(null, left, top, right, bottom, bounds, radius) { a, b, c, d ->
            //? if 1.8.9
            Gui.drawRect(a, b, c, d, color)
            //? else
            //graphics.fill(a, b, c, d, color)
        }
    }

    //? if 1.8.9
    override fun latency(player: NetworkPlayerInfo): Int = player.responseTime
    //? else
    //override fun latency(player: PlayerInfo): Int = player.latency

    //? if 1.8.9
    override fun badgeWidth(player: NetworkPlayerInfo): Int = TablistBadges.width(player)
    //? else
    //override fun badgeWidth(player: PlayerInfo): Int = TablistBadges.width(player)

    //? if 1.8.9
    override fun badges(player: NetworkPlayerInfo, x: Int, y: Int, color: Int) = TablistBadges.draw(player, x, y, color)
    //? else
    //override fun badges(player: PlayerInfo, x: Int, y: Int, color: Int) = TablistBadges.draw(graphics, player, x, y)

    //? if 1.8.9 {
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
    //?} else {
    /*override fun head(player: PlayerInfo, x: Int, y: Int) {
        val texture = player.skin.body().texturePath()
        if (VanillaHudCompat.head(style, graphics, texture, x, y, player.showHat())) return
        PlayerFaceExtractor.extractRenderState(graphics, texture, x, y, 8, player.showHat(), false, -1)
    }
    *///?}

    override fun push(x: Float, y: Float, scale: Float) {
        //? if 1.8.9 {
        GlStateManager.pushMatrix()
        GlStateManager.translate(x, y, 0f)
        GlStateManager.scale(scale, scale, 1f)
        //?} else {
        /*graphics.pose().pushMatrix()
        graphics.pose().translate(x, y)
        graphics.pose().scale(scale, scale)
        *///?}
    }

    override fun pop() {
        //? if 1.8.9 {
        GlStateManager.popMatrix()
        GlStateManager.color(1f, 1f, 1f, 1f)
        //?} else {
        /*graphics.pose().popMatrix()
        *///?}
    }

    override fun enableClip(left: Int, top: Int, right: Int, bottom: Int) {
        //? if 1.8.9 {
        val matrix = BufferUtils.createFloatBuffer(16)
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, matrix)
        VanillaHudCompat.legacyScissor(
            floor(matrix.get(12) + left * matrix.get(0)).toInt(),
            floor(matrix.get(13) + top * matrix.get(5)).toInt(),
            ceil(matrix.get(12) + right * matrix.get(0)).toInt(),
            ceil(matrix.get(13) + bottom * matrix.get(5)).toInt()
        )
        //?} else {
        /*graphics.enableScissor(left, top, right, bottom)
        *///?}
    }

    //? if 1.8.9
    override fun disableClip() = VanillaHudCompat.legacyScissorEnd()
    //? else
    //override fun disableClip() = graphics.disableScissor()
}