package com.redondoguibi.fict;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * World generation hooks that read {@link SiftConfig} while chunks generate:
 * <ul>
 *   <li>{@code thefict:biome_noise}: a 2D noise whose horizontal scale follows
 *       {@code world.biomeSize}. It drives the Sift region value, which picks the biome
 *       and blends the biome terrains, so the biomes and their terrain grow together.</li>
 *   <li>{@code thefict:configured_spread}: vanilla random spread structure placement
 *       whose spacing/separation come from the config ({@code /locate} keeps working).</li>
 * </ul>
 */
final class SiftWorldConfig {
    private static final DeferredRegister<MapCodec<? extends DensityFunction>> DENSITY =
            DeferredRegister.create(Registries.DENSITY_FUNCTION_TYPE, TheFict.MODID);
    private static final DeferredRegister<StructurePlacementType<?>> PLACEMENTS =
            DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, TheFict.MODID);
    static final DeferredHolder<StructurePlacementType<?>, StructurePlacementType<ConfiguredSpread>> CONFIGURED_SPREAD =
            PLACEMENTS.register("configured_spread", () -> () -> ConfiguredSpread.CODEC);

    private SiftWorldConfig() {}

    static void register(IEventBus bus) {
        DENSITY.register("biome_noise", () -> BiomeNoise.DATA_CODEC);
        DENSITY.register(bus);
        PLACEMENTS.register(bus);
    }

    // ------------------------------------------------------------------ biome size
    record BiomeNoise(DensityFunction.NoiseHolder noise, double xzScale) implements DensityFunction.SimpleFunction {
        static final MapCodec<BiomeNoise> DATA_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                DensityFunction.NoiseHolder.CODEC.fieldOf("noise").forGetter(BiomeNoise::noise),
                Codec.DOUBLE.fieldOf("xz_scale").forGetter(BiomeNoise::xzScale)
        ).apply(i, BiomeNoise::new));
        static final KeyDispatchDataCodec<BiomeNoise> CODEC = KeyDispatchDataCodec.of(DATA_CODEC);

        @Override
        public double compute(FunctionContext context) {
            double scale = xzScale / SiftConfig.get(SiftConfig.BIOME_SIZE);
            return noise.getValue(context.blockX() * scale, 0, context.blockZ() * scale);
        }

        @Override
        public DensityFunction mapAll(Visitor visitor) {
            return visitor.apply(new BiomeNoise(visitor.visitNoise(noise), xzScale));
        }

        @Override
        public double minValue() {
            return -maxValue();
        }

        @Override
        public double maxValue() {
            return noise.maxValue();
        }

        @Override
        public KeyDispatchDataCodec<? extends DensityFunction> codec() {
            return CODEC;
        }
    }

    // ------------------------------------------------------------------ structure rarity
    enum Setting {
        MONARCH_NEST, LANDMARK;

        static final Codec<Setting> CODEC = Codec.STRING.xmap(s -> valueOf(s.toUpperCase(java.util.Locale.ROOT)),
                s -> s.name().toLowerCase(java.util.Locale.ROOT));

        int spacing() {
            return SiftConfig.get(this == MONARCH_NEST ? SiftConfig.MONARCH_NEST_SPACING : SiftConfig.LANDMARK_SPACING);
        }

        int separation() {
            int separation = SiftConfig.get(this == MONARCH_NEST
                    ? SiftConfig.MONARCH_NEST_SEPARATION : SiftConfig.LANDMARK_SEPARATION);
            return Math.max(0, Math.min(separation, spacing() - 1));
        }
    }

    static final class ConfiguredSpread extends RandomSpreadStructurePlacement {
        static final MapCodec<ConfiguredSpread> CODEC = RecordCodecBuilder.mapCodec(i -> placementCodec(i)
                .and(Setting.CODEC.fieldOf("setting").forGetter(ConfiguredSpread::setting))
                .apply(i, ConfiguredSpread::new));
        private final Setting setting;

        ConfiguredSpread(Vec3i locateOffset, FrequencyReductionMethod reduction, float frequency, int salt,
                         Optional<StructurePlacement.ExclusionZone> exclusion, Setting setting) {
            super(locateOffset, reduction, frequency, salt, exclusion, 2, 1, RandomSpreadType.LINEAR);
            this.setting = setting;
        }

        Setting setting() {
            return setting;
        }

        @Override
        public int spacing() {
            return setting.spacing();
        }

        @Override
        public int separation() {
            return setting.separation();
        }

        @Override
        public ChunkPos getPotentialStructureChunk(long seed, int regionX, int regionZ) {
            int spacing = spacing();
            int i = Math.floorDiv(regionX, spacing);
            int j = Math.floorDiv(regionZ, spacing);
            WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0L));
            random.setLargeFeatureWithSalt(seed, i, j, salt());
            int range = spacing - separation();
            int dx = spreadType().evaluate(random, range);
            int dz = spreadType().evaluate(random, range);
            return new ChunkPos(i * spacing + dx, j * spacing + dz);
        }

        @Override
        public StructurePlacementType<?> type() {
            return CONFIGURED_SPREAD.get();
        }
    }
}
