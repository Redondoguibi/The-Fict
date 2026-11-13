package com.redondoguibi.fict;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

final class SiftSproutGoal extends Goal {
    private static final ResourceLocation BEAM = TheFict.id("sprout_beam");
    private static final ResourceLocation ENRAGED = TheFict.id("sprout_enraged");
    private final SiftMob sprout;
    private SiftMob recipient;
    private int elapsed;
    private int nextCast;
    private boolean applied;

    SiftSproutGoal(SiftMob sprout) {
        this.sprout = sprout;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!(sprout.level() instanceof ServerLevel level) || sprout.getTarget() == null || sprout.tickCount < nextCast) {
            return false;
        }
        nextCast = sprout.tickCount + 20;
        recipient = level.getEntitiesOfClass(SiftMob.class, sprout.getBoundingBox().inflate(8),
                mob -> mob != sprout && mob.isAlive() && mob.species().isSifter() && mob.getTarget() != null
                        && !mob.getAttribute(Attributes.MAX_HEALTH).hasModifier(BEAM)
                        && sprout.getSensing().hasLineOfSight(mob)).stream()
                .min(Comparator.comparing((SiftMob mob) -> mob.species() != SiftSpecies.POLLINATOR)
                        .thenComparingDouble(sprout::distanceToSqr)).orElse(null);
        return recipient != null;
    }

    @Override
    public boolean canContinueToUse() {
        return recipient != null && recipient.isAlive() && recipient.level() == sprout.level()
                && elapsed < SiftCombatTiming.supportDurationTicks() && sprout.distanceToSqr(recipient) <= 100 && sprout.getSensing().hasLineOfSight(recipient);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        elapsed = 0;
        sprout.getNavigation().stop();
        sprout.triggerSupportAction();
        if (sprout.level() instanceof ServerLevel level) {
            SiftCombatEffects.sproutCharge(level, sprout);
        }
    }

    @Override
    public void tick() {
        if (recipient == null || !(sprout.level() instanceof ServerLevel level)) {
            return;
        }
        sprout.setDeltaMovement(Vec3.ZERO);
        sprout.setSpeed(0);
        sprout.getLookControl().setLookAt(recipient, 30, 30);
        if (++elapsed == 16 && !recipient.getAttribute(Attributes.MAX_HEALTH).hasModifier(BEAM)) {
            boost(recipient, BEAM, false);
            applied = true;
            SiftCombatEffects.sproutBeam(level, sprout, recipient);
        }
        if (applied && elapsed % 8 == 0) {
            recipient.heal(1);
        }
    }

    @Override
    public void stop() {
        sprout.endSupportAction();
        if (recipient != null) {
            nextCast = sprout.tickCount + 60;
            if (applied) {
                for (var attribute : List.of(Attributes.MAX_HEALTH, Attributes.MOVEMENT_SPEED,
                        Attributes.FLYING_SPEED, Attributes.ATTACK_DAMAGE)) {
                    recipient.getAttribute(attribute).removeModifier(BEAM);
                }
                recipient.setHealth(Math.min(recipient.getHealth(), recipient.getMaxHealth()));
                if (sprout.level() instanceof ServerLevel level) {
                    SiftCombatEffects.sproutBreak(level, sprout, recipient);
                }
            }
        }
        recipient = null;
        applied = false;
    }

    static void enrageNearby(ServerLevel level, SiftMob sprout) {
        for (SiftMob ally : level.getEntitiesOfClass(SiftMob.class, sprout.getBoundingBox().inflate(8),
                mob -> mob != sprout && mob.isAlive() && mob.species().isSifter())) {
            if (!ally.getAttribute(Attributes.MAX_HEALTH).hasModifier(ENRAGED)) {
                boost(ally, ENRAGED, true);
                ally.heal(3);
                SiftCombatEffects.enrage(level, ally);
            }
        }
    }

    private static void boost(SiftMob mob, ResourceLocation id, boolean permanent) {
        apply(mob, Attributes.MAX_HEALTH, id, 0.20, permanent);
        apply(mob, Attributes.ATTACK_DAMAGE, id, 0.25, permanent);
        apply(mob, Attributes.MOVEMENT_SPEED, id, 0.20, permanent);
        apply(mob, Attributes.FLYING_SPEED, id, 0.20, permanent);
    }

    private static void apply(SiftMob mob, Holder<Attribute> attribute, ResourceLocation id, double amount, boolean permanent) {
        var instance = mob.getAttribute(attribute);
        var modifier = new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        if (permanent) {
            instance.addPermanentModifier(modifier);
        } else {
            instance.addOrUpdateTransientModifier(modifier);
        }
    }
}
