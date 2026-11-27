package com.redondoguibi.fict;

import java.util.Optional;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

final class SiftMonarchNest extends Structure {
    private static final MapCodec<SiftMonarchNest> CODEC = simpleCodec(SiftMonarchNest::new);
    private static final DeferredRegister<StructureType<?>> TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, TheFict.MODID);
    private static final DeferredRegister<StructurePieceType> PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, TheFict.MODID);
    private static final DeferredHolder<StructureType<?>, StructureType<SiftMonarchNest>> TYPE =
            TYPES.register("monarch_nest", () -> () -> CODEC);
    private static final DeferredHolder<StructurePieceType, StructurePieceType.ContextlessType> CHAMBER =
            PIECES.register("monarch_chamber", () -> Chamber::new);
    private static final int RAMP_START = 13;
    private static final int MOUTH = 39;
    private static final int ROOM_RADIUS = 19;
    private static final int ROOF = 23;

    private SiftMonarchNest(StructureSettings settings) {
        super(settings);
    }

    static void register(IEventBus bus) {
        TYPES.register(bus);
        PIECES.register(bus);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        var chunk = context.chunkPos();
        BlockPos center = new BlockPos(chunk.getMiddleBlockX(), 0, chunk.getMiddleBlockZ());
        int lowestRoof = Integer.MAX_VALUE;
        // Sample the center and the margins before committing to a buried chamber.
        for (int x = -14; x <= 14; x += 7) {
            for (int z = -14; z <= 14; z += 7) {
                if (x * x + z * z <= 260) {
                    lowestRoof = Math.min(lowestRoof, height(context, center.offset(x, 0, z), Heightmap.Types.OCEAN_FLOOR_WG));
                }
            }
        }
        Direction direction = Direction.Plane.HORIZONTAL.getRandomDirection(context.random());
        for (int i = 0; i < 4; i++, direction = direction.getClockWise()) {
            BlockPos mouth = center.relative(direction, MOUTH);
            int entry = height(context, mouth, Heightmap.Types.OCEAN_FLOOR_WG);
            if (entry != height(context, mouth, Heightmap.Types.WORLD_SURFACE_WG)) {
                continue;
            }
            int floor = Math.min(lowestRoof - ROOF - 2, entry - 8);
            int rise = entry - floor - 1;
            if (rise > MOUTH - RAMP_START || floor < context.heightAccessor().getMinBuildHeight() + 8
                    || !hasPassage(context, center, direction, floor, rise)) {
                continue;
            }
            BlockPos perch = center.atY(floor);
            Chamber piece = new Chamber(perch, direction, rise);
            return Optional.of(new GenerationStub(perch, pieces -> pieces.addPiece(piece)));
        }
        return Optional.empty();
    }

    private static boolean hasPassage(GenerationContext context, BlockPos center, Direction entrance, int floor, int rise) {
        for (int z = RAMP_START + 5; z < MOUTH; z += 5) {
            if (height(context, center.relative(entrance, z), Heightmap.Types.OCEAN_FLOOR_WG)
                    < floor + rampHeight(z, rise) + 1) {
                return false;
            }
        }
        return true;
    }

    private static int height(GenerationContext context, BlockPos pos, Heightmap.Types type) {
        return context.chunkGenerator().getBaseHeight(pos.getX(), pos.getZ(), type,
                context.heightAccessor(), context.randomState());
    }

    private static int rampHeight(int z, int rise) {
        return Mth.clamp((z - RAMP_START) * rise / (MOUTH - RAMP_START), 0, rise);
    }

    @Override
    public StructureType<?> type() {
        return TYPE.get();
    }

    private static final class Chamber extends StructurePiece {
        private final BlockPos center;
        private final Direction entrance;
        private final int rise;

        private Chamber(BlockPos center, Direction entrance, int rise) {
            super(CHAMBER.get(), 0, BoundingBox.fromCorners(
                    center.offset(-ROOM_RADIUS, -2, -ROOM_RADIUS),
                    center.offset(ROOM_RADIUS, Math.max(ROOF, rise + 6), ROOM_RADIUS))
                    .encapsulate(center.relative(entrance, MOUTH)));
            this.center = center;
            this.entrance = entrance;
            this.rise = rise;
        }

        private Chamber(CompoundTag tag) {
            super(CHAMBER.get(), tag);
            center = BlockPos.of(tag.getLong("Center"));
            entrance = Direction.from2DDataValue(tag.getInt("Entrance"));
            rise = tag.getInt("Rise");
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
            tag.putLong("Center", center.asLong());
            tag.putInt("Entrance", entrance.get2DDataValue());
            tag.putInt("Rise", rise);
        }

        @Override
        public BlockPos getLocatorPosition() {
            return center.relative(entrance, MOUTH).above(rise + 1);
        }

        @Override
        public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                                RandomSource random, BoundingBox chunkBox, ChunkPos chunk, BlockPos pivot) {
            Palette palette = Palette.create();
            Direction right = entrance.getClockWise();
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            for (int x = Math.max(chunkBox.minX(), boundingBox.minX()); x <= Math.min(chunkBox.maxX(), boundingBox.maxX()); x++) {
                for (int z = Math.max(chunkBox.minZ(), boundingBox.minZ()); z <= Math.min(chunkBox.maxZ(), boundingBox.maxZ()); z++) {
                    int dx = x - center.getX();
                    int dz = z - center.getZ();
                    int localX = dx * right.getStepX() + dz * right.getStepZ();
                    int localZ = dx * entrance.getStepX() + dz * entrance.getStepZ();
                    double radius = Math.pow(localX / 15.5, 2) + Math.pow(localZ / 14.5, 2)
                            + Math.sin(localX * 0.63 + localZ * 0.21) * 0.06
                            + Math.sin(localZ * 0.86 - localX * 0.42) * 0.045;
                    for (int y = -2; y <= boundingBox.maxY() - center.getY(); y++) {
                        BlockState state = blockAt(localX, y, localZ, radius, palette);
                        if (state != null) {
                            level.setBlock(cursor.set(x, center.getY() + y, z), state, Block.UPDATE_CLIENTS);
                        }
                    }
                }
            }
        }

        private BlockState blockAt(int x, int y, int z, double radius, Palette p) {
            int side = Math.abs(x);
            int variation = (int) (Mth.getSeed(x, y, z) & 15);
            if (z >= RAMP_START - 3 && z <= MOUTH && side <= 4) {
                BlockState passage = passageAt(side, y - rampHeight(z, rise), z, variation, p);
                if (passage != null) {
                    return passage;
                }
            }
            double shell = radius + Math.pow(Math.max(0, y - 6) / 15.0, 2);
            if (shell > 1.18 || y > ROOF) {
                return null;
            }
            boolean pool = (x + 10) * (x + 10) + (z + 6) * (z + 6) <= 5
                    || (x - 10) * (x - 10) + (z - 5) * (z - 5) <= 5;
            if (y <= 0) {
                // MCD2 Monarch arena: dark floor broken by iridescent Ichor slicks,
                // red sculk creeping in from the rim, a clear ring around the perch.
                if (y == 0 && x == 0 && z == 0) return p.perch;
                boolean slick = (pool || x * x + z * z > 16 && radius < 0.82 && slick(x, z));
                if (slick && y == 0) return p.ichor;
                if (slick || y < 0) return p.slate;
                if (x * x + z * z <= 5) return p.cracked;
                if (radius > 0.66) return variation < 10 ? p.redSculk : p.sculk;
                if (radius > 0.48 && variation < 3) return p.redSculk;
                return variation < 2 ? p.cracked : p.floor;
            }
            if (shell >= 0.99) {
                if (variation == 0 && radius > 0.50 && y < 7) return p.luminous;
                if (variation < 6 && y <= 9) return p.sculk;
                return y % 7 <= 1 ? p.red : p.blue;
            }
            // Exposed fossil ribs frame the approach and leave the combat floor clear.
            if ((z == -8 || z == -3 || z == 2) && side >= 10 && y < 8
                    && side == 14 - y / 3 && variation > 1) {
                return p.bone;
            }
            return p.air;
        }

        private static boolean slick(int x, int z) {
            double v = Math.sin(x * 0.52 + z * 0.21) + Math.sin(z * 0.47 - x * 0.33)
                    + 0.8 * Math.sin((x + 2 * z) * 0.29);
            return v > 1.1;
        }

        private BlockState passageAt(int side, int height, int z, int variation, Palette p) {
            boolean mouth = z >= MOUTH - 2;
            if (height < -1 || height > (mouth ? 5 : 6)) return null;
            if (side <= 1) {
                if (height <= 0) return variation < 5 ? p.cracked : p.blue;
                if (height <= 4 || mouth) return p.air;
                return p.blue;
            }
            if (mouth) {
                if (z == MOUTH - 2 && side <= 3 && height >= 0 && height <= (side == 2 ? 4 : 2)) {
                    return height == 1 && side == 2 ? p.luminous : p.bone;
                }
                if (side == 2 && height >= 1) return p.air;
                return null;
            }
            if (side == 2 && height > 0 && height <= 3) return p.air;
            if (side == 3 && height == 2 && z % 6 == 0) return p.luminous;
            if (side > 3 || height > 5) return null;
            return variation < 5 ? p.sculk : p.blue;
        }
    }

    private record Palette(BlockState slate, BlockState blue, BlockState cracked, BlockState red, BlockState bone,
                           BlockState sculk, BlockState luminous, BlockState ichor, BlockState perch, BlockState air,
                           BlockState floor, BlockState redSculk) {
        private static Palette create() {
            return new Palette(SiftBlocks.SIFTSLATE.get().defaultBlockState(), state("huskland_blue_stone"),
                    state("huskland_blue_stone"), state("huskland_red_stone"), state("huskland_husk_bone"),
                    state("healthy_sculk"), state("lullaby_luminous_stone"),
                    SiftFluids.ICHOR.get().defaultFluidState().createLegacyBlock(),
                    SiftBlocks.MONARCH_PERCH.get().defaultBlockState(), Blocks.CAVE_AIR.defaultBlockState(),
                    state("huskland_blue_stone"), state("meadow_red_sculk"));
        }

        private static BlockState state(String id) {
            return BuiltInRegistries.BLOCK.get(TheFict.id(id)).defaultBlockState();
        }
    }
}
