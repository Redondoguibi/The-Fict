package com.redondoguibi.fict;

import java.util.UUID;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

final class SiftMonarchShard extends ThrowableProjectile {
    private static final EntityDataAccessor<Boolean> FIRED =
            SynchedEntityData.defineId(SiftMonarchShard.class, EntityDataSerializers.BOOLEAN);
    /** Fired by a Sentinel: blue, weaker, slower to turn, shorter-lived. */
    private static final EntityDataAccessor<Boolean> SENTINEL =
            SynchedEntityData.defineId(SiftMonarchShard.class, EntityDataSerializers.BOOLEAN);
    private static final DustParticleOptions SENTINEL_DUST =
            new DustParticleOptions(new Vector3f(0.19F, 0.45F, 0.67F), 0.9F);
    private static final float MONARCH_DAMAGE = 5 * SiftMonarch.DAMAGE_SCALE;
    private static final float SENTINEL_DAMAGE = 2;
    /** Just long enough to cross the Sentinel's 15-block range (0.42 blocks per tick). */
    static final int SENTINEL_FLIGHT = 36;
    private UUID targetId;
    private int delay = 100;
    private int flight = 100;

    SiftMonarchShard(EntityType<? extends SiftMonarchShard> type, Level level) {
        super(type, level);
    }

    SiftMonarchShard(ServerLevel level, SiftMob owner, LivingEntity target, Vec3 position, int delay) {
        this(SiftEntities.MONARCH_SHARD.get(), level);
        setOwner(owner);
        setPos(position);
        targetId = target.getUUID();
        this.delay = delay;
        if (owner.species() == SiftSpecies.SENTINEL) {
            entityData.set(SENTINEL, true);
            flight = SENTINEL_FLIGHT;
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(FIRED, false).define(SENTINEL, false);
    }

    boolean sentinel() {
        return entityData.get(SENTINEL);
    }

    boolean fired() {
        return entityData.get(FIRED);
    }

    @Override
    protected double getDefaultGravity() {
        return 0;
    }

    @Override
    public void tick() {
        if (level() instanceof ServerLevel server && !updateFlight(server)) {
            return;
        }
        if (fired()) {
            super.tick();
        } else {
            baseTick();
        }
        if (level().isClientSide && tickCount % (fired() ? 2 : 6) == 0) {
            Vec3 trail = position().subtract(getDeltaMovement().scale(0.65));
            if (sentinel()) {
                level().addParticle(SENTINEL_DUST, trail.x, trail.y + 0.18, trail.z, 0, 0.02, 0);
            } else {
                level().addParticle(SiftParticles.SOUL_FRAGMENT.get(), trail.x, trail.y + 0.18, trail.z, 0, 0.03, 0);
            }
        }
    }

    private boolean updateFlight(ServerLevel level) {
        if (!(getOwner() instanceof SiftMob owner) || !owner.isAlive()) {
            discard();
            return false;
        }
        if (!fired() && --delay > 0) {
            if (tickCount == 1 && getId() % 3 == 0 && !sentinel()) {
                cue(level, "entity.monarch.shard_form", 0.65F);
            }
            return true;
        }
        Entity target = targetId == null ? null : level.getEntity(targetId);
        if (!(target instanceof LivingEntity living) || !owner.canStrike(living) || distanceToSqr(living) > 36 * 36) {
            discard();
            return false;
        }
        Vec3 aim = living.getBoundingBox().getCenter().subtract(position()).normalize().scale(sentinel() ? 0.42 : 0.48);
        if (!fired()) {
            entityData.set(FIRED, true);
            setDeltaMovement(aim);
            cue(level, sentinel() ? "entity.sentinel.projectile_launch" : "entity.monarch.shard_seek",
                    sentinel() ? 0.45F : 0.75F);
        } else {
            setDeltaMovement(getDeltaMovement().lerp(aim, sentinel() ? 0.05 : 0.093));
        }
        if (--flight == 0) {
            if (sentinel()) {   // a missed Sentinel shard crumbles into blue dust
                level.sendParticles(SENTINEL_DUST, getX(), getY() + 0.18, getZ(), 6, 0.12, 0.12, 0.12, 0.03);
            }
            discard();
            return false;
        }
        return true;
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return super.canHitEntity(entity) && entity instanceof LivingEntity target
                && getOwner() instanceof SiftMob owner && owner.canStrike(target);
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level() instanceof ServerLevel server) {
            if (hit instanceof EntityHitResult contact && contact.getEntity() instanceof LivingEntity target) {
                float damage = sentinel() ? SENTINEL_DAMAGE : MONARCH_DAMAGE;
                target.hurt(damageSources().thrown(this, getOwner()),
                        getOwner() instanceof SiftMob owner ? owner.scaledDamage(damage) : damage);
            }
            Vec3 point = hit.getLocation();
            if (sentinel()) {
                server.sendParticles(SENTINEL_DUST, point.x, point.y, point.z, 9, 0.15, 0.14, 0.15, 0.05);
                cue(server, "entity.sentinel.projectile_impact", 0.7F);
            } else {
                server.sendParticles(SiftParticles.SOUL_FRAGMENT.get(), point.x, point.y, point.z, 9, 0.15, 0.14, 0.15, 0.09);
                cue(server, "entity.monarch.shard_crack", 0.85F);
            }
            discard();
        }
    }

    private void cue(ServerLevel level, String cue, float volume) {
        level.playSound(null, getX(), getY(), getZ(), SiftSounds.get(cue),
                SoundSource.HOSTILE, volume, 1);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (targetId != null) {
            tag.putUUID("Target", targetId);
        }
        tag.putInt("Delay", delay);
        tag.putInt("Flight", flight);
        tag.putBoolean("Fired", fired());
        tag.putBoolean("Sentinel", sentinel());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        targetId = tag.hasUUID("Target") ? tag.getUUID("Target") : null;
        delay = Math.max(0, tag.getInt("Delay"));
        flight = Math.max(1, tag.getInt("Flight"));
        entityData.set(FIRED, tag.getBoolean("Fired"));
        entityData.set(SENTINEL, tag.getBoolean("Sentinel"));
    }
}
