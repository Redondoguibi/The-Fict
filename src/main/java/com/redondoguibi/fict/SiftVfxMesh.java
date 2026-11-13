package com.redondoguibi.fict;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class SiftVfxMesh {
    static final Vec3 UP = new Vec3(0, 1, 0);
    static final Vec3 EAST = new Vec3(1, 0, 0);
    static final int UNTINTED = 0xffffff;

    private static final int TILE_SIZE = 16;
    private static final int ATLAS_WIDTH = 64;
    private static final int ATLAS_HEIGHT = 128;
    private final VertexConsumer vertices;
    private final Vec3 cameraPosition;

    enum Sprite {
        ECHO(0), SCRAPE(1), SPLAT(2), TENDRIL(3), BURR_SHOOT(4), ROTOR_BREAK(5), BLUE_FOAM(6), DART_NICK(7);

        final int row;

        Sprite(int row) {
            this.row = row;
        }
    }

    SiftVfxMesh(VertexConsumer vertices, Camera camera) {
        this.vertices = vertices;
        cameraPosition = camera.getPosition();
    }

    record Basis(Vec3 u, Vec3 v) {
        static Basis facing(Vec3 direction) {
            Vec3 u = (Math.abs(direction.y) > 0.9 ? EAST : UP).cross(direction).normalize();
            return new Basis(u, direction.cross(u).normalize());
        }
    }

    void stamp(Sprite sprite, int frame, Vec3 center, Basis plane, double width, double height, int tint, float opacity) {
        if (opacity <= 0) {
            return;
        }
        Vec3 x = plane.u.scale(width * 0.5);
        Vec3 y = plane.v.scale(height * 0.5);
        quad(sprite, frame, center.subtract(x).add(y), center.add(x).add(y),
                center.add(x).subtract(y), center.subtract(x).subtract(y), tint, opacity, opacity);
    }

    void tendril(int frame, Vec3 from, Vec3 bend, Vec3 to, float opacity) {
        Vec3 travel = to.subtract(from);
        if (travel.lengthSqr() < 0.04 || opacity <= 0) {
            return;
        }
        Vec3 across = travel.cross(cameraPosition.subtract(from.lerp(to, 0.5))).normalize();
        if (across.lengthSqr() < 0.1) {
            across = Basis.facing(travel.normalize()).u;
        }
        Vec3 tip = across.scale(0.13);
        Vec3 middle = across.scale(0.24);
        quad(Sprite.TENDRIL, frame, from.add(tip), bend.add(middle), bend.subtract(middle),
                from.subtract(tip), UNTINTED, opacity * 0.75F, opacity, 0, 0.5F);
        quad(Sprite.TENDRIL, frame, bend.add(middle), to.add(tip), to.subtract(tip),
                bend.subtract(middle), UNTINTED, opacity, opacity * 0.8F, 0.5F, 1);
    }

    void stain(int frame, Vec3 center, BlockPos support, double size, float opacity) {
        double left = center.x - size * 0.5;
        double back = center.z - size * 0.5;
        double x0 = Math.max(left, support.getX());
        double x1 = Math.min(left + size, support.getX() + 1);
        double z0 = Math.max(back, support.getZ());
        double z1 = Math.min(back + size, support.getZ() + 1);
        if (x0 >= x1 || z0 >= z1 || opacity <= 0) {
            return;
        }
        float u0 = textureU(frame, (float)((x0 - left) / size));
        float u1 = textureU(frame, (float)((x1 - left) / size));
        float v0 = textureV(Sprite.SPLAT, (float)((z0 - back) / size));
        float v1 = textureV(Sprite.SPLAT, (float)((z1 - back) / size));
        vertex(new Vec3(x0, center.y, z0), u0, v0, UNTINTED, opacity);
        vertex(new Vec3(x1, center.y, z0), u1, v0, UNTINTED, opacity);
        vertex(new Vec3(x1, center.y, z1), u1, v1, UNTINTED, opacity);
        vertex(new Vec3(x0, center.y, z1), u0, v1, UNTINTED, opacity);
    }

    private void quad(Sprite sprite, int frame, Vec3 topLeft, Vec3 topRight, Vec3 bottomRight, Vec3 bottomLeft,
                      int tint, float leftOpacity, float rightOpacity) {
        quad(sprite, frame, topLeft, topRight, bottomRight, bottomLeft, tint, leftOpacity, rightOpacity, 0, 1);
    }

    private void quad(Sprite sprite, int frame, Vec3 topLeft, Vec3 topRight, Vec3 bottomRight, Vec3 bottomLeft,
                      int tint, float leftOpacity, float rightOpacity, float left, float right) {
        float u0 = textureU(frame, left);
        float u1 = textureU(frame, right);
        float v0 = textureV(sprite, 0);
        float v1 = textureV(sprite, 1);
        vertex(topLeft, u0, v0, tint, leftOpacity);
        vertex(topRight, u1, v0, tint, rightOpacity);
        vertex(bottomRight, u1, v1, tint, rightOpacity);
        vertex(bottomLeft, u0, v1, tint, leftOpacity);
    }

    private static float textureU(int frame, float fraction) {
        return ((frame & 3) * TILE_SIZE + 0.5F + fraction * (TILE_SIZE - 1)) / ATLAS_WIDTH;
    }

    private static float textureV(Sprite sprite, float fraction) {
        return (sprite.row * TILE_SIZE + 0.5F + fraction * (TILE_SIZE - 1)) / ATLAS_HEIGHT;
    }

    private void vertex(Vec3 point, float u, float v, int tint, float opacity) {
        vertices.addVertex((float)(point.x - cameraPosition.x), (float)(point.y - cameraPosition.y), (float)(point.z - cameraPosition.z))
                .setUv(u, v)
                .setColor(tint >> 16 & 255, tint >> 8 & 255, tint & 255, (int)(Mth.clamp(opacity, 0, 1) * 255));
    }
}
