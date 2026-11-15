package com.redondoguibi.fict;

import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

class SiftMob extends PathfinderMob implements GeoEntity, RangedAttackMob {
    private static final EntityDataAccessor<Integer> MCD2_ACTION =
            SynchedEntityData.defineId(SiftMob.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MCD2_ACTION_KIND =
            SynchedEntityData.defineId(SiftMob.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MCD2_ACTION_TICK =
            SynchedEntityData.defineId(SiftMob.class, EntityDataSerializers.INT);
    private static final ResourceKey<DamageType> SINGER_SONG =
            ResourceKey.create(Registries.DAMAGE_TYPE, TheFict.id("singer_song"));
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private final SiftSpecies species;
    private BlockPos anchor;
    private int singCooldown;
    private SiftSproutGoal support;
    private UUID pendingRangedTarget;
    private int pendingRangedReleaseTick;
    private int lastMovementSoundTick = -120;

    SiftMob(EntityType<? extends PathfinderMob> type, Level level, SiftSpecies species) {
        super(type, level);
        this.species = species;
        refreshDimensions();
        if (species.flies()) {
            moveControl = new FlyingMoveControl(this, 16, true);
            navigation = new FlyingPathNavigation(this, level);
            setNoGravity(true);
        }
        if (!level.isClientSide()) {
            addGoals();
        }
    }

    SiftSpecies species() {
        return species;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MCD2_ACTION, 0);
        builder.define(MCD2_ACTION_KIND, 0);
        builder.define(MCD2_ACTION_TICK, -1);
    }

    int mcd2ActionSequence() {
        return entityData.get(MCD2_ACTION);
    }

    int mcd2ActionKind() {
        return entityData.get(MCD2_ACTION_KIND);
    }

    int mcd2ActionStartTick() {
        return entityData.get(MCD2_ACTION_TICK);
    }

    boolean hasPendingRangedShot() {
        return pendingRangedTarget != null;
    }

    private void addGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        switch (species.behavior) {
            case SINGER -> goalSelector.addGoal(2, new MoveTowardsRestrictionGoal(this, 1));
            case PANIC -> goalSelector.addGoal(2, new PanicGoal(this, 1.55));
            case RANGED -> goalSelector.addGoal(2, new SiftRangedGoal(this));
            case MELEE -> goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true));
            case FUSE -> goalSelector.addGoal(2, new SiftAnimatedMeleeGoal(this));
            case CHARGE -> goalSelector.addGoal(2, new SiftLungeGoal(this));
            case SUPPORT -> {
                support = new SiftSproutGoal(this);
                goalSelector.addGoal(1, support);
                goalSelector.addGoal(2, new SiftAnimatedMeleeGoal(this));
            }
            default -> {}
        }
        setPathfindingMalus(PathType.DANGER_OTHER, 12);
        if (species.hostile()) {
            targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
        }
        if (species == SiftSpecies.MONARCH) {
            return;
        }
        if (species.flies()) {
            goalSelector.addGoal(5, new WaterAvoidingRandomFlyingGoal(this, 1));
        } else {
            goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.85) {
                @Override
                protected Vec3 getPosition() {
                    Vec3 target = super.getPosition();
                    return target != null && isWithinRestriction(BlockPos.containing(target)) ? target : null;
                }
            });
        }
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    void bindToPortal(BlockPos pos) {
        anchor = pos.immutable();
        restrictTo(anchor, 10);
        setPersistenceRequired();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        if (singCooldown > 0) {
            singCooldown--;
        }
        releaseScheduledProjectile(server);
        if (anchor != null && !isWithinRestriction()) {
            getNavigation().moveTo(anchor.getX() + 0.5, anchor.getY(), anchor.getZ() + 0.5, 1.1);
        }
        if (species.isBlub() && onGround() && getNavigation().isInProgress() && tickCount % 9 == 0) {
            jumpFromGround();
            playSound(SiftSounds.get("entity.blub.jump"), 0.6F, 1.0F);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && support != null) {
            support.stop();
        }
        if (hurt && isAlive() && species == SiftSpecies.SINGER && level() instanceof ServerLevel server
                && source.getEntity() instanceof LivingEntity attacker && attacker != this && singCooldown == 0) {
            singCooldown = 20;
            triggerAction();
            playSound(SiftSounds.get("entity.singer.sing"), 1.4F, 1);
            SiftCombatEffects.singer(server, this, attacker);
            attacker.hurt(server.damageSources().source(SINGER_SONG, this), 2);
            attacker.knockback(1.1, getX() - attacker.getX(), getZ() - attacker.getZ());
        }
        return hurt;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        triggerAction();
        return completeMeleeHit(target);
    }

    boolean completeMeleeHit(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (level() instanceof ServerLevel server) {
            SiftCombatEffects.melee(server, this, target, hit);
        }
        return hit;
    }

    void landLunge(LivingEntity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) {
            target.knockback(0.8, getX() - target.getX(), getZ() - target.getZ());
        }
        if (level() instanceof ServerLevel server) {
            SiftCombatEffects.melee(server, this, target, hit);
        }
    }

    @Override
    public void performRangedAttack(LivingEntity target, float distanceFactor) {
        if (!(level() instanceof ServerLevel) || pendingRangedTarget != null || !target.isAlive()) {
            return;
        }
        // Begin the visible casting/throwing animation first. Spawn the projectile
        // on its release frame rather than at frame zero of the animation.
        triggerAction();
        if (species == SiftSpecies.SCAVENGER) {
            playSound(SiftSounds.get("entity.scavenger.projectile_windup"), 0.75F, 1.0F);
        } else if (species == SiftSpecies.SENTINEL) {
            playSound(SiftSounds.get("entity.sentinel.projectile_windup"), 0.75F, 1.0F);
        } else if (species == SiftSpecies.POLLINATOR || species == SiftSpecies.HURLER
                || species == SiftSpecies.ROAMROOT) {
            playSound(SiftSounds.get("entity." + species.id + ".projectile_windup"), 0.75F, 1.0F);
        }
        pendingRangedTarget = target.getUUID();
        pendingRangedReleaseTick = tickCount + SiftCombatTiming.projectileReleaseTicks(species);
    }

    private void releaseScheduledProjectile(ServerLevel server) {
        if (pendingRangedTarget == null || tickCount < pendingRangedReleaseTick) {
            return;
        }
        UUID targetId = pendingRangedTarget;
        pendingRangedTarget = null;
        if (!(server.getEntity(targetId) instanceof LivingEntity target) || !target.isAlive()
                || distanceToSqr(target) > 48 * 48) {
            return;
        }
        SiftSpit spit = new SiftSpit(server, this);
        spit.shot().launch(spit, target);
        server.addFreshEntity(spit);
        // Trigger the original launch cue on the projectile's actual release frame.
        if (species == SiftSpecies.SCAVENGER) {
            playSound(SiftSounds.get("entity.scavenger.projectile_launch"), 0.9F, 1.0F);
        } else if (species == SiftSpecies.SENTINEL) {
            playSound(SiftSounds.get("entity.sentinel.projectile_launch"), 0.9F, 1.0F);
        } else if (species == SiftSpecies.POLLINATOR || species == SiftSpecies.HURLER
                || species == SiftSpecies.ROAMROOT) {
            playSound(SiftSounds.get("entity." + species.id + ".projectile_launch"), 0.9F, 1.0F);
        }
    }

    @Override
    public void die(DamageSource source) {
        boolean exploding = !dead;
        super.die(source);
        if (exploding && level() instanceof ServerLevel server) {
            if (species == SiftSpecies.FUSEFLY) {
                SiftCombatEffects.fuseflyBurst(server, this);
                server.explode(this, Explosion.getDefaultDamageSource(server, this), null, getX(), getY(), getZ(), 1.6F,
                        false, Level.ExplosionInteraction.NONE, SiftParticles.FUSE_SOOT.get(), SiftParticles.FUSE_SOOT.get(),
                        net.minecraft.core.Holder.direct(SiftSounds.get("entity.fusefly.explode")));
            } else if (support != null) {
                support.stop();
                SiftSproutGoal.enrageNearby(server, this);
            }
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (support != null) {
            support.stop();
        }
        super.remove(reason);
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return species.hostile();
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return species.hostile();
    }

    @Override
    public boolean canChangeDimensions(Level oldLevel, Level newLevel) {
        return species != SiftSpecies.SINGER;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (species == SiftSpecies.ECHO_GOLEM) {
            return EchoStatueBlock.extractSoul(this, player);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (anchor != null) {
            tag.putLong("SiftPortalAnchor", anchor.asLong());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        refreshDimensions();
        if (tag.contains("SiftPortalAnchor")) {
            bindToPortal(BlockPos.of(tag.getLong("SiftPortalAnchor")));
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return sound("ambient");
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return sound("hurt");
    }

    @Override
    protected SoundEvent getDeathSound() {
        return sound("death");
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        // Some original Dungeons movement events are full motion sequences,
        // not short single steps. Do not overlap them on every footfall.
        int interval = switch (species) {
            case SCAVENGER -> 55;
            case PRICKLE -> 20;
            case SPROUT -> 35;
            case HURLER -> 9;
            default -> 0;
        };
        if (tickCount - lastMovementSoundTick < interval) {
            return;
        }
        lastMovementSoundTick = tickCount;
        SoundEvent cue = sound("step");
        if (cue != null) {
            playSound(cue, 0.25F, 1);
        }
    }

    private SoundEvent sound(String name) {
        String family = switch (species) {
            case BLUB_MEADOWS -> "ambient".equals(name) ? "blub_meadows" : "blub";
            case BLUB_CARAPACE -> "ambient".equals(name) ? "blub_carapace" : "blub";
            default -> species.id;
        };
        String event = "entity." + family + "." + name;
        // The game has no authored cue for these passive/unused events.
        return SiftAudioAvailability.isSilent(event) ? null : SiftSounds.get(event);
    }

    void triggerAction() {
        triggerActionKind(0);
    }

    void triggerSupportAction() {
        triggerActionKind(1);
    }

    void endSupportAction() {
        if (!level().isClientSide() && entityData.get(MCD2_ACTION_KIND) == 1) {
            entityData.set(MCD2_ACTION_KIND, 2);
            entityData.set(MCD2_ACTION_TICK, (int) level().getGameTime());
            entityData.set(MCD2_ACTION, entityData.get(MCD2_ACTION) + 1);
        }
    }

    void triggerActionKind(int kind) {
        if (!level().isClientSide()) {
            // Update kind and start time BEFORE the sequence used to detect a new
            // event client-side. This also lets late observers catch the right frame.
            entityData.set(MCD2_ACTION_KIND, kind);
            entityData.set(MCD2_ACTION_TICK, (int) level().getGameTime());
            entityData.set(MCD2_ACTION, entityData.get(MCD2_ACTION) + 1);
        }
        if (species.action != null && !species.hasOriginalMesh()) {
            triggerAnim("movement", "action");
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        RawAnimation idle = RawAnimation.begin().thenLoop(species.idle);
        RawAnimation walk = RawAnimation.begin().thenLoop(species.walk);
        RawAnimation swim = RawAnimation.begin().thenLoop("flapping");
        boolean bloombud = species == SiftSpecies.BLOOMBUD;
        RawAnimation death = bloombud ? RawAnimation.begin().thenPlayAndHold("death") : null;
        var movement = new AnimationController<>(this, "movement", bloombud ? 0 : 4, state -> {
            if (bloombud && isDeadOrDying()) {
                // Returning STOP here clears the active attack, then GeckoLib runs this handler again.
                return state.getController().getTriggeredAnimation() != null ? PlayState.STOP : state.setAndContinue(death);
            }
            if (bloombud && state.getController().isPlayingTriggeredAnimation()) {
                return PlayState.CONTINUE;
            }
            return state.setAndContinue(species.isBlub() && isInFluidType(SiftFluids.ICHOR_TYPE.get())
                    ? swim : state.isMoving() ? walk : idle);
        });
        if (bloombud) {
            movement.receiveTriggeredAnimations();
        }
        if (species.action != null) {
            movement.triggerableAnim("action", RawAnimation.begin().thenPlay(species.action));
        }
        if (species == SiftSpecies.SINGER) {
            movement.triggerableAnim("appear", RawAnimation.begin().thenPlay("appear"));
        }
        if (species == SiftSpecies.NESTER || species == SiftSpecies.STALKER) {
            movement.triggerableAnim("windup", RawAnimation.begin().thenPlay(species == SiftSpecies.NESTER ? "warning" : "attack"));
        }
        controllers.add(movement);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }
}
