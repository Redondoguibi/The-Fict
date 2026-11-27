package com.redondoguibi.fict;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import static com.redondoguibi.fict.SiftVisual.Kind.*;

final class SiftCombatEffects {
    private SiftCombatEffects() {}

    static void singer(ServerLevel level, SiftMob singer, Entity target) {
        Vec3 end = body(target);
        Vec3 origin = singer.getEyePosition().add(0, -0.20, 0);
        Vec3 toward = end.subtract(origin).multiply(1, 0, 1).normalize();
        new SiftVisual(SINGER, origin.add(toward.scale(0.34)), end, singer.getId(), target.getId(), 1, 0).send(level);
    }

    static void lungeWindup(ServerLevel level, SiftMob mob, Vec3 heading) {
        boolean stalker = mob.species() == SiftSpecies.STALKER;
        Vec3 origin = mob.position();
        new SiftVisual(stalker ? STALKER_CHARGE : NESTER_CHARGE, origin, origin.add(heading),
                mob.getId(), -1, 1, 0).send(level);
        level.playSound(null, mob.blockPosition(),
                SiftSounds.get("entity." + mob.species().id + ".lunge_windup"), SoundSource.HOSTILE, 0.8F, 1);
    }

    static void lungeRelease(ServerLevel level, SiftMob mob, Vec3 heading) {
        boolean stalker = mob.species() == SiftSpecies.STALKER;
        Vec3 origin = body(mob);
        new SiftVisual(stalker ? STALKER_DASH : NESTER_DASH, origin, origin.add(heading),
                mob.getId(), -1, 1, 0).send(level);
    }

    static void melee(ServerLevel level, SiftMob mob, Entity victim, boolean hit) {
        var kind = switch (mob.species()) {
            case STALKER -> STALKER_HIT;
            case NESTER -> NESTER_HIT;
            case POLLINATOR -> TONGUE;
            default -> SWIPE;
        };
        int tint = switch (mob.species()) {
            case STALKER -> 0x9262f0;
            case NESTER -> 0xf26e42;
            case BLOOMBUD, SEEDLING -> 0xb4d55a;
            case FUSEFLY -> 0xffb440;
            default -> 0x66d9e0;
        };
        new SiftVisual(kind, body(mob), body(victim), mob.getId(), victim.getId(), hit ? 1 : 0, tint).send(level);
        if (hit && (mob.species() == SiftSpecies.STALKER || mob.species() == SiftSpecies.NESTER
                || mob.species() == SiftSpecies.BLOOMBUD)) {
            String event = mob.species() == SiftSpecies.BLOOMBUD ? "melee_hit" : "lunge_hit";
            level.playSound(null, mob.blockPosition(),
                    SiftSounds.get("entity." + mob.species().id + "." + event), SoundSource.HOSTILE, 0.8F, 1);
        }
    }

    static void projectileImpact(ServerLevel level, SiftSpit projectile, HitResult hit) {
        Vec3 pos = hit.getLocation();
        int face = hit instanceof BlockHitResult block ? block.getDirection().get3DDataValue() : -1;
        // For a projectile cue, target carries the struck face and tint carries the stable projectile ID.
        new SiftVisual(PROJECTILE_IMPACT, pos, pos.add(projectile.getDeltaMovement()), projectile.getId(), face,
                1, projectile.shot().id).send(level);
        var sound = switch (projectile.shot()) {
            case ICHOR_POD -> SiftSounds.get("entity.pollinator.projectile_impact");
            case SCULK_DART -> SiftSounds.get("entity.scavenger.projectile_impact");
            case SENTINEL_ROTOR -> SiftSounds.get("entity.sentinel.projectile_impact");
            case BLUE_GLOB -> SiftSounds.get("entity.hurler.projectile_impact");
            case THORN_BURR -> SiftSounds.get("entity.roamroot.projectile_impact");
        };
        level.playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.HOSTILE, 0.65F, 1);
    }

    static void globBurst(ServerLevel level, SiftSpit projectile, double radius) {
        Vec3 pos = projectile.position();
        new SiftVisual(GLOB_BURST, pos, pos, projectile.getId(), -1, (float)radius, 0).send(level);
    }

    static void sproutCharge(ServerLevel level, SiftMob sprout) {
        Vec3 origin = sproutTip(sprout);
        new SiftVisual(SPROUT_CHARGE, origin, origin, sprout.getId(), -1, 1, 0).send(level);
        level.playSound(null, sprout.blockPosition(), SiftSounds.get("entity.sprout.support_charge"), SoundSource.HOSTILE, 0.75F, 1);
    }

    static void sproutBeam(ServerLevel level, SiftMob sprout, net.minecraft.world.entity.LivingEntity ally) {
        new SiftVisual(SPROUT_BEAM, sproutTip(sprout), body(ally), sprout.getId(), ally.getId(), 1, 0).send(level);
        level.playSound(null, sprout.blockPosition(), SiftSounds.get("entity.sprout.support_beam"), SoundSource.HOSTILE, 0.8F, 1);
    }

    static void sproutBreak(ServerLevel level, SiftMob sprout, net.minecraft.world.entity.LivingEntity ally) {
        Vec3 origin = sproutTip(sprout);
        Vec3 end = ally.level() == level && sprout.distanceToSqr(ally) <= 144 ? body(ally) : origin;
        new SiftVisual(SPROUT_BREAK, origin, end, sprout.getId(), ally.getId(), 1, 0).send(level);
        level.playSound(null, sprout.blockPosition(), SiftSounds.get("entity.sprout.support_break"), SoundSource.HOSTILE, 0.7F, 1);
    }

    static void enrage(ServerLevel level, SiftMob ally) {
        new SiftVisual(ENRAGE, body(ally), body(ally), ally.getId(), -1, 1, 0).send(level);
    }

    static void fuseflyBurst(ServerLevel level, SiftMob fusefly) {
        Vec3 pos = body(fusefly);
        new SiftVisual(FUSEFLY, pos, pos, fusefly.getId(), -1, 2.0F, 0).send(level);
    }

    static void soulTransfer(ServerLevel level, BlockPos pos, boolean restoring) {
        Vec3 crown = Vec3.atBottomCenterOf(pos).add(0, 1.95, 0);
        debris(level, SiftParticles.SOUL_FRAGMENT.get(), crown, restoring ? 14 : 10, 0.28, 0.04);
        level.sendParticles(SiftParticles.SINGER_WAVE.get(), crown.x, crown.y, crown.z,
                0, 0, restoring ? -0.10 : 0.12, 0, 1);
    }

    private static Vec3 body(Entity entity) {
        return new Vec3(entity.getX(), entity.getY(0.62), entity.getZ());
    }

    private static Vec3 sproutTip(SiftMob sprout) {
        return new Vec3(sprout.getX(), sprout.getY(0.18), sprout.getZ());
    }

    private static void debris(ServerLevel level, ParticleOptions type, Vec3 pos, int count, double spread, double speed) {
        level.sendParticles(type, pos.x, pos.y, pos.z, count, spread, spread * 0.7, spread, speed);
    }
}
