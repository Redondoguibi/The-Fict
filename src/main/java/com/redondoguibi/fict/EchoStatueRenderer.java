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
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

final class EchoStatueRenderer extends GeoBlockRenderer<EchoStatueBlock.StatueData> {
    private EchoStatueRenderer() {
        super(new GeoModel<>() {
            @Override
            public ResourceLocation getModelResource(EchoStatueBlock.StatueData statue) {
                return TheFict.id("geo/echo_golem_statue.geo.json");
            }

            @Override
            public ResourceLocation getTextureResource(EchoStatueBlock.StatueData statue) {
                return TheFict.id("textures/entity/echo_golem/echo_golem.png");
            }

            @Override
            public ResourceLocation getAnimationResource(EchoStatueBlock.StatueData statue) {
                return TheFict.id("animations/echo_golem.animation.json");
            }
        });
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
    protected void rotateBlock(Direction facing, PoseStack pose) {
        pose.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));
    }

    @Override
    public AABB getRenderBoundingBox(EchoStatueBlock.StatueData statue) {
        return new AABB(statue.getBlockPos()).inflate(0.75, 1.35, 0.75);
    }
}
