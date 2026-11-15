package com.redondoguibi.fict;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

final class SiftMonarchGoal extends Goal {
    private static final int FIRST_ACTION_KIND = 3;
    private static final int SHARDS_PER_RING = 8;
    private final SiftMonarch mob;
    private final Set<UUID> dashHits = new HashSet<>();
    private Move move;
    private long started;
    private long nextStrike;
    private long nextCalamity;
    private long nextSummon;
    private long nextEcho;
    private Vec3 heading = Vec3.ZERO;
    private boolean dashBlocked;
    private boolean airborne;

    SiftMonarchGoal(SiftMonarch mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    enum Move {
        SPAWN("spawn", 70, "spawn"),
        SWEEP("sweep", 57, "sweep_draw"),
        DASH("dash", 30, "dash_draw"),
        DASH_SLASH("dash_slash", 24, null),
        LEAP("leap", 24, "calamity_draw"),
        DIVE("dive", 15, "calamity_dive"),
        COMBO_SLASH("combo_slash", 32, null),
        COMBO_DASH("combo_dash", 33, "calamity_dash_draw"),
        SECOND_LEAP("second_leap", 26, "calamity_return"),
        STOMP("stomp", 18, null),
        SUMMON("summon", 64, "summon"),
        CLONE("clone", 76, "clone");

        private static final Move[] BY_INDEX = values();
        final String role;
        final int ticks;
        final String cue;

        Move(String role, int ticks, String cue) {
            this.role = "monarch_" + role;
            this.ticks = ticks;
            this.cue = cue;
        }

        static Move fromKind(int kind) {
            int index = kind - FIRST_ACTION_KIND;
            return index >= 0 && index < BY_INDEX.length ? BY_INDEX[index] : null;
        }
    }

    @Override
    public boolean canUse() {
        return move == Move.SPAWN || mob.getTarget() != null && mob.canStrike(mob.getTarget());
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
        move = null;
        mob.triggerActionKind(2);
    }

    void entrance() {
        nextSummon = mob.level().getGameTime() + 240;
        begin(Move.SPAWN, null);
    }

    @Override
    public void tick() {
        if (!(mob.level() instanceof ServerLevel level)) {
            return;
        }
        long now = level.getGameTime();
        LivingEntity target = mob.getTarget();
        if (move != null) {
            int elapsed = (int) (now - started);
            updateMove(level, target, elapsed);
            if (elapsed >= move.ticks) {
                advance(target, now);
            }
        } else if (target != null) {
            approach(level, target, now);
        }
    }

    private void approach(ServerLevel level, LivingEntity target, long now) {
        double distance = mob.distanceTo(target);
        if (nextSummon == 0) {
            nextSummon = now + 240;
        }
        mob.getLookControl().setLookAt(target, 30, 30);
        if (distance <= 5 && mob.clearStrike(level, target)) {
            mob.getNavigation().stop();
        } else if (now % 6 == 0) {
            mob.getNavigation().moveTo(target, 1.12);
        }
        if (!mob.onGround() || now < nextStrike || distance > 14 || !mob.clearStrike(level, target)) {
            return;
        }
        float remaining = mob.getHealth() / mob.getMaxHealth();
        if (!mob.isEcho() && remaining <= 0.65F && !mob.hasSummonedEcho() && now >= nextEcho) {
            nextEcho = now + 200;
            begin(Move.CLONE, target);
        } else if (!mob.isEcho() && remaining <= 0.8F && now >= nextCalamity) {
            nextCalamity = now + 320;
            begin(Move.LEAP, target);
        } else if (!mob.isEcho() && now >= nextSummon && mob.getRandom().nextInt(5) == 0) {
            nextSummon = now + 540;
            begin(Move.SUMMON, target);
        } else if (distance <= 5) {
            begin(Move.SWEEP, target);
        } else {
            begin(Move.DASH, target);
        }
    }

    private void begin(Move next, LivingEntity target) {
        move = next;
        started = mob.level().getGameTime();
        mob.getNavigation().stop();
        mob.setDeltaMovement(0, mob.getDeltaMovement().y, 0);
        if (target != null) {
            Vec3 difference = target.position().subtract(mob.position());
            heading = new Vec3(difference.x, 0, difference.z).normalize();
        }
        faceHeading();
        mob.triggerActionKind(next.ordinal() + FIRST_ACTION_KIND);
        dashHits.clear();
        dashBlocked = false;
        if (next.cue != null) {
            mob.cue(next == Move.SPAWN && mob.isEcho() ? "echo_spawn" : next.cue, 1.35F);
        }
    }

    private void advance(LivingEntity target, long now) {
        Move next = switch (move) {
            case DASH -> Move.DASH_SLASH;
            case LEAP -> Move.DIVE;
            case DIVE -> Move.COMBO_SLASH;
            case COMBO_SLASH -> Move.COMBO_DASH;
            case COMBO_DASH -> Move.SECOND_LEAP;
            case SECOND_LEAP -> Move.STOMP;
            default -> null;
        };
        if (next == null) {
            move = null;
            nextStrike = now + (mob.isEcho() ? 30 : 16);
        } else {
            begin(next, target);
        }
    }

    private void updateMove(ServerLevel level, LivingEntity target, int elapsed) {
        faceHeading();
        switch (move) {
            case SPAWN -> {
                if (elapsed == 14) {
                    groundBurst(level, 15);
                }
            }
            case SWEEP -> {
                if (elapsed == 24) {
                    arc(level, "sweep_hit", 4.7, 0.4, 9);
                    spawnRing(level, target);
                }
            }
            case DASH -> {
                if (elapsed == 19) mob.cue("dash_rush", 1.25F);
                if (elapsed >= 20 && elapsed <= 27) dash(level, target, elapsed % 2 == 0, 1.05, 7);
                if (elapsed == 24) clawSparks(level, 3.2);
            }
            case DASH_SLASH -> {
                if (elapsed == 3) arc(level, "dash_hit", 4, 0.1, 9);
            }
            case LEAP -> {
                if (elapsed == 16) leap(level, 0.49, 0.34);
            }
            case DIVE -> {
                if (elapsed == 8) {
                    landAndImpact(level, 4.4, 11);
                    spawnRing(level, target);
                }
            }
            case COMBO_SLASH -> {
                if (elapsed == 14 || elapsed == 23) arc(level, "calamity_slash", 4.5, 0.05, 8);
            }
            case COMBO_DASH -> {
                if (elapsed == 13) mob.cue("calamity_dash_rush", 1.2F);
                if (elapsed >= 14 && elapsed <= 23) dash(level, target, elapsed % 3 == 0, 0.78, 8);
                if (elapsed == 26) arc(level, "calamity_dash_hit", 4.2, 0.15, 9);
            }
            case SECOND_LEAP -> {
                if (elapsed == 12 || elapsed == 16 || elapsed == 20) {
                    spawnShard(level, target, mob.position().add(0, 0.3, 0), 94);
                }
                if (elapsed == 14) leap(level, 0.52, 0.42);
            }
            case STOMP -> {
                if (elapsed == 8) {
                    mob.cue("calamity_stomp", 1.6F);
                    landAndImpact(level, 5, 13);
                }
            }
            case SUMMON -> {
                if (elapsed == 31) {
                    mob.summonReinforcements(level);
                    groundBurst(level, 23);
                }
            }
            case CLONE -> {
                if (elapsed == 25) {
                    mob.summonEcho(level);
                    groundBurst(level, 28);
                }
            }
        }
    }

    private void faceHeading() {
        if (heading.lengthSqr() > 0) {
            float yaw = (float) Math.toDegrees(Math.atan2(-heading.x, heading.z));
            mob.setYRot(yaw);
            mob.setYBodyRot(yaw);
            mob.setYHeadRot(yaw);
        }
    }

    private void leap(ServerLevel level, double vertical, double forward) {
        if (level.noCollision(mob, mob.getBoundingBox().move(0, 0.75, 0))) {
            mob.setDeltaMovement(heading.scale(forward).add(0, vertical, 0));
            mob.hasImpulse = true;
            airborne = true;
        }
    }

    private void dash(ServerLevel level, LivingEntity target, boolean leaveShard, double speed, float damage) {
        Vec3 step = heading.scale(speed);
        if (!dashBlocked) {
            BlockPos nextFloor = BlockPos.containing(mob.position().add(step).add(0, -0.25, 0));
            Vec3 start = mob.position();
            if (level.getBlockState(nextFloor).isFaceSturdy(level, nextFloor, Direction.UP)) {
                mob.move(MoverType.SELF, step);
            }
            dashBlocked = mob.position().distanceToSqr(start) < step.lengthSqr() * 0.25;
        }
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                mob.getBoundingBox().inflate(0.72, 0.25, 0.72), mob::canStrike)) {
            if (!dashHits.contains(victim.getUUID()) && mob.clearStrike(level, victim)) {
                dashHits.add(victim.getUUID());
                mob.strike(victim, damage);
            }
        }
        if (leaveShard && !dashBlocked) {
            spawnShard(level, target, mob.position().add(0, 0.45, 0), 100);
        }
    }

    private void arc(ServerLevel level, String sound, double distance, double cone, float damage) {
        mob.cue(sound, 1.35F);
        clawSparks(level, distance * 0.66);
        hitArea(level, distance, cone, damage);
    }

    private void landAndImpact(ServerLevel level, double distance, float damage) {
        if (airborne && !mob.onGround()) {
            mob.move(MoverType.SELF, new Vec3(0, -3.5, 0));
            mob.setDeltaMovement(0, 0, 0);
        }
        airborne = false;
        if (!mob.onGround()) {
            return;
        }
        groundBurst(level, 30);
        hitArea(level, distance, -1, damage);
    }

    private void hitArea(ServerLevel level, double range, double cone, float damage) {
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                mob.getBoundingBox().inflate(range, 1, range), mob::canStrike)) {
            Vec3 offset = target.position().subtract(mob.position());
            Vec3 horizontal = new Vec3(offset.x, 0, offset.z);
            if (Math.abs(offset.y) <= 2.5 && horizontal.lengthSqr() <= range * range
                    && horizontal.normalize().dot(heading) >= cone && mob.clearStrike(level, target)) {
                mob.strike(target, damage);
            }
        }
    }

    private void spawnRing(ServerLevel level, LivingEntity target) {
        if (mob.isEcho()) {
            return;
        }
        for (int i = 0; i < SHARDS_PER_RING; i++) {
            double angle = i * Math.PI * 2 / SHARDS_PER_RING;
            Vec3 origin = mob.position().add(Math.sin(angle) * 2.9, 0.62, Math.cos(angle) * 2.9);
            spawnShard(level, target, origin, 91 + i * 2);
        }
    }

    private void spawnShard(ServerLevel level, LivingEntity target, Vec3 position, int delay) {
        if (!mob.isEcho() && target != null && level.getBlockState(BlockPos.containing(position)).isAir()) {
            level.addFreshEntity(new SiftMonarchShard(level, mob, target, position, delay));
        }
    }

    private void clawSparks(ServerLevel level, double reach) {
        Vec3 side = new Vec3(heading.z, 0, -heading.x);
        for (int i = -3; i <= 3; i++) {
            double sweep = i * 0.3;
            Vec3 point = mob.position().add(heading.scale(Math.cos(sweep) * reach))
                    .add(side.scale(Math.sin(sweep) * reach)).add(0, 1.05 + i * 0.16, 0);
            level.sendParticles(SiftParticles.SCULK_FLAKE.get(), point.x, point.y, point.z, 3, 0.13, 0.08, 0.13, 0.06);
        }
    }

    private void groundBurst(ServerLevel level, int count) {
        var floor = level.getBlockState(mob.blockPosition().below());
        if (!floor.isAir()) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, floor), mob.getX(), mob.getY() + 0.12,
                    mob.getZ(), count, 1.5, 0.15, 1.5, 0.19);
        }
        level.sendParticles(SiftParticles.SOUL_FRAGMENT.get(), mob.getX(), mob.getY() + 0.45,
                mob.getZ(), count / 2, 1.4, 0.16, 1.4, 0.13);
    }
}
