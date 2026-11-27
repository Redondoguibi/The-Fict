package com.redondoguibi.fict;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

final class SiftEntities {
    private static final DeferredRegister<EntityType<?>> TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, TheFict.MODID);
    private static final Map<SiftSpecies, DeferredHolder<EntityType<?>, EntityType<SiftMob>>> MOBS =
            new EnumMap<>(SiftSpecies.class);
    static final DeferredHolder<EntityType<?>, EntityType<SiftSpit>> SPIT = TYPES.register("pollinator_projectile",
            () -> EntityType.Builder.<SiftSpit>of(SiftSpit::new, MobCategory.MISC).sized(0.35F, 0.35F)
                    .clientTrackingRange(6).updateInterval(2).build(TheFict.id("pollinator_projectile").toString()));
    static final DeferredHolder<EntityType<?>, EntityType<SiftSickleArc>> SICKLE_ARC = TYPES.register("sickle_arc",
            () -> EntityType.Builder.<SiftSickleArc>of(SiftSickleArc::new, MobCategory.MISC).sized(0.26F, 0.26F)
                    .clientTrackingRange(5).updateInterval(2).build(TheFict.id("sickle_arc").toString()));
    static final DeferredHolder<EntityType<?>, EntityType<SiftMonarchShard>> MONARCH_SHARD =
            TYPES.register("monarch_shard", () -> EntityType.Builder.<SiftMonarchShard>of(SiftMonarchShard::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F).clientTrackingRange(8).updateInterval(2)
                    .build(TheFict.id("monarch_shard").toString()));

    /** A tamed Sprout curled up for carrying (see SiftSprout). */
    static final net.neoforged.neoforge.registries.DeferredItem<SiftSproutItem> CURLED_SPROUT =
            SiftBlocks.ITEMS.register("curled_sprout", SiftSproutItem::new);

    private SiftEntities() {}

    static void register(IEventBus bus) {
        for (SiftSpecies species : SiftSpecies.values()) {
            var type = TYPES.register(species.id, () -> EntityType.Builder.<SiftMob>of(
                            (entityType, level) -> switch (species) {
                                case MONARCH -> new SiftMonarch(entityType, level);
                                case SPROUT -> new SiftSprout(entityType, level);
                                default -> new SiftMob(entityType, level, species);
                            },
                            species.hostile() ? MobCategory.MONSTER : MobCategory.CREATURE)
                    .sized(species.width, species.height).clientTrackingRange(8).build(TheFict.id(species.id).toString()));
            MOBS.put(species, type);
            // Every native Sift species has a testable egg in the The Fict tab.
            // Each item uses its own hand-painted 16x16 sprite (not a generic egg tint).
            SiftBlocks.ITEMS.register(species.id + "_spawn_egg",
                    () -> new DeferredSpawnEggItem(type, 0x3a5361, 0x9c8cba, new Item.Properties()));
        }
        TYPES.register(bus);
        bus.addListener(SiftEntities::attributes);
        bus.addListener(SiftEntities::spawnPlacements);
    }

    static EntityType<SiftMob> type(SiftSpecies species) {
        return MOBS.get(species).get();
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        for (SiftSpecies species : SiftSpecies.values()) {
            if (species == SiftSpecies.MONARCH) {
                event.put(type(species), SiftMonarch.createAttributes().build());
                continue;
            }
            event.put(type(species), SiftMob.createMobAttributes()
                    .add(Attributes.MAX_HEALTH, species.health)
                    .add(Attributes.SCALE, species.scale())
                    .add(Attributes.MOVEMENT_SPEED, species.baseSpeed())
                    .add(Attributes.FLYING_SPEED, 0.28).add(Attributes.FOLLOW_RANGE, 22)
                    .add(Attributes.ATTACK_DAMAGE, 3).build());
        }
    }

    private static void spawnPlacements(RegisterSpawnPlacementsEvent event) {
        for (SiftSpecies species : SiftSpecies.values()) {
            if (species != SiftSpecies.SINGER && species != SiftSpecies.MONARCH) {
                event.register(type(species), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        (type, level, reason, pos, random) -> level.getLevel().dimension() == SiftPortals.SIFT
                                && random.nextDouble() < SiftConfig.spawnChance(species)
                                && level.getFluidState(pos).isEmpty()
                                && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP),
                        RegisterSpawnPlacementsEvent.Operation.REPLACE);
            }
        }
    }
}
