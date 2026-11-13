package com.redondoguibi.fict;

import java.util.EnumSet;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

final class SiftLungeGoal extends Goal {
    private final SiftMob mob;
    private final boolean stalker;
    private int windup;
    private int lunging;
    private int cooldown;
    private Vec3 heading = Vec3.ZERO;

    SiftLungeGoal(SiftMob mob) {
        this.mob = mob;
        stalker = mob.species() == SiftSpecies.STALKER;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        return mob.getTarget() != null && mob.getTarget().isAlive();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void stop() {
        windup = 0;
        lunging = 0;
        mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        var target = mob.getTarget();
        if (target == null) {
            return;
        }
        cooldown = Math.max(0, cooldown - 1);
        if (lunging > 0) {
            lunging--;
            if (mob.isWithinMeleeAttackRange(target) && mob.getSensing().hasLineOfSight(target)) {
                mob.landLunge(target);
                lunging = 0;
                mob.setDeltaMovement(0, mob.getDeltaMovement().y, 0);
            } else if (!mob.horizontalCollision && canAdvance()) {
                mob.setDeltaMovement(heading.x, mob.getDeltaMovement().y, heading.z);
            } else {
                lunging = 0;
                mob.setDeltaMovement(0, mob.getDeltaMovement().y, 0);
            }
            return;
        }

        mob.getLookControl().setLookAt(target, 45, 30);
        if (windup > 0) {
            if (--windup == 0) {
                lunging = stalker ? 9 : 6;
                cooldown = stalker ? 36 : 28;
                mob.triggerAction();
                if (mob.level() instanceof ServerLevel level) {
                    SiftCombatEffects.lungeRelease(level, mob, heading);
                }
            }
            return;
        }
        double distance = mob.distanceToSqr(target);
        double reach = stalker ? 6.25 : 4.0;
        if (cooldown == 0 && distance <= reach * reach && mob.onGround() && mob.getSensing().hasLineOfSight(target)) {
            Vec3 delta = target.position().subtract(mob.position());
            heading = new Vec3(delta.x, 0, delta.z).normalize().scale(stalker ? 0.78 : 0.64);
            windup = stalker ? 12 : 8;
            mob.getNavigation().stop();
            mob.setDeltaMovement(0, mob.getDeltaMovement().y, 0);
            mob.triggerAnim("movement", "windup");
            if (mob.level() instanceof ServerLevel level) {
                SiftCombatEffects.lungeWindup(level, mob, heading);
            }
        } else if (mob.isWithinMeleeAttackRange(target)) {
            mob.getNavigation().stop();
        } else if (mob.tickCount % 6 == 0) {
            mob.getNavigation().moveTo(target, 1.35);
        }
    }

    private boolean canAdvance() {
        BlockPos next = BlockPos.containing(mob.position().add(heading));
        return !mob.level().getBlockState(next).is(SiftBlocks.PORTAL.get())
                && (!mob.level().getBlockState(next.below()).isAir() || !mob.level().getBlockState(next.below(2)).isAir());
    }
}
