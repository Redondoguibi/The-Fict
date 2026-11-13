package com.redondoguibi.fict;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

final class SiftAttackEmitters {
    private SiftAttackEmitters() {}

    static void onCue(ClientLevel level, SiftVisual cue) {
        Vec3 start = cue.origin();
        Vec3 end = cue.end();
        Vec3 direction = end.subtract(start).normalize();
        switch (cue.kind()) {
            case SINGER -> scatter(level, SiftParticles.SIFT_NOTE.get(), start, direction.scale(0.08), 3, 0.10, 0.07);
            case NESTER_HIT -> {
                Entity nester = level.getEntity(cue.actor());
                if (nester != null) {
                    kickGround(level, nester.position().add(direction.multiply(0.42, 0, 0.42)), direction.scale(0.22), 6);
                }
                if (cue.size() > 0) {
                    scatter(level, ParticleTypes.CRIT, end, direction.scale(0.16), 4, 0.15, 0.11);
                }
            }
            case STALKER_HIT -> {
                if (cue.size() > 0) {
                    scatter(level, SiftParticles.SCULK_FLAKE.get(), end, direction.scale(0.12), 6, 0.14, 0.14);
                }
            }
            case TONGUE -> {
                if (cue.size() > 0) {
                    scatter(level, SiftParticles.ICHOR_DROP.get(), end, direction.scale(0.06), 4, 0.10, 0.09);
                }
            }
            case SWIPE -> {
                if (cue.size() > 0) {
                    ParticleOptions material = cue.tint() == 0xb4d55a ? SiftParticles.SPROUT_POLLEN.get() : ParticleTypes.CRIT;
                    scatter(level, material, end, direction.scale(0.10), 4, 0.14, 0.12);
                }
            }
            case PROJECTILE_IMPACT -> SiftProjectileVfx.impact(level, cue);
            case GLOB_BURST -> scatter(level, SiftParticles.ICHOR_DROP.get(), start.add(0, 0.09, 0),
                    new Vec3(0, 0.19, 0), 19, 0.19, 0.30);
            case SPROUT_BREAK -> {
                Vec3 bend = SiftVfxScenes.tendrilBend(start, end, 0);
                scatter(level, SiftParticles.SPROUT_POLLEN.get(), bend, new Vec3(0, -0.04, 0), 6, 0.23, 0.09);
            }
            case ENRAGE -> scatter(level, SiftParticles.SPROUT_POLLEN.get(), start, new Vec3(0, 0.15, 0), 9, 0.43, 0.10);
            case FUSEFLY -> {
                scatter(level, SiftParticles.FUSE_EMBER.get(), start, new Vec3(0, 0.12, 0), 18, 0.13, 0.31);
                scatter(level, SiftParticles.FUSE_SOOT.get(), start, new Vec3(0, 0.08, 0), 8, 0.33, 0.13);
            }
            default -> {}
        }
    }

