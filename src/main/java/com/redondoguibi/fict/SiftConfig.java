package com.redondoguibi.fict;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Everything a pack maker or server owner may want to tune, in
 * {@code config/thefict-common.toml} (world and mobs; the server's copy wins) and
 * {@code config/thefict-client.toml} (visuals). Both are editable in game from
 * Mods > The Fict > Config.
 *
 * <p>World generation values are read while chunks generate. Changing them on an
 * existing world only affects chunks generated afterwards (borders can show seams).
 */
final class SiftConfig {
    static final ModConfigSpec COMMON_SPEC;
    static final ModConfigSpec CLIENT_SPEC;

    // ----------------------------------------------------------------- world
    static final ModConfigSpec.DoubleValue BIOME_SIZE;
    static final ModConfigSpec.IntValue MONARCH_NEST_SPACING;
    static final ModConfigSpec.IntValue MONARCH_NEST_SEPARATION;
    static final ModConfigSpec.IntValue LANDMARK_SPACING;
    static final ModConfigSpec.IntValue LANDMARK_SEPARATION;
    static final ModConfigSpec.BooleanValue ICHOR_DAMAGES;

    // ----------------------------------------------------------------- mobs
    static final ModConfigSpec.DoubleValue GLOBAL_HEALTH;
    static final ModConfigSpec.DoubleValue GLOBAL_DAMAGE;
    static final ModConfigSpec.DoubleValue GLOBAL_SPAWN_CHANCE;
    private static final Map<SiftSpecies, MobStats> MOBS = new EnumMap<>(SiftSpecies.class);

    // ----------------------------------------------------------------- client
    static final ModConfigSpec.BooleanValue AMBIENT_MOTES;
    static final ModConfigSpec.BooleanValue SKY_PANES;
    static final ModConfigSpec.DoubleValue ICHOR_FOG_DISTANCE;

    record MobStats(ModConfigSpec.IntValue health, ModConfigSpec.DoubleValue damage,
                    ModConfigSpec.DoubleValue speed, ModConfigSpec.DoubleValue size,
                    ModConfigSpec.DoubleValue spawnChance) {}

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.comment("The Sift dimension. World generation values only affect chunks generated after a change.")
                .push("world");
        BIOME_SIZE = b.comment("Size of the Sift biomes (Singer's Meadow, Humbler Huskland, Lullaby Hills).",
                        "1.0 = default, 2.0 = twice as wide, 0.5 = half.")
                .defineInRange("biomeSize", 1.0, 0.25, 4.0);
        MONARCH_NEST_SPACING = b.comment("Average distance in chunks between Monarch nests (caves). Higher = rarer.")
                .defineInRange("monarchNestSpacing", 26, 6, 256);
        MONARCH_NEST_SEPARATION = b.comment("Minimum distance in chunks between Monarch nests (kept below the spacing).")
                .defineInRange("monarchNestSeparation", 12, 2, 255);
        LANDMARK_SPACING = b.comment("Average distance in chunks between Huskland carapace fragments.")
                .defineInRange("landmarkSpacing", 16, 4, 256);
        LANDMARK_SEPARATION = b.comment("Minimum distance in chunks between carapace fragments.")
                .defineInRange("landmarkSeparation", 8, 1, 255);
        ICHOR_DAMAGES = b.comment("Whether swimming in ichor hurts creatures that are not immune to it.")
                .define("ichorDamages", true);
        b.pop();

        b.comment("Sift creatures. Changes apply to creatures already in the world when they load.").push("mobs");
        GLOBAL_HEALTH = b.comment("Multiplies the health of every Sift creature.")
                .defineInRange("globalHealthMultiplier", 1.0, 0.1, 20.0);
        GLOBAL_DAMAGE = b.comment("Multiplies the damage of every Sift creature (melee and projectiles).")
                .defineInRange("globalDamageMultiplier", 1.0, 0.0, 20.0);
        GLOBAL_SPAWN_CHANCE = b.comment("Chance (0-1) that a natural spawn attempt of any Sift creature succeeds.")
                .defineInRange("globalSpawnChance", 1.0, 0.0, 1.0);
        for (SiftSpecies species : SiftSpecies.values()) {
            b.push(species.id);
            MOBS.put(species, new MobStats(
                    b.comment("Maximum health.").defineInRange("health", species.health, 1, 4096),
                    b.comment("Damage multiplier (melee attack and projectiles).")
                            .defineInRange("damageMultiplier", 1.0, 0.0, 20.0),
                    b.comment("Movement speed multiplier.").defineInRange("speedMultiplier", 1.0, 0.1, 4.0),
                    b.comment("Size multiplier (model and hitbox).").defineInRange("size", 1.0, 0.25, 4.0),
                    b.comment("Chance (0-1) that a natural spawn attempt succeeds. 0 disables natural spawning.")
                            .defineInRange("spawnChance", 1.0, 0.0, 1.0)));
            b.pop();
        }
        b.pop();
        COMMON_SPEC = b.build();

        ModConfigSpec.Builder c = new ModConfigSpec.Builder();
        c.push("visuals");
        AMBIENT_MOTES = c.comment("Golden motes floating near the ground in the Sift.").define("ambientMotes", true);
        SKY_PANES = c.comment("Drifting translucent panes in the Sift sky.").define("skyPanes", true);
        ICHOR_FOG_DISTANCE = c.comment("How far (in blocks) you can see while inside ichor.")
                .defineInRange("ichorFogDistance", 6.0, 1.0, 64.0);
        c.pop();
        CLIENT_SPEC = c.build();
    }

    private SiftConfig() {}

    /** Health defaults that were raised: a file still holding the old default gets the new one. */
    private static final Map<SiftSpecies, Set<Integer>> OLD_HEALTH_DEFAULTS = Map.of(
            SiftSpecies.SENTINEL, Set.of(24, 60),
            SiftSpecies.SPROUT, Set.of(14),
            SiftSpecies.STALKER, Set.of(22),
            SiftSpecies.MONARCH, Set.of(240));

    static void register(ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, COMMON_SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, CLIENT_SPEC);
        if (container.getEventBus() != null) {
            container.getEventBus().addListener((ModConfigEvent.Loading event) -> {
                if (event.getConfig().getSpec() == COMMON_SPEC) {
                    migrateOldDefaults();
                }
            });
        }
    }

    static void migrateOldDefaults() {
        OLD_HEALTH_DEFAULTS.forEach((species, old) -> {
            var health = mob(species).health();
            if (old.contains(health.get()) && !old.contains(health.getDefault())) {
                health.set(health.getDefault());
                health.save();
            }
        });
    }

    static MobStats mob(SiftSpecies species) {
        return MOBS.get(species);
    }

    /** Reads a value, falling back to its default before the file is loaded (early registry work, tests). */
    static <T> T get(ModConfigSpec.ConfigValue<T> value) {
        try {
            return value.get();
        } catch (IllegalStateException notLoadedYet) {
            return value.getDefault();
        }
    }

    static double health(SiftSpecies species) {
        return get(mob(species).health()) * get(GLOBAL_HEALTH);
    }

    static double damageMultiplier(SiftSpecies species) {
        return get(mob(species).damage()) * get(GLOBAL_DAMAGE);
    }

    static double speedMultiplier(SiftSpecies species) {
        return get(mob(species).speed());
    }

    static double size(SiftSpecies species) {
        return get(mob(species).size());
    }

    static double spawnChance(SiftSpecies species) {
        return get(mob(species).spawnChance()) * get(GLOBAL_SPAWN_CHANCE);
    }
}
