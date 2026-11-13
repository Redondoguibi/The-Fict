package com.redondoguibi.fict;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class SiftSickleArc extends ThrowableProjectile {
    private static final double BURST_RADIUS = 1.75;
    private float damage = 3;
    private int ticksLeft = 36;

    SiftSickleArc(EntityType<? extends ThrowableProjectile> type, Level level) {
        super(type, level);
    }

    SiftSickleArc(ServerLevel level, Player owner, float damage) {
        super(SiftEntities.SICKLE_ARC.get(), owner, level);
        this.damage = damage;
        Vec3 aim = owner.getLookAngle();
        shoot(aim.x, aim.y, aim.z, 1.35F, 0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected double getDefaultGravity() {
        return 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if ((tickCount & 1) == 0) {
                Vec3 trail = position().subtract(getDeltaMovement().scale(0.4));
                level().addParticle(SiftParticles.SOUL_FRAGMENT.get(), trail.x, trail.y, trail.z, 0, 0.015, 0);
            }
        } else if (--ticksLeft <= 0) {
            discard();
        }
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return entity instanceof LivingEntity target && super.canHitEntity(entity) && isEnemy(target);
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        if (hit instanceof EntityHitResult contact && contact.getEntity() instanceof LivingEntity target) {
            burst(server, hit.getLocation(), target);
        }
        discard();
    }

    private boolean isEnemy(LivingEntity target) {
        Entity owner = getOwner();
        if (target == owner || !target.isAlive() || target.isSpectator()
                || owner != null && (owner.isAlliedTo(target) || target.isAlliedTo(owner))) {
            return false;
        }
        return !(target instanceof Player player) || !player.isCreative()
                && (!(owner instanceof Player caster) || caster.canHarmPlayer(player));
    }

    private void burst(ServerLevel level, Vec3 center, LivingEntity primary) {
        var source = damageSources().thrown(this, getOwner());
        float dealt = hurt(primary, source, damage);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                AABB.ofSize(center, BURST_RADIUS * 2, BURST_RADIUS * 2, BURST_RADIUS * 2),
                entity -> entity != primary && isEnemy(entity))) {
            Vec3 point = target.getBoundingBox().getCenter();
            double distance = center.distanceTo(point);
            if (distance < BURST_RADIUS && level.clip(new ClipContext(center, point,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS) {
                dealt += hurt(target, source, damage * (float)(1 - distance / BURST_RADIUS));
            }
        }
        if (dealt > 0 && getOwner() instanceof LivingEntity owner && owner.isAlive()) {
            owner.heal(dealt * 0.5F);
        }
        level.sendParticles(ParticleTypes.SMALL_GUST, center.x, center.y, center.z, 1, 0, 0, 0, 0);
        level.sendParticles(SiftParticles.SOUL_FRAGMENT.get(), center.x, center.y, center.z, 13, 0.23, 0.16, 0.23, 0.11);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 0.9F, 1.2F);
    }

    private static float hurt(LivingEntity target, DamageSource source, float amount) {
        float before = target.getHealth();
        return target.hurt(source, amount) ? Math.max(0, before - target.getHealth()) : 0;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Damage", damage);
        tag.putInt("TicksLeft", ticksLeft);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Damage")) {
            damage = tag.getFloat("Damage");
        }
        if (tag.contains("TicksLeft")) {
            ticksLeft = tag.getInt("TicksLeft");
        }
    }
}