    static void tick(ClientLevel level, SiftVfxRenderer.ActiveEffect effect, Entity actor, Vec3 movement) {
        if (actor == null) {
            return;
        }
        int age = effect.age;
        switch (effect.visual.kind()) {
            case NESTER_CHARGE -> {
                if (age == 5) {
                    Vec3 forward = effect.visual.end().subtract(effect.visual.origin()).normalize();
                    kickGround(level, actor.position().subtract(forward.scale(0.28)), forward.scale(-0.11), 4);
                }
            }
            case NESTER_DASH -> {
                if (age <= 9 && movement.horizontalDistanceSqr() > 0.035 && movement.lengthSqr() < 4) {
                    Vec3 track = actor.position().subtract(movement.scale(0.43));
                    Vec3 outward = SiftVfxMesh.UP.cross(movement).normalize().scale(actor.getBbWidth() * 0.42);
                    Vec3 back = movement.scale(-0.40);
                    kickGround(level, track.add(outward), back.add(outward.scale(0.18)), 4);
                    kickGround(level, track.subtract(outward), back.subtract(outward.scale(0.18)), 4);
                }
            }
            case STALKER_CHARGE, STALKER_DASH -> {
                if ((age & 1) == 0 && age <= 10) {
                    Vec3 drift = movement.lengthSqr() < 4 ? movement.scale(-0.24) : Vec3.ZERO;
                    scatter(level, SiftParticles.SCULK_FLAKE.get(), effect.claw(actor, true, 1), drift, 1, 0.06, 0.07);
                    scatter(level, SiftParticles.SCULK_FLAKE.get(), effect.claw(actor, false, 1), drift, 1, 0.06, 0.07);
                }
            }
            case SPROUT_CHARGE -> {
                if (age % 3 == 0 && age < 16) {
                    scatter(level, SiftParticles.SPROUT_POLLEN.get(), effect.origin(level, 1),
                            new Vec3(0, -0.06, 0), 3, 0.26, 0.06);
                }
            }
            case SPROUT_BEAM -> {
                if (age % 5 == 0 && level.getEntity(effect.visual.target()) != null) {
                    Vec3 from = effect.origin(level, 1);
                    Vec3 to = effect.target(level, 1);
                    Vec3 bend = SiftVfxScenes.tendrilBend(from, to, age);
                    Vec3 source = from.lerp(bend, level.random.nextDouble());
                    scatter(level, SiftParticles.SPROUT_POLLEN.get(), source, to.subtract(from).scale(0.055), 2, 0.06, 0.04);
                }
            }
            default -> {}
        }
    }

    static BlockHitResult stainFloor(ClientLevel level, Vec3 center) {
        BlockHitResult hit = floor(level, center, 0.95);
        return hit != null && canHoldStain(level, hit.getBlockPos()) ? hit : null;
    }

    static boolean canHoldStain(ClientLevel level, BlockPos pos) {
        return level.getFluidState(pos.above()).isEmpty()
                && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
                && level.getBlockState(pos).isCollisionShapeFullBlock(level, pos);
    }

    private static void kickGround(ClientLevel level, Vec3 feet, Vec3 bias, int count) {
        BlockHitResult hit = floor(level, feet, 0.42);
        if (hit == null) {
            return;
        }
        var state = level.getBlockState(hit.getBlockPos());
        if (state.getRenderShape() != RenderShape.INVISIBLE) {
            var debris = new BlockParticleOption(ParticleTypes.BLOCK, state).setPos(hit.getBlockPos());
            scatter(level, debris, hit.getLocation().add(0, 0.11, 0), bias.add(0, 0.14, 0), count, 0.24, 0.16);
        }
    }

    private static BlockHitResult floor(ClientLevel level, Vec3 point, double depth) {
        BlockHitResult hit = level.clip(new ClipContext(point.add(0, 0.21, 0), point.add(0, -depth, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, CollisionContext.empty()));
        return hit.getType() == HitResult.Type.BLOCK && hit.getDirection() == Direction.UP
                && level.getFluidState(hit.getBlockPos()).isEmpty() ? hit : null;
    }

    private static void scatter(ClientLevel level, ParticleOptions material, Vec3 at, Vec3 velocity,
                                int count, double spread, double force) {
        RandomSource random = level.getRandom();
        for (int i = 0; i < count; i++) {
            double x = at.x + (random.nextDouble() - 0.5) * spread;
            double y = at.y + random.nextDouble() * spread * 0.33;
            double z = at.z + (random.nextDouble() - 0.5) * spread;
            double vx = velocity.x + (random.nextDouble() - 0.5) * force * 2;
            double vy = velocity.y + (random.nextDouble() - 0.5) * force;
            double vz = velocity.z + (random.nextDouble() - 0.5) * force * 2;
            level.addParticle(material, x, y, z, vx, vy, vz);
        }
    }
}
