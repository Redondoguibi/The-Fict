package com.redondoguibi.fict;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * The Sift sky: a sun-less gradient dome with drifting panes of light.
 *
 * <p>MCD2 Sift skies (portal reference, Lullaby Hills gameplay) have no sun or
 * moon. Large, soft-edged, tilted squares of teal and coral light drift over a
 * slate or turquoise background. The dome takes its
 * zenith from the biome {@code sky_color} and its horizon from the biome
 * {@code fog_color}, so each biome's palette stays in its JSON. Pane colours
 * follow the camera's biome and blend smoothly across borders.
 */
final class SiftSkyRenderer {
    private static final float RADIUS = 100;
    private static final int SEGMENTS = 48;
    /** Elevation (degrees) and how far each ring has moved from horizon haze to zenith colour. */
    private static final float[][] RINGS = {{-90, 0}, {-12, 0}, {0, 0}, {6, 0.2F}, {18, 0.55F}, {40, 0.85F}, {90, 1}};
    private static final int PANES = 26;
    /** Three pane colours (RGB) and an intensity, eased toward the camera's biome. */
    private static final float[] palette = SiftAtmosphere.skyPanes(null, null);

    private SiftSkyRenderer() {}

    static boolean render(ClientLevel level, int ticks, float partialTick, Matrix4f frustum, Camera camera) {
        FogType fluid = camera.getFluidInCamera();
        if (fluid == FogType.LAVA || fluid == FogType.POWDER_SNOW) {
            return false;
        }
        Vec3 zenith = level.getSkyColor(camera.getPosition(), partialTick);
        float[] fog = RenderSystem.getShaderFogColor();
        float[] target = SiftAtmosphere.skyPanes(level, camera.getBlockPosition());
        for (int i = 0; i < palette.length; i++) {
            palette[i] += (target[i] - palette[i]) * 0.02F;
        }

        PoseStack pose = new PoseStack();
        pose.mulPose(frustum);
        Matrix4f matrix = pose.last().pose();
        FogRenderer.setupNoFog();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull(); // the dome is seen from inside
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        Tesselator tesselator = Tesselator.getInstance();

        BufferBuilder dome = tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int ring = 0; ring < RINGS.length - 1; ring++) {
            float e0 = RINGS[ring][0] * Mth.DEG_TO_RAD;
            float e1 = RINGS[ring + 1][0] * Mth.DEG_TO_RAD;
            float[] c0 = mix(fog, zenith, RINGS[ring][1], RINGS[ring][0] < 0);
            float[] c1 = mix(fog, zenith, RINGS[ring + 1][1], RINGS[ring + 1][0] < 0);
            for (int seg = 0; seg < SEGMENTS; seg++) {
                float a0 = seg * Mth.TWO_PI / SEGMENTS;
                float a1 = (seg + 1) * Mth.TWO_PI / SEGMENTS;
                vertex(dome, matrix, a0, e0, c0, 1);
                vertex(dome, matrix, a1, e0, c0, 1);
                vertex(dome, matrix, a1, e1, c1, 1);
                vertex(dome, matrix, a0, e1, c1, 1);
            }
        }
        BufferUploader.drawWithShader(dome.buildOrThrow());

