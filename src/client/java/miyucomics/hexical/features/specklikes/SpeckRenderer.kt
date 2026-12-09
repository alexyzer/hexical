package miyucomics.hexical.features.specklikes

import at.petrak.hexcasting.api.HexAPI.modLoc
import miyucomics.hexical.RenderUtils
import miyucomics.hexical.features.specklikes.speck.SpeckEntity
import net.minecraft.client.font.TextRenderer
import net.minecraft.client.render.*
import net.minecraft.client.render.entity.EntityRenderer
import net.minecraft.client.render.entity.EntityRendererFactory
import net.minecraft.client.util.math.MatrixStack
import net.minecraft.util.Identifier
import net.minecraft.util.math.MathHelper
import net.minecraft.util.math.RotationAxis
import net.minecraft.util.math.Vec2f
import net.minecraft.util.math.Vec3d

class SpeckRenderer(ctx: EntityRendererFactory.Context) : EntityRenderer<SpeckEntity>(ctx) {
    override fun getTexture(entity: SpeckEntity): Identifier? = null
    override fun shouldRender(entity: SpeckEntity, frustum: Frustum, x: Double, y: Double, z: Double) = true

    override fun render(entity: SpeckEntity, yaw: Float, tickDelta: Float, matrices: MatrixStack, vertexConsumers: VertexConsumerProvider, light: Int) {
        matrices.push()

        /*AI SLOP PAST THIS POINT*/

        val renderOffset = this.getPositionOffset(entity, tickDelta)
        matrices.translate(renderOffset.x, renderOffset.y + 0.25, renderOffset.z)

        if (entity.clientIsText)
            matrices.translate(0.0, 0.125, 0.0)

        val lerpedYaw = MathHelper.lerpAngleDegrees(tickDelta, entity.prevYaw, entity.yaw)
        val lerpedPitch = MathHelper.lerp(tickDelta, entity.prevPitch, entity.pitch)

        val lerpedRoll = MathHelper.lerp(tickDelta, entity.prevClientRoll, entity.clientRoll)
        val lerpedSize = MathHelper.lerp(tickDelta, entity.prevClientSize, entity.clientSize)

        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-lerpedYaw))
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(lerpedPitch))
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(lerpedRoll))
        matrices.scale(lerpedSize, lerpedSize, lerpedSize)

        if (entity.clientIsText) {
            val scale = 0.02f
            matrices.scale(scale, -scale, scale)
            val top = matrices.peek()
            val xOffset = -textRenderer.getWidth(entity.clientText) / 2f
            textRenderer.draw(entity.clientText, xOffset, 0f, 0xff_ffffff.toInt(), true, top.positionMatrix, vertexConsumers, TextRenderer.TextLayerType.NORMAL, 0, LightmapTextureManager.MAX_LIGHT_COORDINATE)
        } else {
            val top = matrices.peek()
            val buffer = vertexConsumers.getBuffer(renderLayer)

            val lerpedPos = entity.getLerpedPos(tickDelta) // Или: MathHelper.lerp(tickDelta.toDouble(), entity.lastRenderX, entity.x) ... в зависимости от ваших геттеров

            fun makeVertex(pos: Vec2f) = buffer.vertex(top.positionMatrix, pos.x, pos.y, 0f)
                .color(entity.clientPigment.colorProvider.getColor(0f, Vec3d(pos.x.toDouble(), pos.y.toDouble(), 0.0).multiply(2.0).add(lerpedPos)))
                .texture(0f, 0f)
                .overlay(OverlayTexture.DEFAULT_UV)
                .light(LightmapTextureManager.MAX_LIGHT_COORDINATE)
                .normal(top.normalMatrix, 0f, 1f, 0f)
                .next()

            val lerpedThickness = MathHelper.lerp(tickDelta, entity.prevClientThickness, entity.clientThickness)
            RenderUtils.quadifyLines(::makeVertex, lerpedThickness * 0.05f / lerpedSize, entity.clientVerts)
        }

        matrices.pop()
    }

    companion object {
        private val renderLayer = RenderLayer.getEntityCutoutNoCull(modLoc("textures/entity/white.png"))
    }
}
