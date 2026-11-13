package com.redondoguibi.fict;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.common.asm.enumextension.EnumProxy;
import net.neoforged.neoforge.client.IArmPoseTransformer;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

public final class SiftSickleClient implements IClientItemExtensions {
    public static final EnumProxy<HumanoidModel.ArmPose> PAIRED_SICKLE = new EnumProxy<>(
            HumanoidModel.ArmPose.class, false, (IArmPoseTransformer) SiftSickleClient::poseOffhand);

    private SiftSickleClient() {}

    static void register(RegisterClientExtensionsEvent event) {
        event.registerItem(new SiftSickleClient(), SiftEquipment.SIFT_SICKLE.get());
    }

    @Override
    public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
        if (hand == InteractionHand.OFF_HAND && SiftSickleItem.holdsPair(entity)) {
            return PAIRED_SICKLE.getValue();
        }
        return null;
    }

    private static void poseOffhand(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
        var part = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        part.xRot = part.xRot * 0.5F - Mth.PI / 10;
        part.yRot = 0;
        if (entity.swingingArm == InteractionHand.MAIN_HAND && model.attackTime > 0) {
            float ease = 1 - model.attackTime;
            ease *= ease;
            float arc = Mth.sin((1 - ease * ease) * Mth.PI);
            float cross = Mth.sin(model.attackTime * Mth.PI);
            int side = arm == HumanoidArm.RIGHT ? 1 : -1;
            part.xRot -= 1.2F * arc + cross * (0.7F - model.head.xRot) * 0.75F;
            part.yRot -= side * cross * 0.38F;
            part.zRot -= side * cross * 0.32F;
        }
    }

    @Override
    public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack,
                                          float partial, float equip, float handSwing) {
        if (arm == player.getMainArm() || player.swingingArm != InteractionHand.MAIN_HAND
                || !SiftSickleItem.holdsPair(player)) {
            return false;
        }
        float swing = player.getAttackAnim(partial);
        if (swing <= 0) {
            return false;
        }
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        float arc = Mth.sqrt(swing) * Mth.PI;
        float reach = Mth.sin(arc);
        pose.translate(side * (0.56F - reach * 0.30F),
                -0.52F - equip * 0.6F + 0.2F * Mth.sin(2 * arc), -0.72F - 0.2F * Mth.sin(swing * Mth.PI));
        pose.mulPose(Axis.YP.rotationDegrees(side * (45 - 20 * Mth.sin(swing * swing * Mth.PI))));
        pose.mulPose(Axis.ZP.rotationDegrees(-side * reach * 20));
        pose.mulPose(Axis.XP.rotationDegrees(-reach * 76));
        pose.mulPose(Axis.YP.rotationDegrees(-side * 45));
        return true;
    }

    static final class ArcRenderer extends EntityRenderer<SiftSickleArc> {
        private final ItemRenderer items;
        private final ItemStack model = new ItemStack(SiftEquipment.SIFT_SICKLE.get());

        ArcRenderer(EntityRendererProvider.Context context) {
            super(context);
            items = context.getItemRenderer();
        }

        @Override
        public void render(SiftSickleArc arc, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            if (arc.tickCount < 2 && entityRenderDispatcher.distanceToSqr(arc) < 12.25) {
                return;
            }
            pose.pushPose();
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
            pose.mulPose(Axis.ZP.rotationDegrees((arc.tickCount + partial) * 48));
            pose.scale(0.6F, 0.6F, 0.6F);
            items.renderStatic(model, ItemDisplayContext.GROUND, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                    pose, buffers, arc.level(), arc.getId());
            pose.popPose();
            super.render(arc, yaw, partial, pose, buffers, light);
        }

        @Override
        public ResourceLocation getTextureLocation(SiftSickleArc arc) {
            return TextureAtlas.LOCATION_BLOCKS;
        }
    }
}
