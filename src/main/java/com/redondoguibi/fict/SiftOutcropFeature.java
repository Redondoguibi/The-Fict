package com.redondoguibi.fict;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

final class SiftOutcropFeature extends Feature<SiftOutcropFeature.Configuration> {
    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, TheFict.MODID);

    static void register(IEventBus bus) {
        FEATURES.register("outcrop", SiftOutcropFeature::new);
        FEATURES.register("surface_basin", SiftLakeFeature::new);
        FEATURES.register(bus);
    }

    private SiftOutcropFeature() {
        super(Configuration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<Configuration> context) {
        var level = context.level();
        var origin = context.origin();
        var config = context.config();
        var random = context.random();
        int radiusX = config.radius();
        int radiusZ = 1 + random.nextInt(radiusX);
        boolean turn = random.nextBoolean();
        boolean placed = false;

        for (int x = -radiusX; x <= radiusX; x++) {
            for (int z = -radiusZ; z <= radiusZ; z++) {
                double dx = (double) x / radiusX;
                double dz = (double) z / radiusZ;
                double distance = dx * dx + dz * dz;
                if (distance >= 1) {
                    continue;
                }
                BlockPos pos = origin.offset(turn ? z : x, 0, turn ? x : z);
                if (level.isEmptyBlock(pos.below())) {
                    pos = pos.below();
                }
                if (level.getBlockState(pos).isFaceSturdy(level, pos, Direction.UP)) {
                    pos = pos.above();
                }
                BlockPos ground = pos.below();
                if (!level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)) {
                    continue;
                }
                int height = Math.max(1, (int) (config.height() * (1 - distance) + random.nextFloat()));
                for (int y = 0; y < height; y++) {
                    BlockPos block = pos.above(y);
                    if (!level.getBlockState(block).canBeReplaced() || !level.getFluidState(block).isEmpty()) {
                        break;
                    }
                    placed |= level.setBlock(block, config.state(), 2);
                }
            }
        }
        return placed;
    }

    record Configuration(BlockState state, int radius, int height) implements FeatureConfiguration {
        private static final Codec<Configuration> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BlockState.CODEC.fieldOf("state").forGetter(Configuration::state),
                Codec.intRange(2, 6).fieldOf("radius").forGetter(Configuration::radius),
                Codec.intRange(1, 5).fieldOf("height").forGetter(Configuration::height)
        ).apply(instance, Configuration::new));
    }
}
