package com.redondoguibi.fict;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;

final class SiftReturnPortal {
    private SiftReturnPortal() {}

    static SiftPortals.Gate place(ServerLevel level, SiftPortals.Gate origin, int scale) {
        int x = Math.floorDiv(origin.base().getX(), scale);
        int z = Math.floorDiv(origin.base().getZ(), scale);
        level.getChunkAt(new BlockPos(x, 0, z));
        int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        int y = Mth.clamp(ground + 3, level.getMinBuildHeight() + 5, level.getMaxBuildHeight() - 11);
        var gate = new SiftPortals.Gate(new BlockPos(x, y, z), origin.front(), -5, 5, 7);
        BlockState foundation = material("meadow_ochre_stone");
        BlockState tile = material("siftslate");
        BlockState dark = SiftBlocks.REINFORCED_SIFTSLATE.get().defaultBlockState();
        BlockState moss = material("meadow_teal_grass");
        BlockState stair = material("cobbled_siftslate_stairs")
                .setValue(BlockStateProperties.HORIZONTAL_FACING, gate.front().getOpposite());

        // Broad terraced approach, with a clear landing on both sides of the gate.
        for (int depth = -4; depth <= 8; depth++) {
            int width = depth <= 2 ? 7 : depth <= 4 ? 5 : depth <= 6 ? 6 : 7;
            int step = depth <= 2 ? 0 : (depth - 1) / 2;
            for (int offset = -width; offset <= width; offset++) {
                BlockPos floor = gate.at(offset, -1 - step).relative(gate.front(), depth);
                int pattern = (int) (Mth.getSeed(floor) & 15);
                boolean edge = Math.abs(offset) >= width - 1;
                boolean paved = step == 0 ? pattern < 12 : !edge && pattern < 6;
                BlockState surface = edge && pattern < 8 ? moss : paved ? tile : foundation;
                placeFooting(level, floor, surface, foundation);
                for (int clearance = 1; clearance <= 4; clearance++) {
                    set(level, floor.above(clearance), Blocks.AIR.defaultBlockState());
                }
                if (step > 0 && depth % 2 == 1 && !edge) {
                    set(level, floor.above(), stair);
                } else if (surface == moss && step != 0 && pattern < 4) {
                    BlockState foliage = material(pattern == 0 ? "coral_bush" : "sift_blue_grass");
                    if (foliage.canSurvive(level, floor.above())) {
                        set(level, floor.above(), foliage);
                    }
                }
            }
        }

        for (int depth = -1; depth <= 1; depth++) {
            for (int offset = -7; offset <= 7; offset++) {
                int side = Math.abs(offset);
                for (int row = -1; row <= 8; row++) {
                    BlockPos pos = gate.at(offset, row).relative(gate.front(), depth);
                    if (side <= 5 && row >= 0 && row < 7) {
                        set(level, pos, Blocks.AIR.defaultBlockState());
                    } else if (row == -1 || row == 7 || side == 6 && row < 7
                            || side == 7 && (row <= 1 || row == 6)) {
                        set(level, pos, row == -1 && side <= 5 ? tile : dark);
                    } else if (row == 8 && side < 7 && (side <= 4 || depth == 0)) {
                        set(level, pos, moss);
                    }
                }
            }
        }
        SiftPortals.setOpen(level, gate, true);
        return gate;
    }

    private static void placeFooting(ServerLevel level, BlockPos top, BlockState surface, BlockState foundation) {
        BlockPos.MutableBlockPos below = top.below().mutable();
        // Sift terraces and canyons drop sheer for up to ~55 blocks. Footings reach the
        // ground below instead of leaving a floating approach over a cliff edge.
        for (int depth = 0; depth < 56 && below.getY() > level.getMinBuildHeight(); depth++) {
            if (level.getBlockState(below).blocksMotion()) {
                break;
            }
            set(level, below, foundation);
            below.move(0, -1, 0);
        }
        set(level, top, surface);
    }

    private static BlockState material(String name) {
        return BuiltInRegistries.BLOCK.get(TheFict.id(name)).defaultBlockState();
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_CLIENTS);
    }
}
