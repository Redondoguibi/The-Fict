package com.redondoguibi.fict;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import static com.redondoguibi.fict.SiftVfxMesh.*;
import static com.redondoguibi.fict.SiftVfxMesh.Sprite.*;

final class SiftVfxScenes {
    private SiftVfxScenes() {}

    static void render(SiftVfxMesh mesh, SiftVfxRenderer.ActiveEffect effect, ClientLevel level, float partial) {
        float time = effect.elapsed(partial);
        var visual = effect.visual;
        switch (visual.kind()) {
            case SINGER -> singer(mesh, visual.origin(), visual.end(), time);
            case STALKER_DASH, STALKER_HIT -> claws(mesh, effect, level.getEntity(visual.actor()), partial, time);
            case PROJECTILE_IMPACT -> SiftProjectileVfx.renderImpact(mesh, visual, time);
            case GLOB_BURST -> stain(mesh, effect.stain, level, time);
            case SPROUT_BEAM -> {
                Vec3 from = effect.origin(level, partial);
                Vec3 to = effect.target(level, partial);
                mesh.tendril((int)(time / 5), from, tendrilBend(from, to, time), to, Mth.clamp(time / 4, 0, 0.94F));
            }
            default -> {}
        }
    }

    private static void singer(SiftVfxMesh mesh, Vec3 start, Vec3 end, float time) {
        Vec3 delta = end.subtract(start);
        if (delta.lengthSqr() < 0.01) {
            return;
        }
        Basis plane = Basis.facing(delta.normalize());
        for (int echo = 0; echo < 3; echo++) {
            float p = (time - echo * 3.5F) / (10 + echo * 2);
            if (p <= 0 || p >= 1) {
                continue;
            }
            double range = 1 - echo * 0.19;
            Vec3 center = start.add(delta.scale(range * p)).add(0, echo * 0.08, 0);
            double size = (1.05 + p * 1.02) * (1 - echo * 0.16);
            float opacity = Math.min(1, p * 12) * Math.min(1, (1 - p) * 3) * (1 - echo * 0.19F);
            mesh.stamp(ECHO, (int)(p * 4), center, plane, size, size * 1.18, UNTINTED, opacity);
        }
    }

    private static void claws(SiftVfxMesh mesh, SiftVfxRenderer.ActiveEffect effect, Entity actor, float partial, float time) {
        if (actor == null) {
            return;
        }
        boolean lunge = effect.visual.kind() == SiftVisual.Kind.STALKER_DASH;
        float p = (time - (lunge ? 1 : 0)) / (lunge ? 8 : 6);
        if (p <= 0 || p >= 1) {
            return;
        }
        Vec3 forward = Vec3.directionFromRotation(0, actor.getYRot());
        Vec3 across = UP.cross(forward);
        float opacity = Math.min(p * 8, 1) * (1 - p);
        for (int hand = 0; hand < 2; hand++) {
            boolean left = hand == 0;
            Vec3 claw = effect.claw(actor, left, partial);
            Basis plane = new Basis(forward.scale(left ? 1 : -1).add(across.scale(0.35)).normalize(), UP);
            double size = lunge ? 0.94 : 0.69;
            mesh.stamp(SCRAPE, (int)(p * 4), claw, plane, size, size * 0.76, UNTINTED, opacity);
        }
    }

    private static void stain(SiftVfxMesh mesh, BlockHitResult surface, ClientLevel level, float time) {
        if (surface == null) {
            return;
        }
        Vec3 center = surface.getLocation().add(0, 0.016, 0);
        double size = Math.min(1.62, 0.62 + time * 0.21);
        int frame = time < 3 ? 0 : time < 7 ? 1 : time < 22 ? 2 : 3;
        float alpha = Math.min(1, (32 - time) / 9);
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                var support = surface.getBlockPos().offset(x, 0, z);
                if (SiftAttackEmitters.canHoldStain(level, support)) {
                    mesh.stain(frame, center, support, size, alpha);
                }
            }
        }
    }

    static Vec3 tendrilBend(Vec3 from, Vec3 to, float time) {
        double sag = Math.min(0.44, from.distanceTo(to) * 0.1);
        Vec3 middle = from.lerp(to, 0.53);
        double y = Math.max(Math.min(from.y, to.y) - 0.04, middle.y - sag + Mth.sin(time * 0.26F) * sag * 0.32);
        return new Vec3(middle.x, y, middle.z);
    }
}
