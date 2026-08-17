package cn.zzydd.mcmod.rick_technology.client.render;

import cn.zzydd.mcmod.rick_technology.RickPortalTechnology;
import cn.zzydd.mcmod.rick_technology.portal.PortalEntity;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

public final class PortalRenderer extends EntityRenderer<PortalEntity> {
    private static final ResourceLocation TEXTURE = RickPortalTechnology.id("textures/entity/portal_vortex.png");
    private static final RenderType PORTAL_EMISSIVE = Shards.portalType();

    public PortalRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.0F;
        shadowStrength = 0.0F;
    }

    @Override
    public void render(PortalEntity portal, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight) {
        float scale = portal.visualScale(partialTick);
        if (scale <= 0.01F) return;
        int color = portal.style().color();
        int red = (color >> 16) & 255;
        int green = (color >> 8) & 255;
        int blue = color & 255;

        poseStack.pushPose();
        orientToNormal(poseStack, portal.normal());

        poseStack.pushPose();
        poseStack.mulPose(Axis.ZP.rotationDegrees((portal.tickCount + partialTick) * 1.35F));
        drawDisc(poseStack, buffers.getBuffer(PORTAL_EMISSIVE),
                PortalEntity.OUTER_RADIUS * scale, red, green, blue, 255, 0.022F);
        poseStack.popPose();

        poseStack.popPose();
        super.render(portal, entityYaw, partialTick, poseStack, buffers, packedLight);
    }

    private static void orientToNormal(PoseStack poseStack, Direction normal) {
        switch (normal) {
            case NORTH -> poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
            case EAST -> poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
            case WEST -> poseStack.mulPose(Axis.YP.rotationDegrees(-90.0F));
            case UP -> poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
            case DOWN -> poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            case SOUTH -> { }
        }
    }

    private static void drawDisc(PoseStack poseStack, VertexConsumer consumer, float radius,
                                 int red, int green, int blue, int alpha, float z) {
        PoseStack.Pose pose = poseStack.last();
        int segments = 96;
        for (int i = 0; i < segments; i++) {
            double firstAngle = Math.PI * 2.0 * i / segments;
            double secondAngle = Math.PI * 2.0 * (i + 1) / segments;
            float firstX = (float)Math.cos(firstAngle);
            float firstY = (float)Math.sin(firstAngle);
            float secondX = (float)Math.cos(secondAngle);
            float secondY = (float)Math.sin(secondAngle);

            vertex(consumer, pose, 0.0F, 0.0F, z, red, green, blue, alpha,
                    0.5F, 0.5F, 1.0F);
            vertex(consumer, pose, firstX * radius, firstY * radius, z, red, green, blue, alpha,
                    0.5F + firstX * 0.5F, 0.5F - firstY * 0.5F, 1.0F);
            vertex(consumer, pose, secondX * radius, secondY * radius, z, red, green, blue, alpha,
                    0.5F + secondX * 0.5F, 0.5F - secondY * 0.5F, 1.0F);
        }
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z,
                               int red, int green, int blue, int alpha, float u, float v, float normalZ) {
        consumer.vertex(pose.pose(), x, y, z)
                .color(red, green, blue, alpha)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(pose.normal(), 0.0F, 0.0F, normalZ)
                .endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(PortalEntity entity) {
        return TEXTURE;
    }

    /**
     * RenderStateShard keeps its state shard fields protected in 1.20.1. A small
     * subclass exposes the handful of shards this render type needs.
     */
    private static final class Shards extends RenderStateShard {
        private Shards() {
            super("rick_technology_portal", () -> {}, () -> {});
        }

        static RenderType portalType() {
            return RenderType.create(
                    RickPortalTechnology.MOD_ID + "_portal_emissive",
                    DefaultVertexFormat.NEW_ENTITY,
                    VertexFormat.Mode.TRIANGLES,
                    1536,
                    false,
                    true,
                    RenderType.CompositeState.builder()
                            .setShaderState(RENDERTYPE_EYES_SHADER)
                            .setTextureState(new TextureStateShard(TEXTURE, false, false))
                            .setTransparencyState(NO_TRANSPARENCY)
                            .setCullState(NO_CULL)
                            .setDepthTestState(LEQUAL_DEPTH_TEST)
                            .setWriteMaskState(COLOR_DEPTH_WRITE)
                            .createCompositeState(false)
            );
        }
    }
}
