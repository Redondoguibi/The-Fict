package com.redondoguibi.fict;

import java.util.EnumSet;

import net.minecraft.world.entity.ai.goal.Goal;

final class SiftRangedGoal extends Goal {
    private final SiftMob mob;
    private final boolean pollinator;
    private int cooldown;
    private int visibleTicks;

    SiftRangedGoal(SiftMob mob) {
        this.mob = mob;
        pollinator = mob.species() == SiftSpecies.POLLINATOR;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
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
        visibleTicks = 0;
        mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        var target = mob.getTarget();
        if (target == null) {
            return;
        }
        cooldown = Math.max(0, cooldown - 1);
        boolean visible = mob.getSensing().hasLineOfSight(target);
        visibleTicks = visible ? Math.min(visibleTicks + 1, 12) : 0;
        double distance = mob.distanceToSqr(target);
        double range = pollinator ? 13 : mob.species() == SiftSpecies.HURLER ? 12 : 15;
        mob.getLookControl().setLookAt(target, 30, 30);
        if (!visible || distance > range * range) {
            if (mob.tickCount % 10 == 0) {
                mob.getNavigation().moveTo(target, 1.0);
            }
            return;
        }
        mob.getNavigation().stop();
        if (cooldown != 0 || visibleTicks < 12 || mob.hasPendingRangedShot()) {
            return;
        }
        if (pollinator && distance < 2.65 * 2.65) {
            mob.doHurtTarget(target);
            cooldown = 30;
        } else {
            mob.performRangedAttack(target, 1);
            cooldown = SiftCombatTiming.rangedCooldownTicks(mob.species());
        }
    }
}
