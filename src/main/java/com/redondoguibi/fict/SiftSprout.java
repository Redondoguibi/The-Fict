package com.redondoguibi.fict;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.Optional;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The Sprout. Wild, it blesses Sifters in combat. Fed a Sift Yellow Flower (1 in 3), it is
 * tamed: it follows its owner and, in a fight, heals and blesses the owner (near or far)
 * while no enemy is within GUARD_RADIUS of it; an enemy that close is attacked instead.
 * Players cannot hurt a tamed Sprout. It sits on a right click and, on sneak + right click,
 * curls its tentacles up into an item. While a jukebox plays nearby, its owner can enchant it
 * with an enchanted book (#thefict:sprout_enchantable), with no incompatibilities.
 */
final class SiftSprout extends SiftMob {
    static final int CURL_TICKS = 12;
    private static final EntityDataAccessor<Optional<UUID>> OWNER =
            SynchedEntityData.defineId(SiftSprout.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> SITTING =
            SynchedEntityData.defineId(SiftSprout.class, EntityDataSerializers.BOOLEAN);
    /** Game tick the tentacles started curling up (-1: not curling). */
    private static final EntityDataAccessor<Integer> CURL_START =
            SynchedEntityData.defineId(SiftSprout.class, EntityDataSerializers.INT);
    /** Game tick the Sprout was set down and started unfurling (-1: not growing). */
    private static final EntityDataAccessor<Integer> GROW_START =
            SynchedEntityData.defineId(SiftSprout.class, EntityDataSerializers.INT);
    private Player curlingFor;

    SiftSprout(EntityType<? extends SiftMob> type, Level level) {
        super(type, level, SiftSpecies.SPROUT);
        if (!level.isClientSide()) {
            goalSelector.addGoal(2, new SitGoal());
            goalSelector.addGoal(4, new FollowOwnerGoal());
            targetSelector.addGoal(1, new DefendOwnerGoal(true));
            targetSelector.addGoal(2, new DefendOwnerGoal(false));
            targetSelector.addGoal(3, new HurtByTargetGoal(this) {
                @Override
                public boolean canUse() {
                    return isTame() && !isSitting() && super.canUse();
                }
            });
        }
    }

    static Item tameFlower() {
        return BuiltInRegistries.ITEM.get(TheFict.id("sift_yellow_flower"));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OWNER, Optional.empty()).define(SITTING, false).define(CURL_START, -1).define(GROW_START, -1);
    }

    // ----------------------------------------------------------------- ownership
    @Override
    boolean isTame() {
        return entityData.get(OWNER).isPresent();
    }

    Optional<UUID> ownerId() {
        return entityData.get(OWNER);
    }

    LivingEntity getOwner() {
        return ownerId().map(level()::getPlayerByUUID).orElse(null);
    }

    boolean isOwnedBy(LivingEntity entity) {
        return entity != null && ownerId().map(entity.getUUID()::equals).orElse(false);
    }

    void tame(Player player) {
        entityData.set(OWNER, Optional.of(player.getUUID()));
        setPersistenceRequired();
        unbindFromPortal();
        setTarget(null);
        getNavigation().stop();
        setSitting(false);
    }

    boolean isSitting() {
        return entityData.get(SITTING);
    }

    void setSitting(boolean sitting) {
        entityData.set(SITTING, sitting);
    }

    @Override
    public boolean isAlliedTo(Entity other) {
        if (isTame() && other instanceof LivingEntity living && (isOwnedBy(living)
                || other instanceof SiftSprout sprout && sprout.isTame() && sprout.ownerId().equals(ownerId()))) {
            return true;
        }
        return super.isAlliedTo(other);
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !(isTame() && isAlliedTo(target)) && super.canAttack(target);
    }

    /** No player (owner or not) can hurt a tamed Sprout; /kill and the void still can. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || isTame() && source.getEntity() instanceof Player
                && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    // ----------------------------------------------------------------- guarding
    /** An enemy this close makes a tamed Sprout fight; farther away it heals its owner instead. */
    static final double GUARD_RADIUS = 4;

    /** The nearest enemy within the radius: its target, anything after it, its owner or its owner's
     *  Sprouts, and, while the owner fights, any monster. */
    LivingEntity enemyWithin(double radius) {
        LivingEntity owner = getOwner();
        boolean fighting = SiftSproutGoal.inCombat(this, owner);
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius),
                        other -> other != this && other.isAlive() && distanceToSqr(other) <= radius * radius
                                && !isAlliedTo(other) && canAttack(other) && isEnemy(other, owner, fighting))
                .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    private boolean isEnemy(LivingEntity other, LivingEntity owner, boolean fighting) {
        if (other == getTarget()) {
            return true;
        }
        if (other instanceof Mob mob && mob.getTarget() != null) {
            LivingEntity victim = mob.getTarget();
            if (victim == this || victim == owner || victim instanceof SiftSprout sprout && sprout.isTame()
                    && sprout.ownerId().equals(ownerId())) {
                return true;
            }
        }
        return fighting && other instanceof Enemy && !(other instanceof Player);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!isTame() || isSitting() || curling() || growing() || tickCount % 5 != 0) {
            return;
        }
        LivingEntity enemy = enemyWithin(GUARD_RADIUS);
        LivingEntity current = getTarget();
        if (enemy != null && enemy != current && (current == null || !current.isAlive()
                || distanceToSqr(current) > GUARD_RADIUS * GUARD_RADIUS)) {
            setTarget(enemy);    // the closest threat first
        }
    }

    // ----------------------------------------------------------------- interaction
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (curling() || growing()) {
            return InteractionResult.PASS;
        }
        ItemStack stack = player.getItemInHand(hand);
        boolean client = level().isClientSide();
        if (!isTame()) {
            if (!stack.is(tameFlower())) {
                return super.mobInteract(player, hand);
            }
            if (!client) {
                stack.consume(1, player);
                if (random.nextInt(3) == 0) {
                    tame(player);
                    level().broadcastEntityEvent(this, (byte) 7);
                } else {
                    level().broadcastEntityEvent(this, (byte) 6);
                }
            }
            return InteractionResult.sidedSuccess(client);
        }
        if (!isOwnedBy(player)) {
            return super.mobInteract(player, hand);
        }
        if (player.isSecondaryUseActive()) {
            if (!client) {
                startCurling(player);
            }
            return InteractionResult.sidedSuccess(client);
        }
        if (stack.is(Items.ENCHANTED_BOOK)) {
            return client ? InteractionResult.SUCCESS : enchantFrom(player, hand, stack);
        }
        if (stack.is(tameFlower()) && getHealth() < getMaxHealth()) {
            if (!client) {
                stack.consume(1, player);
                heal(4);
                level().broadcastEntityEvent(this, (byte) 7);
            }
            return InteractionResult.sidedSuccess(client);
        }
        if (!client) {
            setSitting(!isSitting());
            setTarget(null);
            getNavigation().stop();
        }
        return InteractionResult.sidedSuccess(client);
    }

    // ----------------------------------------------------------------- enchanting
    /** Enchantments a Sprout takes from a book; data packs may change the list. */
    static final TagKey<Enchantment> SPROUT_ENCHANTABLE =
            TagKey.create(Registries.ENCHANTMENT, TheFict.id("sprout_enchantable"));
    /** How close a playing jukebox must be for the Sprout to take an enchantment. */
    static final int MUSIC_RANGE = 16;
    /** Raw experience points per successful use of an enchanted book. */
    static final int ENCHANT_XP_COST = 5;

    /*
     * The enchantments live on a book in the BODY slot, as on wolf armour: protections and thorns
     * then work through the normal armour path, and the same book is the Sprout's "weapon" for
     * sharpness, smite, bane, impaling, breach, knockback and fire aspect. It is never dropped
     * and travels inside the curled-up item with the rest of the Sprout's data.
     */
    ItemEnchantments sproutEnchantments() {
        return getItemBySlot(EquipmentSlot.BODY).getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
    }

    boolean hasEnchantmentGlint() {
        return !sproutEnchantments().isEmpty();
    }

    void setSproutEnchantments(ItemEnchantments enchantments) {
        ItemStack charm = ItemStack.EMPTY;
        if (!enchantments.isEmpty()) {
            charm = new ItemStack(Items.BOOK);
            charm.set(DataComponents.ENCHANTMENTS, enchantments);
        }
        setItemSlot(EquipmentSlot.BODY, charm);
        setDropChance(EquipmentSlot.BODY, 0);
    }

    @Override
    public ItemStack getWeaponItem() {
        ItemStack charm = getItemBySlot(EquipmentSlot.BODY);
        return charm.isEmpty() ? super.getWeaponItem() : charm;
    }

    /** A jukebox within MUSIC_RANGE is playing a song. */
    static boolean musicNearby(Level level, BlockPos center) {
        return nearbyMusic(level, center) > 0;
    }

    /** 0 = silence; 1 = music; 2 = disc 5 (free enchanting). */
    private static int nearbyMusic(Level level, BlockPos center) {
        int result = 0;
        int r = MUSIC_RANGE;
        for (int cx = (center.getX() - r) >> 4; cx <= (center.getX() + r) >> 4; cx++) {
            for (int cz = (center.getZ() - r) >> 4; cz <= (center.getZ() + r) >> 4; cz++) {
                if (!level.hasChunk(cx, cz)) {
                    continue;
                }
                for (BlockEntity entity : level.getChunk(cx, cz).getBlockEntities().values()) {
                    if (entity instanceof JukeboxBlockEntity jukebox && jukebox.getSongPlayer().isPlaying()
                            && jukebox.getBlockPos().distSqr(center) <= r * r) {
                        if (jukebox.getTheItem().is(Items.MUSIC_DISC_5)) {
                            return 2;
                        }
                        result = 1;
                    }
                }
            }
        }
        return result;
    }

    /** Copies eligible enchantments without modifying the book. Costs raw XP unless disc 5 plays. */
    InteractionResult enchantFrom(Player player, InteractionHand hand, ItemStack book) {
        int music = nearbyMusic(level(), blockPosition());
        if (music == 0) {
            player.displayClientMessage(Component.translatable("entity.thefict.sprout.needs_music"), true);
            return InteractionResult.FAIL;
        }
        ItemEnchantments stored = book.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
        ItemEnchantments.Mutable onSprout = new ItemEnchantments.Mutable(sproutEnchantments());
        Component gained = null;
        for (var entry : stored.entrySet()) {
            Holder<Enchantment> enchantment = entry.getKey();
            int level = entry.getIntValue();
            int had = onSprout.getLevel(enchantment);
            int now = had == level ? Math.min(enchantment.value().getMaxLevel(), level + 1) : Math.max(had, level);
            if (!enchantment.is(SPROUT_ENCHANTABLE) || now <= had) {
                continue;
            }
            onSprout.set(enchantment, now);
            Component name = Enchantment.getFullname(enchantment, now);
            gained = gained == null ? name : Component.empty().append(gained).append(", ").append(name);
        }
        if (gained == null) {
            player.displayClientMessage(Component.translatable("entity.thefict.sprout.cannot_enchant"), true);
            return InteractionResult.FAIL;
        }
        int cost = music == 2 || player.isCreative() ? 0 : ENCHANT_XP_COST;
        // At least one full level contains seven points, so only level zero needs a bar check.
        if (cost > 0 && player.experienceLevel == 0
                && Math.round(player.experienceProgress * player.getXpNeededForNextLevel()) < cost) {
            player.displayClientMessage(Component.translatable("entity.thefict.sprout.needs_xp", cost), true);
            return InteractionResult.FAIL;
        }
        if (cost > 0) {
            player.giveExperiencePoints(-cost);
        }
        setSproutEnchantments(onSprout.toImmutable());
        player.displayClientMessage(Component.translatable("entity.thefict.sprout.enchanted", gained), true);
        playSound(SoundEvents.ENCHANTMENT_TABLE_USE, 1, 1.2F);
        level().playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1, 1.4F);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.ENCHANT, getX(), getY() + getBbHeight() * 0.6, getZ(),
                    40, getBbWidth() * 0.5, getBbHeight() * 0.4, getBbWidth() * 0.5, 0.6);
            server.sendParticles(ParticleTypes.NOTE, getX(), getY() + getBbHeight() + 0.3, getZ(), 3, 0.4, 0.2, 0.4, 1);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 6 || id == 7) {
            ParticleOptions particle = id == 7 ? ParticleTypes.HEART : ParticleTypes.SMOKE;
            for (int i = 0; i < 7; i++) {
                level().addParticle(particle, getRandomX(1), getRandomY() + 0.5, getRandomZ(1),
                        random.nextGaussian() * 0.02, random.nextGaussian() * 0.02, random.nextGaussian() * 0.02);
            }
        } else {
            super.handleEntityEvent(id);
        }
    }

    // ----------------------------------------------------------------- curling into an item
    boolean curling() {
        return entityData.get(CURL_START) >= 0;
    }

    boolean growing() {
        return entityData.get(GROW_START) >= 0;
    }

    void startCurling(Player player) {
        curlingFor = player;
        entityData.set(CURL_START, (int) level().getGameTime());
        setTarget(null);
        getNavigation().stop();
        playSound(SoundEvents.BIG_DRIPLEAF_TILT_DOWN, 1, 1.2F);
    }

    /** Set down from the item: the tentacles unfurl over CURL_TICKS. */
    void startGrowing() {
        entityData.set(GROW_START, (int) level().getGameTime());
        playSound(SoundEvents.BIG_DRIPLEAF_TILT_UP, 1, 1.2F);
    }

    /** 0 = tentacles out, 1 = fully curled up under the head. */
    float curlAmount(float partialTicks) {
        int now = (int) level().getGameTime();
        int curl = entityData.get(CURL_START);
        if (curl >= 0) {
            return Mth.clamp((now - curl + partialTicks) / CURL_TICKS, 0, 1);
        }
        int grow = entityData.get(GROW_START);
        return grow >= 0 ? 1 - Mth.clamp((now - grow + partialTicks) / CURL_TICKS, 0, 1) : 0;
    }

    @Override
    public boolean isImmobile() {
        return super.isImmobile() || curling() || growing();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            return;
        }
        int now = (int) level().getGameTime();
        if (curling() || growing()) {
            setDeltaMovement(Vec3.ZERO);
        }
        if (growing() && now - entityData.get(GROW_START) >= CURL_TICKS) {
            entityData.set(GROW_START, -1);
        }
        if (curling() && now - entityData.get(CURL_START) >= CURL_TICKS && isAlive()) {
            ItemStack item = SiftSproutItem.of(this);
            if (curlingFor == null || !curlingFor.isAlive() || !curlingFor.getInventory().add(item)) {
                spawnAtLocation(item);
            }
            playSound(SoundEvents.ITEM_PICKUP, 0.6F, 1.1F);
            discard();
        }
    }

    // ----------------------------------------------------------------- persistence
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide()) {
            setSitting(false);
        }
        return hurt;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return !isTame() && super.shouldDespawnInPeaceful();
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return !isTame() && super.removeWhenFarAway(distance);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        ownerId().ifPresent(owner -> tag.putUUID("Owner", owner));
        tag.putBoolean("Sitting", isSitting());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(OWNER, tag.hasUUID("Owner") ? Optional.of(tag.getUUID("Owner")) : Optional.empty());
        setSitting(tag.getBoolean("Sitting"));
    }

    // ----------------------------------------------------------------- goals
    private final class SitGoal extends Goal {
        SitGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return isTame() && isSitting();
        }

        @Override
        public void start() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            setDeltaMovement(getDeltaMovement().scale(0.5));
        }
    }

    private final class FollowOwnerGoal extends Goal {
        private LivingEntity owner;
        private int repath;

        FollowOwnerGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            owner = getOwner();
            return isTame() && !isSitting() && getTarget() == null && owner != null && !owner.isSpectator()
                    && owner.level() == level() && distanceToSqr(owner) > 36;
        }

        @Override
        public boolean canContinueToUse() {
            return owner != null && owner.isAlive() && !isSitting() && getTarget() == null
                    && owner.level() == level() && distanceToSqr(owner) > 9;
        }

        @Override
        public void start() {
            repath = 0;
        }

        @Override
        public void stop() {
            owner = null;
            getNavigation().stop();
        }

        @Override
        public void tick() {
            getLookControl().setLookAt(owner, 10, getMaxHeadXRot());
            if (--repath > 0) {
                return;
            }
            repath = 10;
            if (distanceToSqr(owner) > 16 * 16) {
                // Too far behind: float back next to the owner, like a tamed wolf teleports.
                Vec3 near = owner.position().add(random.nextInt(5) - 2, 1.5, random.nextInt(5) - 2);
                if (level().noCollision(SiftSprout.this, getBoundingBox().move(near.subtract(position())))) {
                    moveTo(near.x, near.y, near.z, getYRot(), getXRot());
                    getNavigation().stop();
                }
            } else {
                getNavigation().moveTo(owner, 1.2);
            }
        }
    }

    /** Wolf-style targeting: whoever hurt the owner (attacker) or whatever the owner hurt. */
    private final class DefendOwnerGoal extends TargetGoal {
        private final boolean attacker;
        private LivingEntity found;
        private int seen;

        DefendOwnerGoal(boolean attacker) {
            super(SiftSprout.this, false);
            this.attacker = attacker;
            setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            LivingEntity owner = getOwner();
            if (!isTame() || isSitting() || owner == null) {
                return false;
            }
            found = attacker ? owner.getLastHurtByMob() : owner.getLastHurtMob();
            int stamp = attacker ? owner.getLastHurtByMobTimestamp() : owner.getLastHurtMobTimestamp();
            return stamp != seen && found != null && SiftSprout.this.canAttack(found)
                    && canAttack(found, TargetingConditions.DEFAULT);
        }

        @Override
        public void start() {
            LivingEntity owner = getOwner();
            if (owner != null) {
                seen = attacker ? owner.getLastHurtByMobTimestamp() : owner.getLastHurtMobTimestamp();
            }
            mob.setTarget(found);
            super.start();
        }
    }
}
