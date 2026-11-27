package com.redondoguibi.fict;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class SiftMonarch extends SiftMob {
    private static final EntityDataAccessor<Boolean> ECHO =
            SynchedEntityData.defineId(SiftMonarch.class, EntityDataSerializers.BOOLEAN);
    private static final int DEATH_TICKS = 64;
    private static final int REINFORCEMENT_LIMIT = 4;
    private static final double SUPPORT_RADIUS = 0.9;
    private static final int[] SPAWN_HEIGHT_OFFSETS = {0, 1, -1, 2, -2, 3, -3};
    static final String BOSS_BAR_NAME_KEY = "gui.thefict.monarch_bossbar";
    private final ServerBossEvent bossBar =
            new ServerBossEvent(bossBarName(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
    private final List<UUID> reinforcements = new ArrayList<>();
    private final SiftMonarchGoal fight = new SiftMonarchGoal(this);
    private UUID original;
    private UUID summonedEcho;
    private int ticksWithoutOriginal;

    SiftMonarch(EntityType<? extends SiftMob> type, Level level) {
        super(type, level, SiftSpecies.MONARCH);
        setPersistenceRequired();
        xpReward = 45;
        if (!level.isClientSide) {
            goalSelector.addGoal(2, fight);
        }
    }

    private Component bossBarName() {
        return Component.translatableWithFallback(BOSS_BAR_NAME_KEY, "%s", getDisplayName());
    }

    static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, SiftSpecies.MONARCH.health)
                .add(Attributes.MOVEMENT_SPEED, 0.235).add(Attributes.FOLLOW_RANGE, 42)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9).add(Attributes.ARMOR, 10);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ECHO, false);
    }

    boolean isEcho() {
        return entityData.get(ECHO);
    }

    @Override
    public Component getTypeName() {
        return isEcho() ? Component.translatable("entity.thefict.monarch.echo") : super.getTypeName();
    }

    void entrance() {
        fight.entrance();
    }

    boolean hasSummonedEcho() {
        return summonedEcho != null;
    }

    /** The Echo keeps its own, smaller health pool (56 of the default 240), scaled with the config. */
    @Override
    double configuredMaxHealth() {
        double health = super.configuredMaxHealth();
        return isEcho() ? health * ECHO_HEALTH / SiftSpecies.MONARCH.health : health;
    }

    private static final double ECHO_HEALTH = 56;

    boolean summonEcho(ServerLevel level) {
        if (isEcho() || hasSummonedEcho()) {
            return false;
        }
        SiftMonarch echo = create(level);
        if (echo == null || !placeNearby(level, echo, blockPosition(), 4, 7)) {
            return false;
        }
        echo.original = getUUID();
        echo.entityData.set(ECHO, true);
        echo.getAttribute(Attributes.MAX_HEALTH).setBaseValue(echo.configuredMaxHealth());
        echo.setHealth(echo.getMaxHealth());
        echo.setTarget(getTarget());
        if (!level.addFreshEntity(echo)) {
            return false;
        }
        summonedEcho = echo.getUUID();
        echo.entrance();
        return true;
    }

    void summonReinforcements(ServerLevel level) {
        // Keep UUIDs for unloaded reinforcements, too. Reloading the fight or
        // moving across a chunk boundary must not create another full wave.
        if (isEcho()) {
            return;
        }
        for (int i = reinforcements.size(); i < REINFORCEMENT_LIMIT; i++) {
            var kind = (i & 1) == 0 ? SiftSpecies.STALKER : SiftSpecies.SCAVENGER;
            SiftMob ally = SiftEntities.type(kind).create(level);
            if (ally != null && placeNearby(level, ally, blockPosition(), 3, 7) && level.addFreshEntity(ally)) {
                ally.setTarget(getTarget());
                ally.getPersistentData().putUUID("MonarchSummoner", getUUID());
                reinforcements.add(ally.getUUID());
                level.sendParticles(ParticleTypes.SCULK_SOUL, ally.getX(), ally.getY(0.5), ally.getZ(),
                        11, 0.35, 0.65, 0.35, 0.04);
            }
        }
    }

    void forgetReinforcement(UUID id) {
        reinforcements.remove(id);
    }

    static SiftMonarch create(ServerLevel level) {
        return (SiftMonarch) SiftEntities.type(SiftSpecies.MONARCH).create(level);
    }

    static boolean placeNearby(ServerLevel level, SiftMob mob, BlockPos center, int min, int max) {
        int firstEdge = level.getRandom().nextInt(4);
        for (int radius = min; radius <= max; radius++) {
            for (int i = 0; i < radius * 8; i++) {
                int edge = (firstEdge + i / (radius * 2)) % 4;
                int length = i % (radius * 2) - radius;
                int dx = switch (edge) { case 0 -> radius; case 1 -> -length; case 2 -> -radius; default -> length; };
                int dz = switch (edge) { case 0 -> length; case 1 -> radius; case 2 -> -length; default -> -radius; };
                for (int dy : SPAWN_HEIGHT_OFFSETS) {
                    BlockPos feet = center.offset(dx, dy, dz);
                    if (!level.isInWorldBounds(feet) || !level.hasChunkAt(feet) || !supported(level, feet.below())) {
                        continue;
                    }
                    mob.moveTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5,
                            (float) (Math.toDegrees(Math.atan2(-dx, dz)) + 180), 0);
                    AABB box = mob.getBoundingBox();
                    if (level.getWorldBorder().isWithinBounds(box) && level.noCollision(mob, box)
                            && !level.containsAnyLiquid(box) && level.isUnobstructed(mob)
                            && (mob.getBbWidth() < 2 || supportedCorners(level, feet.getY() - 1, mob.position()))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean supportedCorners(ServerLevel level, int y, Vec3 center) {
        for (double x : new double[]{-SUPPORT_RADIUS, SUPPORT_RADIUS}) {
            for (double z : new double[]{-SUPPORT_RADIUS, SUPPORT_RADIUS}) {
                if (!supported(level, BlockPos.containing(center.x + x, y, center.z + z))) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean supported(ServerLevel level, BlockPos floor) {
        return level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP);
    }

    boolean clearStrike(ServerLevel level, LivingEntity target) {
        return level.clip(new ClipContext(position().add(0, 1.15, 0), target.getBoundingBox().getCenter(),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    /** Every Monarch blow hits twice as hard as the original numbers in SiftMonarchGoal. */
    static final float DAMAGE_SCALE = 2.0F;

    void strike(LivingEntity target, float damage) {
        float previous = target.getHealth();
        damage = scaledDamage(damage * DAMAGE_SCALE);
        if (target.hurt(damageSources().mobAttack(this), isEcho() ? damage * 0.55F : damage)) {
            if (!isEcho()) {
                heal(Math.max(0, previous - target.getHealth()) * 0.8F);
            }
            Vec3 offset = target.position().subtract(position());
            target.knockback(0.7, -offset.x, -offset.z);
        }
    }

    void cue(String cue, float volume) {
        playSound(SiftSounds.get("entity.monarch." + cue), volume, 1.0F);
    }

    @Override
    public SoundSource getSoundSource() {
        return SoundSource.HOSTILE;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        var move = SiftMonarchGoal.Move.fromKind(mcd2ActionKind());
        int elapsed = (int) level().getGameTime() - mcd2ActionStartTick();
        AABB bounds = getBoundingBox().inflate(3, 1, 3);
        return move == SiftMonarchGoal.Move.SPAWN && elapsed >= 0 && elapsed < 14
                ? bounds.expandTowards(0, 16, 0) : bounds;
    }

    @Override
    protected void playStepSound(BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {}

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (isEcho() && level() instanceof ServerLevel server) {
            Entity parent = original == null ? null : server.getEntity(original);
            if (parent instanceof SiftMonarch monarch && monarch.isAlive()) {
                ticksWithoutOriginal = 0;
                if (distanceToSqr(monarch) > 48 * 48) {
                    discard();
                }
            } else if (parent != null || ++ticksWithoutOriginal >= 200) {
                discard();
            }
        } else {
            bossBar.setName(bossBarName());
            bossBar.setProgress(getHealth() / getMaxHealth());
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (!isEcho() && isAlive()) {
            bossBar.setName(bossBarName());
            bossBar.setProgress(getHealth() / getMaxHealth());
            bossBar.addPlayer(player);
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossBar.removePlayer(player);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        bossBar.removeAllPlayers();
        if (summonedEcho != null && level() instanceof ServerLevel server
                && server.getEntity(summonedEcho) instanceof SiftMonarch echo) {
            echo.discard();
        }
    }

    @Override
    protected void tickDeath() {
        if (++deathTime >= DEATH_TICKS && !level().isClientSide() && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    protected boolean shouldDropLoot() {
        return !isEcho() && super.shouldDropLoot();
    }

    @Override
    public boolean shouldDropExperience() {
        return !isEcho() && super.shouldDropExperience();
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean canChangeDimensions(Level oldLevel, Level newLevel) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (original != null) {
            tag.putUUID("OriginalMonarch", original);
        }
        if (summonedEcho != null) {
            tag.putUUID("SummonedEcho", summonedEcho);
        }
        for (int i = 0; i < reinforcements.size(); i++) {
            tag.putUUID("Reinforcement" + i, reinforcements.get(i));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("OriginalMonarch")) {
            original = tag.getUUID("OriginalMonarch");
            entityData.set(ECHO, true);
        }
        if (tag.hasUUID("SummonedEcho")) {
            summonedEcho = tag.getUUID("SummonedEcho");
        }
        reinforcements.clear();
        for (int i = 0; i < REINFORCEMENT_LIMIT; i++) {
            if (tag.hasUUID("Reinforcement" + i)) {
                reinforcements.add(tag.getUUID("Reinforcement" + i));
            }
        }
    }
}
