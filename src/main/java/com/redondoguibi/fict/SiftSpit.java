package com.redondoguibi.fict;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

final class SiftSpit extends ThrowableProjectile implements GeoEntity {
    private static final EntityDataAccessor<Integer> SHOT = SynchedEntityData.defineId(SiftSpit.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> LANDED = SynchedEntityData.defineId(SiftSpit.class, EntityDataSerializers.BOOLEAN);
    private static final int LOB_FUSE = 60;
    private static final double BLAST_RADIUS = 2.6;
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private int fuse = LOB_FUSE;
    private int straightShotLife = 100;
    private boolean resolveLegacyShot;

    SiftSpit(EntityType<? extends ThrowableProjectile> type, Level level) {
        super(type, level);
    }

    SiftSpit(Level level, LivingEntity owner) {
        super(SiftEntities.SPIT.get(), owner, level);
        entityData.set(SHOT, SiftShot.fromOwner(owner).id);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SHOT, SiftShot.SENTINEL_ROTOR.id).define(LANDED, false);
    }

    SiftShot shot() {
        return SiftShot.byId(entityData.get(SHOT));
    }

    boolean landed() {
        return entityData.get(LANDED);
    }

    @Override
    protected double getDefaultGravity() {
        return shot().gravity;
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return super.canHitEntity(entity) && !friendly(entity);
    }

    private boolean friendly(Entity entity) {
        Entity owner = getOwner();
        return entity == owner || entity instanceof SiftMob target
                && (shot() == SiftShot.ICHOR_POD && target.species().isSifter()
                || owner instanceof SiftMob shooter && (target.species() == shooter.species()
                || target.species().isSifter() && shooter.species().isSifter()));
    }

    /** Base damage scaled by the shooter's config damage multiplier. */
    private float damage(float base) {
        return getOwner() instanceof SiftMob shooter ? shooter.scaledDamage(base) : base;
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (!level().isClientSide() && shot() != SiftShot.ICHOR_POD) {
            hit.getEntity().hurt(damageSources().thrown(this, getOwner()), damage(3));
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level() instanceof ServerLevel server) {
            SiftCombatEffects.projectileImpact(server, this, hit);
            if (shot() == SiftShot.ICHOR_POD) {
                Vec3 impact = hit.getLocation().subtract(getDeltaMovement().normalize().scale(0.08));
                setPos(impact);
                setDeltaMovement(Vec3.ZERO);
                setNoGravity(true);
                entityData.set(LANDED, true);
                return;
            }
            discard();
        }
    }

    @Override
    public void tick() {
        if (resolveLegacyShot && !level().isClientSide() && getOwner() != null) {
            entityData.set(SHOT, SiftShot.fromOwner(getOwner()).id);
            resolveLegacyShot = false;
        }
        if (landed()) {
            baseTick();
        } else {
            super.tick();
        }
        if (!(level() instanceof ServerLevel level) || isRemoved()) {
            return;
        }
        if (shot() == SiftShot.ICHOR_POD) {
            if (--fuse <= 0) {
                burst(level);
            }
        } else if (--straightShotLife <= 0) {
            discard();
        }
    }

    private void burst(ServerLevel level) {
        SiftCombatEffects.globBurst(level, this, BLAST_RADIUS);
        level.playSound(null, blockPosition(),
                SiftSounds.get("entity.pollinator.projectile_burst"), SoundSource.HOSTILE, 1, 1);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(BLAST_RADIUS),
                entity -> entity.isAlive() && !friendly(entity) && distanceToSqr(entity) <= BLAST_RADIUS * BLAST_RADIUS)) {
            var contact = level.clip(new ClipContext(position(), victim.getEyePosition(),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (contact.getType() == HitResult.Type.MISS && victim.hurt(damageSources().thrown(this, getOwner()), damage(4))) {
                victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45));
            }
        }
        discard();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (!resolveLegacyShot) {
            tag.putInt("SiftShot", shot().id);
        }
        tag.putBoolean("Landed", landed());
        tag.putInt("Fuse", fuse);
        tag.putInt("StraightShotLife", straightShotLife);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        boolean oldPod = tag.getBoolean("Lobbed") || tag.getBoolean("Landed");
        resolveLegacyShot = !tag.contains("SiftShot") && !oldPod;
        entityData.set(SHOT, tag.contains("SiftShot") ? SiftShot.byId(tag.getInt("SiftShot")).id
                : oldPod ? SiftShot.ICHOR_POD.id : SiftShot.SENTINEL_ROTOR.id);
        entityData.set(LANDED, tag.getBoolean("Landed"));
        if (tag.contains("Fuse")) {
            fuse = tag.getInt("Fuse");
        }
        if (tag.contains("StraightShotLife")) {
            straightShotLife = tag.getInt("StraightShotLife");
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        RawAnimation flight = RawAnimation.begin().thenLoop("flight");
        RawAnimation rest = RawAnimation.begin().thenLoop("rest");
        controllers.add(new AnimationController<>(this, "projectile", 0,
                state -> state.setAndContinue(landed() ? rest : flight)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }
}