        // Soft, slowly turning squares of light (the "pixel aurora" of the MCD2 Sift sky).
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        float time = (ticks + partialTick) / 20F;
        BufferBuilder squares = tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int panes = SiftConfig.get(SiftConfig.SKY_PANES) ? PANES : 0;
        for (int i = 0; i < panes; i++) {
            float seedA = hash(i * 3 + 1);
            float seedB = hash(i * 3 + 2);
            float seedC = hash(i * 3 + 3);
            float azimuth = (seedA * 360 + time * (0.35F + seedB * 0.4F)) * Mth.DEG_TO_RAD;
            float elevation = (14 + seedB * 62) * Mth.DEG_TO_RAD;
            float size = 11 + seedC * 19;
            float spin = seedA * Mth.TWO_PI + time * (seedC - 0.5F) * 0.03F;
            float[] tint = palette(i % 3);
            float alpha = palette[9] * (0.55F + 0.45F * Mth.sin(time * (0.08F + seedC * 0.1F) + i))
                    * (0.6F + 0.4F * seedB);
            pane(squares, matrix, azimuth, elevation, size, spin, tint, alpha);
        }
        MeshData mesh = squares.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        return true;
    }

    private static float[] palette(int index) {
        return new float[]{palette[index * 3], palette[index * 3 + 1], palette[index * 3 + 2]};
    }

    private static float hash(int n) {
        int h = n * 0x27d4eb2d;
        h ^= h >>> 15;
        h *= 0x165667b1;
        h ^= h >>> 13;
        return (h & 0xFFFF) / 65535F;
    }

    /** A square on the dome: solid core, then a feathered rim fading to nothing. */
    private static void pane(BufferBuilder buffer, Matrix4f matrix, float azimuth, float elevation, float size,
                             float spin, float[] color, float alpha) {
        float cosE = Mth.cos(elevation);
        float dx = Mth.cos(azimuth) * cosE;
        float dy = Mth.sin(elevation);
        float dz = Mth.sin(azimuth) * cosE;
        // Tangent basis on the dome at the pane centre.
        float ux = -Mth.sin(azimuth);
        float uz = Mth.cos(azimuth);
        float vx = -Mth.cos(azimuth) * dy;
        float vy = cosE;
        float vz = -Mth.sin(azimuth) * dy;
        float cos = Mth.cos(spin);
        float sin = Mth.sin(spin);
        float half = RADIUS * (float) Math.tan(size * 0.5F * Mth.DEG_TO_RAD);
        float[][] inner = new float[4][];
        float[][] outer = new float[4][];
        float[][] corners = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        for (int k = 0; k < 4; k++) {
            inner[k] = corner(dx, dy, dz, ux, uz, vx, vy, vz, cos, sin, corners[k][0] * half * 0.62F,
                    corners[k][1] * half * 0.62F);
            outer[k] = corner(dx, dy, dz, ux, uz, vx, vy, vz, cos, sin, corners[k][0] * half,
                    corners[k][1] * half);
        }
        for (int k = 0; k < 4; k++) {
            put(buffer, matrix, inner[k], color, alpha);
        }
        for (int k = 0; k < 4; k++) {
            int n = (k + 1) % 4;
            put(buffer, matrix, inner[k], color, alpha);
            put(buffer, matrix, outer[k], color, 0);
            put(buffer, matrix, outer[n], color, 0);
            put(buffer, matrix, inner[n], color, alpha);
        }
    }

    private static float[] corner(float dx, float dy, float dz, float ux, float uz, float vx, float vy, float vz,
                                  float cos, float sin, float x, float y) {
        float rx = x * cos - y * sin;
        float ry = x * sin + y * cos;
        return new float[]{dx * RADIUS + ux * rx + vx * ry, dy * RADIUS + vy * ry, dz * RADIUS + uz * rx + vz * ry};
    }

    private static void put(BufferBuilder buffer, Matrix4f matrix, float[] p, float[] color, float alpha) {
        buffer.addVertex(matrix, p[0], p[1], p[2]).setColor(color[0], color[1], color[2], alpha);
    }

    private static float[] mix(float[] fog, Vec3 zenith, float t, boolean below) {
        float shade = below ? 0.82F : 1;
        return new float[]{
                Mth.lerp(t, fog[0], (float) zenith.x) * shade,
                Mth.lerp(t, fog[1], (float) zenith.y) * shade,
                Mth.lerp(t, fog[2], (float) zenith.z) * shade};
    }

    private static void vertex(BufferBuilder buffer, Matrix4f matrix, float azimuth, float elevation,
                               float[] color, float alpha) {
        float horizontal = Mth.cos(elevation) * RADIUS;
        buffer.addVertex(matrix, Mth.cos(azimuth) * horizontal, Mth.sin(elevation) * RADIUS,
                        Mth.sin(azimuth) * horizontal)
                .setColor(color[0], color[1], color[2], alpha);
    }
}
