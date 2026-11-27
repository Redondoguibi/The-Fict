package com.redondoguibi.fict;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

final class EchoStatueRenderer implements net.minecraft.client.renderer.blockentity.BlockEntityRenderer<EchoStatueBlock.StatueData> {
    private EchoStatueRenderer() {}

    @Override
    public void render(EchoStatueBlock.StatueData statue, float partial, PoseStack pose,
                       MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        Direction facing = statue.getBlockState().getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING);
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        float scale = SiftSpecies.ECHO_GOLEM.nativeRenderScale();
        pose.scale(scale, scale, scale);
        Mcd2ExactMeshRenderer.renderStatic("echo_golem_statue",
                TheFict.id("textures/entity/echo_golem/echo_golem.png"), pose, buffers, light);
        pose.popPose();
    }

    static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(EchoStatueBlock.TYPE.get(), context -> new EchoStatueRenderer());
    }

    static void registerItem(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    var minecraft = Minecraft.getInstance();
                    var dispatcher = minecraft.getBlockEntityRenderDispatcher();
                    renderer = new BlockEntityWithoutLevelRenderer(dispatcher, minecraft.getEntityModels()) {
                        private final EchoStatueBlock.StatueData statue = new EchoStatueBlock.StatueData(
                                BlockPos.ZERO, SiftBlocks.STATUE.get().defaultBlockState());

                        @Override
                        public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                                                 MultiBufferSource buffers, int light, int overlay) {
                            dispatcher.renderItem(statue, pose, buffers, light, overlay);
                        }
                    };
                }
                return renderer;
            }
        }, SiftBlocks.STATUE.get().asItem());
    }

    @Override
    public AABB getRenderBoundingBox(EchoStatueBlock.StatueData statue) {
        return new AABB(statue.getBlockPos()).inflate(0.75, 1.35, 0.75);
    }
}
