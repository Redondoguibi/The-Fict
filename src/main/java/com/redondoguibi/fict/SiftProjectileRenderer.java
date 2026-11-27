package com.redondoguibi.fict;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

final class SiftProjectileRenderer extends GeoEntityRenderer<SiftSpit> {
    SiftProjectileRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        addRenderLayer(new AutoGlowingGeoLayer<SiftSpit>(this) {
            @Override
            public void render(PoseStack pose, SiftSpit spit, BakedGeoModel model, RenderType type,
                               MultiBufferSource buffers, VertexConsumer vertices, float partial, int light, int overlay) {
                switch (spit.shot()) {
                    case ICHOR_POD, SCULK_DART, SENTINEL_ROTOR ->
                            super.render(pose, spit, model, type, buffers, vertices, partial, light, overlay);
                    case BLUE_GLOB, THORN_BURR -> {}
                }
            }
        });
    }

    @Override
    public void render(SiftSpit spit, float yaw, float partial, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        if (spit.shot() != SiftShot.ICHOR_POD) {
            super.render(spit, yaw, partial, pose, buffers, light);
            return;
        }
        pose.pushPose();
        pose.translate(0, -0.1, 0);
        pose.scale(0.65F, 0.65F, 0.65F);
        Mcd2ExactMeshRenderer.renderStatic("ichor_pod",
                TheFict.id("textures/entity/projectile/ichor_pod_native.png"), pose, buffers, light);
        pose.popPose();
    }

    @Override
    protected void applyRotations(SiftSpit spit, PoseStack pose, float age, float yaw, float partial, float scale) {
        switch (spit.shot()) {
            case SCULK_DART, SENTINEL_ROTOR, BLUE_GLOB -> {
                pose.mulPose(Axis.YP.rotationDegrees(180 + Mth.rotLerp(partial, spit.yRotO, spit.getYRot())));
                pose.mulPose(Axis.XP.rotationDegrees(Mth.rotLerp(partial, spit.xRotO, spit.getXRot())));
            }
            default -> {}
        }
    }

    private static final class Model extends GeoModel<SiftSpit> {
        @Override
        public ResourceLocation getModelResource(SiftSpit spit) {
            return TheFict.id("geo/projectile/" + spit.shot().asset + ".geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(SiftSpit spit) {
            return TheFict.id("textures/entity/projectile/" + spit.shot().asset + ".png");
        }

        @Override
        public ResourceLocation getAnimationResource(SiftSpit spit) {
            return TheFict.id("animations/projectile/" + spit.shot().asset + ".animation.json");
        }
    }
}
