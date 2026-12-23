package tomeko.hyinfo.teammates

//? if 1.8.9 {
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.GlStateManager
import net.minecraft.client.renderer.Tessellator
import net.minecraft.client.renderer.WorldRenderer
import net.minecraft.client.renderer.vertex.DefaultVertexFormats
import org.lwjgl.opengl.GL11
import tomeko.hyinfo.event.ClientTickEvents
import tomeko.hyinfo.event.LevelRenderEvents
import tomeko.hyinfo.event.RenderWorldLastEvent
//?} else {
/*import com.mojang.blaze3d.vertex.VertexConsumer
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.rendertype.RenderTypes
import net.minecraft.resources.Identifier
import org.joml.Matrix4f
*///?}
import tomeko.hyinfo.config.HyInfoConfig
import tomeko.hyinfo.utils.removeFormatting
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt
import java.util.UUID

/**
 * Draws a downward pointing arrow in the team's color above every teammate's head,
 * so they are easy to spot in fights and (optionally) through walls.
 */
object TeammateArrows {
    /** How often (in ticks) the teammate list is read from the tab list. */
    private const val REFRESH_TICKS = 10

    /** Height of a standing player, for teammates we only have a position for. */
    private const val PLAYER_HEIGHT = 1.8

    /** Team color (0xRRGGBB) of each alive teammate by name, refreshed every [REFRESH_TICKS] ticks. */
    private var teammateColors: Map<String, Int> = emptyMap()
    private var tickCounter = 0

    //? if !1.8.9 {
    /*private val WHITE_TEXTURE: Identifier = Identifier.fromNamespaceAndPath("hyinfo", "textures/white.png")
    private const val FULL_BRIGHT = 0xF000F0
    *///?}

    private class Arrow(val x: Double, val y: Double, val z: Double, val distance: Double, val rgb: Int)

    fun register() {
        ClientTickEvents.END_CLIENT_TICK.register { onTick() }

        //? if 1.8.9 {
        LevelRenderEvents.AFTER_TRANSLUCENT_FEATURES.register(::onWorldRender)
        //?} else {
        /*LevelRenderEvents.COLLECT_SUBMITS.register(::onWorldRender)
        *///?}
    }

    private fun active(): Boolean =
        HyInfoConfig.enabled && HyInfoConfig.teammateArrows && Teammates.activeHere()

    private fun onTick() {
        if (!active()) {
            teammateColors = emptyMap()
            return
        }
        if (tickCounter++ % REFRESH_TICKS != 0) return

        teammateColors = Teammates.collect(includeSelf = false, includeDead = false, range = 0f, max = Int.MAX_VALUE)
            .associate { it.displayName.removeFormatting() to it.rgb }
    }

