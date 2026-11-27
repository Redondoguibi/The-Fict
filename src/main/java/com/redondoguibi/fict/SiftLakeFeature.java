package com.redondoguibi.fict;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

final class SiftLakeFeature extends Feature<SiftLakeFeature.Configuration> {
    SiftLakeFeature() {
        super(Configuration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<Configuration> context) {
        var config = context.config();
        var level = context.level();
        var origin = context.origin();
        var random = context.random();
        int major = config.radius() - random.nextInt(3);
        double minor = major * (0.67 + random.nextDouble() * 0.22);
        double turn = random.nextDouble() * Math.PI;
        double cos = Math.cos(turn);
        double sin = Math.sin(turn);
        double phase = random.nextDouble() * Mth.TWO_PI;
        int limit = Math.min(15, (int)Math.ceil(major * 1.16) + 1);
        if (overlapsLandmark(level, origin, limit)) {
            return false;
        }
        List<Column> basin = new ArrayList<>();
        int lowestRim = Integer.MAX_VALUE;
        for (int x = -limit; x <= limit; x++) {
            for (int z = -limit; z <= limit; z++) {
                double distance = distance(x, z, cos, sin, major, minor, phase);
                boolean bank = distance >= 1;
                if (bank && distance > 1.16
                        && distance(x + 1, z, cos, sin, major, minor, phase) >= 1
                        && distance(x - 1, z, cos, sin, major, minor, phase) >= 1
                        && distance(x, z + 1, cos, sin, major, minor, phase) >= 1
                        && distance(x, z - 1, cos, sin, major, minor, phase) >= 1) {
                    continue;
                }
                var column = origin.offset(x, 0, z);
                int top = level.getHeight(Heightmap.Types.OCEAN_FLOOR, column.getX(), column.getZ()) - 1;
                if (top <= level.getMinBuildHeight() + config.depth() + 2 || !level.ensureCanWrite(column.atY(top))
                        || !level.getFluidState(column.atY(top + 1)).isEmpty()) {
                    return false;
                }
                if (bank) {
                    lowestRim = Math.min(lowestRim, top);
                }
                basin.add(new Column(column.atY(top), distance, bank));
            }
        }
        int waterline = Math.min(origin.getY() - 2, lowestRim + 1);
        // Try a lower waterline on slopes instead of leaving a high, artificial dam.
        for (Column column : basin) {
            if (!column.bank() && column.top().getY() < waterline - 2) {
                waterline = column.top().getY() + 2;
            }
        }
        if (waterline < origin.getY() - 8 || !config.fluid().getFluidState().isSource()) {
            return false;
        }
        // Check the whole footprint before making any changes, including the wall of the basin.
        for (Column column : basin) {
            BlockPos top = column.top();
            int low = waterline - config.depth() - 1;
            int high = Math.max(top.getY() + 1, waterline);
            if (low <= level.getMinBuildHeight() || high >= level.getMaxBuildHeight() || high > waterline + 8
                    || !level.ensureCanWrite(top.atY(low)) || !level.ensureCanWrite(top.atY(high))) {
                return false;
            }
            int supportTop = column.bank() ? Math.min(waterline, top.getY())
                    : floor(waterline, column.distance(), config.depth()) - 1;
            for (int y = low; y <= high; y++) {
                BlockPos pos = top.atY(y);
                BlockState state = level.getBlockState(pos);
                if (state.is(BlockTags.FEATURES_CANNOT_REPLACE) || state.hasBlockEntity() || !state.getFluidState().isEmpty()) {
                    return false;
                }
                if (y <= supportTop && !state.isFaceSturdy(level, pos, Direction.UP)) {
                    return false;
                }
            }
        }
        for (Column column : basin) {
            BlockPos top = column.top();
            if (column.bank()) {
                if (top.getY() <= waterline + 2) {
                    int shoreY = Math.max(top.getY(), waterline);
                    for (int y = top.getY(); y <= shoreY; y++) {
                        level.setBlock(top.atY(y), config.shore(), Block.UPDATE_CLIENTS);
                    }
                    config.shorePlant().ifPresent(plant -> {
                        var pos = top.atY(shoreY + 1);
                        double growth = Math.sin(top.getX() * 0.55 + top.getZ() * 0.32 + phase);
                        if (growth > 0.72 && random.nextInt(3) == 0 && level.isEmptyBlock(pos) && plant.canSurvive(level, pos)) {
                            level.setBlock(pos, plant, Block.UPDATE_CLIENTS);
                        }
                    });
                }
                continue;
            }
            int floor = floor(waterline, column.distance(), config.depth());
            level.setBlock(top.atY(floor), column.distance() > 0.72 ? config.shore() : config.bed(), Block.UPDATE_CLIENTS);
            for (int y = floor + 1; y <= waterline; y++) {
                level.setBlock(top.atY(y), config.fluid(), Block.UPDATE_CLIENTS);
            }
            clearAbove(level, top, waterline);
        }
        return true;
    }

    private static boolean overlapsLandmark(WorldGenLevel level, BlockPos origin, int radius) {
        if (!(level instanceof WorldGenRegion region)) {
            return false;
        }
        var structures = level.getLevel().structureManager().forWorldGenRegion(region);
        var min = new ChunkPos(origin.offset(-radius, 0, -radius));
        var max = new ChunkPos(origin.offset(radius, 0, radius));
        for (int x = min.x; x <= max.x; x++) {
            for (int z = min.z; z <= max.z; z++) {
                for (var start : structures.startsForStructure(new ChunkPos(x, z), structure -> structure instanceof SiftLandmarkStructure)) {
                    if (start.getBoundingBox().intersects(origin.getX() - radius, origin.getZ() - radius,
                            origin.getX() + radius, origin.getZ() + radius)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static double distance(int x, int z, double cos, double sin, int major, double minor, double phase) {
        double u = (x * cos + z * sin) / major;
        double v = (z * cos - x * sin) / minor;
        double angle = Math.atan2(v, u);
        double edge = 0.98 + Math.sin(3 * angle + phase) * 0.11 + Math.cos(5 * angle + phase) * 0.07;
        return Math.hypot(u, v) / edge;
    }

    private static int floor(int waterline, double distance, int depth) {
        return waterline - 1 - (int)((1 - distance * distance) * (depth - 1));
    }

    private static void clearAbove(WorldGenLevel level, BlockPos top, int waterline) {
        for (int y = waterline + 1; y <= top.getY() + 1; y++) {
            BlockPos pos = top.atY(y);
            if (!level.isEmptyBlock(pos)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                if (level.getChunk(pos) instanceof net.minecraft.world.level.chunk.ProtoChunk chunk) {
                    chunk.markPosForPostprocessing(pos);   // placed into a finished chunk (tests): nothing to do
                }
            }
        }
    }

    private record Column(BlockPos top, double distance, boolean bank) {}

    record Configuration(BlockState fluid, BlockState bed, BlockState shore, Optional<BlockState> shorePlant, int radius, int depth)
            implements FeatureConfiguration {
        private static final Codec<Configuration> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BlockState.CODEC.fieldOf("fluid").forGetter(Configuration::fluid),
                BlockState.CODEC.fieldOf("bed").forGetter(Configuration::bed),
                BlockState.CODEC.fieldOf("shore").forGetter(Configuration::shore),
                BlockState.CODEC.optionalFieldOf("shore_plant").forGetter(Configuration::shorePlant),
                Codec.intRange(6, 12).fieldOf("radius").forGetter(Configuration::radius),
                Codec.intRange(2, 7).fieldOf("depth").forGetter(Configuration::depth)
        ).apply(instance, Configuration::new));
    }
}
