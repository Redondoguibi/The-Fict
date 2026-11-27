package com.redondoguibi.fict;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * The Sprout's lifelink beam. A wild Sprout blesses a nearby Sifter in combat (Pollinators
 * first). A tamed one beams its owner, near or far (TAME_RANGE), for as long as the fight
 * lasts and no enemy is within SiftSprout.GUARD_RADIUS of it; then it fights. The blessed creature takes
 * 30% less damage, deals 30% more, gains 20% health and speed and is healed while the beam
 * holds. Clients outline it in orange (SproutBlessing + the glow mixin).
 */
final class SiftSproutGoal extends Goal {
    static final ResourceLocation BEAM = SproutBlessing.BEAM;
    private static final ResourceLocation ENRAGED = TheFict.id("sprout_enraged");
    static final float DAMAGE_TAKEN = 0.70F;
    static final float DAMAGE_DEALT = 1.30F;
    /** How long after the owner last hit or was hit it still counts as fighting. */
    private static final int OWNER_COMBAT_TICKS = 100;
    /** How far a tamed Sprout still reaches its owner (it teleports to them beyond 16 blocks). */
    static final double TAME_RANGE = 20;
    private static final List<Holder<Attribute>> BEAM_ATTRIBUTES =
            List.of(Attributes.MAX_HEALTH, Attributes.MOVEMENT_SPEED, Attributes.FLYING_SPEED);
    private final SiftMob sprout;
    private LivingEntity recipient;
    private int elapsed;
    private int nextCast;
    private boolean applied;

    SiftSproutGoal(SiftMob sprout) {
        this.sprout = sprout;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener(SiftSproutGoal::onIncomingDamage);
    }

    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        float amount = event.getAmount();
        if (event.getSource().getEntity() instanceof LivingEntity attacker && SproutBlessing.isBlessed(attacker)) {
            amount *= DAMAGE_DEALT;
        }
        if (SproutBlessing.isBlessed(event.getEntity())) {
            amount *= DAMAGE_TAKEN;
        }
        event.setAmount(amount);
    }

    @Override
    public boolean canUse() {
        if (!(sprout.level() instanceof ServerLevel level) || sprout.tickCount < nextCast) {
            return false;
        }
        if (sprout instanceof SiftSprout tame && tame.isTame()) {
            LivingEntity owner = tame.getOwner();
            if (!canHealOwner(tame, owner) || SproutBlessing.isBlessed(owner)) {
                return false;    // another Sprout may already be beaming the owner
            }
            nextCast = sprout.tickCount + 10;
            recipient = owner;
            return true;
        }
        if (sprout.getTarget() == null) {
            return false;
        }
        nextCast = sprout.tickCount + 20;
        recipient = level.getEntitiesOfClass(SiftMob.class, sprout.getBoundingBox().inflate(8),
                mob -> mob != sprout && mob.isAlive() && mob.species().isSifter() && mob.getTarget() != null
                        && !SproutBlessing.isBlessed(mob) && sprout.getSensing().hasLineOfSight(mob)).stream()
                .min(Comparator.comparing((SiftMob mob) -> mob.species() != SiftSpecies.POLLINATOR)
                        .thenComparingDouble(sprout::distanceToSqr)).orElse(null);
        return recipient != null;
    }

    /** Fighting: the Sprout has a target, or its owner hit or was hit a moment ago. */
    static boolean inCombat(SiftMob sprout, LivingEntity owner) {
        return sprout.getTarget() != null && sprout.getTarget().isAlive() || owner != null
                && (owner.getLastHurtByMob() != null && owner.tickCount - owner.getLastHurtByMobTimestamp() < OWNER_COMBAT_TICKS
                || owner.getLastHurtMob() != null && owner.tickCount - owner.getLastHurtMobTimestamp() < OWNER_COMBAT_TICKS);
    }

    /** A tamed Sprout heals while its owner fights within reach and nothing hostile is close to it. */
    static boolean canHealOwner(SiftSprout sprout, LivingEntity owner) {
        return owner != null && owner.isAlive() && !owner.isSpectator() && owner.level() == sprout.level()
                && sprout.distanceToSqr(owner) <= TAME_RANGE * TAME_RANGE && !sprout.curling() && !sprout.growing()
                && inCombat(sprout, owner) && sprout.enemyWithin(SiftSprout.GUARD_RADIUS) == null;
    }

    @Override
    public boolean canContinueToUse() {
        if (sprout instanceof SiftSprout tame && tame.isTame()) {
            return recipient != null && canHealOwner(tame, recipient);    // no time limit while it is safe
        }
        return recipient != null && recipient.isAlive() && recipient.level() == sprout.level()
                && elapsed < SiftCombatTiming.supportDurationTicks() && sprout.distanceToSqr(recipient) <= 100
                && sprout.getSensing().hasLineOfSight(recipient);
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
        if (++elapsed == 16 && !SproutBlessing.isBlessed(recipient)) {
            bless(recipient);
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
            nextCast = sprout.tickCount + (sprout.isTame() ? 10 : 60);
            if (applied) {
                unbless(recipient);
                if (sprout.level() instanceof ServerLevel level) {
                    SiftCombatEffects.sproutBreak(level, sprout, recipient);
                }
            }
        }
        recipient = null;
        applied = false;
    }

    /** The beam's blessing; players have no flying speed, so missing attributes are skipped. */
    static void bless(LivingEntity target) {
        for (var attribute : BEAM_ATTRIBUTES) {
            apply(target, attribute, BEAM, 0.20, false);
        }
    }

    static void unbless(LivingEntity target) {
        for (var attribute : BEAM_ATTRIBUTES) {
            var instance = target.getAttribute(attribute);
            if (instance != null) {
                instance.removeModifier(BEAM);
            }
        }
        target.setHealth(Math.min(target.getHealth(), target.getMaxHealth()));
    }

    static void enrageNearby(ServerLevel level, SiftMob sprout) {
        for (SiftMob ally : level.getEntitiesOfClass(SiftMob.class, sprout.getBoundingBox().inflate(8),
                mob -> mob != sprout && mob.isAlive() && mob.species().isSifter())) {
            if (!ally.getAttribute(Attributes.MAX_HEALTH).hasModifier(ENRAGED)) {
                apply(ally, Attributes.MAX_HEALTH, ENRAGED, 0.20, true);
                apply(ally, Attributes.ATTACK_DAMAGE, ENRAGED, 0.25, true);
                apply(ally, Attributes.MOVEMENT_SPEED, ENRAGED, 0.20, true);
                apply(ally, Attributes.FLYING_SPEED, ENRAGED, 0.20, true);
                ally.heal(3);
                SiftCombatEffects.enrage(level, ally);
            }
        }
    }

    private static void apply(LivingEntity mob, Holder<Attribute> attribute, ResourceLocation id, double amount,
                              boolean permanent) {
        var instance = mob.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        var modifier = new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        if (permanent) {
            instance.addPermanentModifier(modifier);
        } else {
            instance.addOrUpdateTransientModifier(modifier);
        }
    }
}
