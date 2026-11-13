package com.redondoguibi.fict;

import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * Makes the visual attack begin during the windup and applies contact damage
 * on the impact frame. Intended for the MCD2-skinned Fusefly and Sprout.
 */
final class SiftAnimatedMeleeGoal extends Goal {
    private final SiftMob mob;
    private int windup;
    private int cooldown;

    SiftAnimatedMeleeGoal(SiftMob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return mob.getTarget() != null && mob.getTarget().isAlive();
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
        windup = 0;
        mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        var target = mob.getTarget();
        if (target == null || !target.isAlive()) {
            return;
        }
        if (cooldown > 0) {
            cooldown--;
        }
        mob.getLookControl().setLookAt(target, 30, 30);

        if (windup > 0) {
            mob.getNavigation().stop();
            if (--windup == 0 && mob.isWithinMeleeAttackRange(target)
                    && mob.getSensing().hasLineOfSight(target)) {
                mob.completeMeleeHit(target);
            }
            return;
        }

        if (!mob.isWithinMeleeAttackRange(target) || !mob.getSensing().hasLineOfSight(target)) {
            if (mob.tickCount % 6 == 0) {
                mob.getNavigation().moveTo(target, 1.08);
            }
            return;
        }
        mob.getNavigation().stop();
        if (cooldown == 0) {
            // Begin animation now; contact happens later at the visible strike.
            mob.triggerAction();
            windup = SiftCombatTiming.meleeWindupTicks(mob.species());
            cooldown = SiftCombatTiming.meleeIntervalTicks(mob.species());
        }
    }
}