    private fun onWorldRender(
        //? if 1.8.9 {
        event: RenderWorldLastEvent
        //?} else {
        /*context: LevelRenderContext
        *///?}
    ) {
        if (!active()) return
        val apolloMembers = ApolloTeams.members()
        if (teammateColors.isEmpty() && apolloMembers == null) return

        //? if 1.8.9 {
        val mc = Minecraft.getMinecraft()
        val world = mc.theWorld ?: return
        val viewer = mc.renderViewEntity ?: return
        val pt = event.partialTicks
        val camX = viewer.lastTickPosX + (viewer.posX - viewer.lastTickPosX) * pt
        val camY = viewer.lastTickPosY + (viewer.posY - viewer.lastTickPosY) * pt
        val camZ = viewer.lastTickPosZ + (viewer.posZ - viewer.lastTickPosZ) * pt
        val yaw = viewer.prevRotationYaw + (viewer.rotationYaw - viewer.prevRotationYaw) * pt
        //?} else {
        /*val mc = Minecraft.getInstance()
        val world = mc.level ?: return
        val pt = mc.deltaTracker.getGameTimeDeltaPartialTick(true)
        val camera = mc.gameRenderer.mainCamera()
        val camX = camera.position().x
        val camY = camera.position().y
        val camZ = camera.position().z
        val yaw = camera.yRot()
        *///?}

        val arrows = ArrayList<Arrow>()
        // Teammates drawn from their entity, so Apollo positions are only used for the others
        val drawn = HashSet<UUID>()

        //? if 1.8.9 {
        for (player in world.playerEntities) {
            if (player === mc.thePlayer || player.isDead) continue
            val rgb = teammateColors[player.name] ?: continue
            drawn.add(player.uniqueID)
            val x = player.lastTickPosX + (player.posX - player.lastTickPosX) * pt
            val y = player.lastTickPosY + (player.posY - player.lastTickPosY) * pt + player.height
            val z = player.lastTickPosZ + (player.posZ - player.lastTickPosZ) * pt
        //?} else {
        /*for (player in world.players()) {
            if (player === mc.player || player.isDeadOrDying) continue
            val rgb = teammateColors[player.gameProfile.name()] ?: continue
            drawn.add(player.uuid)
            val pos = player.getPosition(pt)
            val x = pos.x
            val y = pos.y + player.bbHeight
            val z = pos.z
        *///?}
            val dx = x - camX
            val dy = y - camY
            val dz = z - camZ
            arrows.add(Arrow(dx, dy, dz, sqrt(dx * dx + dy * dy + dz * dz), rgb))
        }

        // Apollo servers send the position of teammates out of tracking range, so they get an arrow too
        if (apolloMembers != null) {
            val teamRgb = apolloMembers.firstNotNullOfOrNull { it.rgb } ?: 0xFFFFFF
            for (member in apolloMembers) {
                if (member.uuid in drawn) continue
                val dx = (member.x ?: continue) - camX
                val dy = (member.y ?: continue) + PLAYER_HEIGHT - camY
                val dz = (member.z ?: continue) - camZ
                arrows.add(Arrow(dx, dy, dz, sqrt(dx * dx + dy * dy + dz * dz), member.rgb ?: teamRgb))
            }
        }
        if (arrows.isEmpty()) return

        // Draw far arrows first so close ones end up on top when depth testing is off.
        arrows.sortByDescending { it.distance }

        val throughWalls = HyInfoConfig.teammateArrowsThroughWalls
        val yawRad = Math.toRadians(yaw.toDouble())

        //? if 1.8.9 {
        val tessellator = Tessellator.getInstance()
        val buffer = tessellator.worldRenderer

        GlStateManager.pushMatrix()
        GlStateManager.disableTexture2D()
        GlStateManager.disableLighting()
        GlStateManager.disableCull()
        GlStateManager.enableBlend()
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO)
        if (throughWalls) {
            GlStateManager.disableDepth()
            GlStateManager.depthMask(false)
        }

        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR)
        for (arrow in arrows) drawArrow(buffer, arrow, yawRad)
        tessellator.draw()

        if (throughWalls) {
            GlStateManager.depthMask(true)
            GlStateManager.enableDepth()
        }
        GlStateManager.disableBlend()
        GlStateManager.enableCull()
        GlStateManager.enableTexture2D()
        GlStateManager.popMatrix()
        //?} else {
        /*// The see-through text type has no depth test; with a plain white texture it draws solid colors.
        val renderType = if (throughWalls) RenderTypes.textSeeThrough(WHITE_TEXTURE) else RenderTypes.debugFilledBox()
        val matrices = context.poseStack()
        matrices.pushPose()
        context.submitNodeCollector().order(2).submitCustomGeometry(matrices, renderType) { pose, buffer ->
            for (arrow in arrows) drawArrow(pose.pose(), buffer, arrow, yawRad)
        }
        matrices.popPose()
        *///?}
    }

    /**
     * A solid chevron (like Lunar's team view marker) pointing down at the player's head,
     * facing the camera like a nametag. It is made of two slanted arms that meet at the tip.
     */
    private fun drawArrow(
        //? if 1.8.9 {
        buffer: WorldRenderer,
        //?} else {
        /*p: Matrix4f,
        buffer: VertexConsumer,
        *///?}
        arrow: Arrow,
        yawRad: Double
    ) {
        // Grow with the square root of the distance: far chevrons still look smaller than close ones
        // (like Lunar), but shrink much less than real perspective would, so they stay visible.
        val scale = HyInfoConfig.teammateArrowSize / 100.0 * max(0.4, sqrt(arrow.distance / 10.0))
        val halfWidth = 0.2 * scale
        val rise = 0.16 * scale
        val thickness = 0.087 * scale

        // Right vector of the camera
        val rightX = cos(yawRad)
        val rightZ = sin(yawRad)

        // Above the nametag
        val tipY = arrow.y + 0.8 + 0.05 * scale

        // Custom color (with its alpha, chroma included) or the team's color
        val argb =
            if (HyInfoConfig.teammateArrowCustomColor) HyInfoConfig.teammateArrowColor.argb
            else 0xFF000000.toInt() or arrow.rgb
        val r = (argb shr 16 and 0xFF) / 255f
        val g = (argb shr 8 and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        val a = (argb ushr 24) / 255f

        // Each arm: from the tip (u = 0) out to the side (u = side * halfWidth), cut vertically at both ends.
        for (side in intArrayOf(-1, 1)) {
            val endU = side * halfWidth
            quad(
                //? if fabric {
                /*p,
                *///?}
                buffer,
                arrow.x, arrow.z, rightX, rightZ,
                0.0, tipY,
                endU, tipY + rise,
                endU, tipY + rise + thickness,
                0.0, tipY + thickness,
                r, g, b, a
            )
        }
    }

    /**
     * A camera-facing quad given as (u, y) corners, where u is the offset along the camera's right vector.
     * Sent with both windings, so it shows no matter which faces get culled.
     */
    private fun quad(
        //? if 1.8.9 {
        buffer: WorldRenderer,
        //?} else {
        /*p: Matrix4f,
        buffer: VertexConsumer,
        *///?}
        x: Double, z: Double, rightX: Double, rightZ: Double,
        u0: Double, y0: Double,
        u1: Double, y1: Double,
        u2: Double, y2: Double,
        u3: Double, y3: Double,
        r: Float, g: Float, b: Float, a: Float
    ) {
        //? if 1.8.9 {
        fun v(u: Double, y: Double) = buffer.pos(x + rightX * u, y, z + rightZ * u).color(r, g, b, a).endVertex()
        //?} else {
        /*// UV and light are dropped by formats that don't have them (debugFilledBox)
        fun v(u: Double, y: Double) {
            buffer.addVertex(p, (x + rightX * u).toFloat(), y.toFloat(), (z + rightZ * u).toFloat())
                .setColor(r, g, b, a).setUv(0.5f, 0.5f).setLight(FULL_BRIGHT)
        }
        *///?}
        v(u0, y0); v(u1, y1); v(u2, y2); v(u3, y3)
        v(u0, y0); v(u3, y3); v(u2, y2); v(u1, y1)
    }
}
