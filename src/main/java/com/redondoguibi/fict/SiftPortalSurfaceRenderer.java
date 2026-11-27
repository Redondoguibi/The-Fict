package com.redondoguibi.fict;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

final class SiftPortalSurfaceRenderer implements BlockEntityRenderer<SiftPortalSurface> {
    private static final ResourceLocation TEXTURE = TheFict.id("textures/block/sift_portal_surface.png");
    private static final int COLUMNS = 4;
    private static final int ROWS = 3;
    private static final int FRAME_WIDTH = 176;
    private static final int FRAME_HEIGHT = 112;

    private SiftPortalSurfaceRenderer(BlockEntityRendererProvider.Context context) {}

    static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(SiftPortalSurface.TYPE.get(), SiftPortalSurfaceRenderer::new);
    }

    @Override
    public void render(SiftPortalSurface surface, float partial, PoseStack stack, MultiBufferSource buffers,
                       int packedLight, int packedOverlay) {
        if (surface.getLevel() == null) {
            return;
        }
        long ticks = surface.getLevel().getGameTime();
        int frame = Math.floorMod(ticks / 3 + surface.getBlockPos().asLong(), COLUMNS * ROWS);
        float u0 = (frame % COLUMNS + 0.5F / FRAME_WIDTH) / COLUMNS;
        float u1 = (frame % COLUMNS + 1 - 0.5F / FRAME_WIDTH) / COLUMNS;
        float v0 = (frame / COLUMNS + 0.5F / FRAME_HEIGHT) / ROWS;
        float v1 = (frame / COLUMNS + 1 - 0.5F / FRAME_HEIGHT) / ROWS;

        float start = surface.start();
        float end = start + surface.width();
        float y = surface.height();
        boolean alongX = surface.alongX();
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(TEXTURE));
        var pose = stack.last();
        float fixed = 0.5F;
        vertex(out, pose, alongX, start, 0, fixed, u0, v1);
        vertex(out, pose, alongX, end, 0, fixed, u1, v1);
        vertex(out, pose, alongX, end, y, fixed, u1, v0);
        vertex(out, pose, alongX, start, y, fixed, u0, v0);
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, boolean alongX, float along, float y,
                               float fixed, float u, float v) {
        out.addVertex(pose.pose(), alongX ? along : fixed, y, alongX ? fixed : along)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, alongX ? 0 : -1, 0, alongX ? 1 : 0);
    }

    @Override
    public boolean shouldRenderOffScreen(SiftPortalSurface surface) {
        return true;
    }

    @Override
    public AABB getRenderBoundingBox(SiftPortalSurface surface) {
        var pos = surface.getBlockPos();
        boolean alongX = surface.alongX();
        int minX = pos.getX() + (alongX ? surface.start() : 0);
        int minZ = pos.getZ() + (alongX ? 0 : surface.start());
        return new AABB(minX, pos.getY(), minZ, minX + (alongX ? surface.width() : 1),
                pos.getY() + surface.height(), minZ + (alongX ? 1 : surface.width()));
    }
}
