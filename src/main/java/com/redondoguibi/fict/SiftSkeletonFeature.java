package com.redondoguibi.fict;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Giant husk skeletons half sunk in Humbler Huskland sand: an arched spine of
 * vertebrae with dorsal spikes, a ribcage that shrinks toward the tail, and a
 * horned skull with hollow eyes and a jutting jaw. Some are only a ribcage
 * breaking the surface. Every shape is procedural, so no two are alike.
 *
 * <p>All writes stay within 14 blocks of the origin (the origin chunk plus its
 * neighbours, which a feature may touch).
 */
final class SiftSkeletonFeature extends Feature<NoneFeatureConfiguration> {
    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, TheFict.MODID);
    private static final int REACH = 14;

    static void register(IEventBus bus) {
        FEATURES.register("husk_skeleton", SiftSkeletonFeature::new);
        FEATURES.register(bus);
    }

    private SiftSkeletonFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        if (!level.getFluidState(origin.below()).isEmpty() || !level.getFluidState(origin).isEmpty()) {
            return false;
        }
        Skeleton s = new Skeleton(level, origin);
        boolean ribsOnly = random.nextInt(4) == 0;
        int length = ribsOnly ? 9 + random.nextInt(4) : 18 + random.nextInt(8);
        double yaw = random.nextDouble() * Math.PI * 2;
        double tilt = (random.nextDouble() - 0.5) * 0.7; // lying slightly on one side
        double arch = ribsOnly ? 3.0 : 4.0 + random.nextDouble() * 2.5;
        double sink = ribsOnly ? 2.5 : 1.0 + random.nextDouble();
        double dirX = Math.cos(yaw);
        double dirZ = Math.sin(yaw);
        double sideX = -dirZ;
        double sideZ = dirX;
        double half = length / 2.0;

        for (int i = 0; i <= length; i++) {
            double t = (double) i / length;
            double along = i - half;
            double cx = origin.getX() + dirX * along + sideX * Math.sin(t * Math.PI * 1.3) * 1.2;
            double cz = origin.getZ() + dirZ * along + sideZ * Math.sin(t * Math.PI * 1.3) * 1.2;
            double rise = arch * Math.sin(t * Math.PI) - sink - (ribsOnly ? 0 : 2.5 * t * t); // tail dives
            double cy = s.ground(cx, cz) + rise;
            s.put(cx, cy, cz, s.fossil);
            if (i % 2 == 0 && t > 0.1 && t < 0.85) {
                s.put(cx, cy + 1, cz, s.bone); // dorsal spike
                if (i % 4 == 0) {
                    s.put(cx, cy + 2, cz, s.bone);
                }
            }
            // Ribs: arcs down both flanks, largest behind the shoulders, shrinking to the tail.
            // One rib pair every third vertebra keeps the cage readable as separate ribs.
            boolean ribStation = i % 3 == 1 && t > (ribsOnly ? 0.05 : 0.18) && t < (ribsOnly ? 0.95 : 0.7);
            if (ribStation) {
                double radius = (ribsOnly ? 4.5 : 5.5) * (1.0 - Math.abs(t - 0.38) * 1.1);
                for (int sideSign = -1; sideSign <= 1; sideSign += 2) {
                    for (double a = 0.15; a <= 2.5; a += 0.18) {
                        double out = Math.sin(a) * radius;
                        double down = (1 - Math.cos(a)) * radius * 0.9;
                        // Tilt: one flank rises, the other sinks, as if the carcass rolled over.
                        s.put(cx + sideX * out * sideSign, cy - down + Math.sin(tilt) * out * sideSign,
                                cz + sideZ * out * sideSign, s.bone);
                    }
                }
            }
        }
        if (!ribsOnly) {
            skull(s, origin, dirX, dirZ, sideX, sideZ, half, arch, sink, random);
        }
        return s.placed;
    }

    private static void skull(Skeleton s, BlockPos origin, double dirX, double dirZ, double sideX, double sideZ,
                              double half, double arch, double sink, RandomSource random) {
        double hx = origin.getX() + dirX * (half + 1.5);
        double hz = origin.getZ() + dirZ * (half + 1.5);
        double hy = s.ground(hx, hz) + 1.2 - sink * 0.5;
        // Cranium: a squat ellipsoid, hollow eye sockets on both sides.
        for (int x = -3; x <= 3; x++) {
            for (int y = -2; y <= 2; y++) {
                for (int z = -2; z <= 2; z++) {
                    double e = x * x / 9.0 + y * y / 5.0 + z * z / 5.0;
                    if (e > 1.0) {
                        continue;
                    }
                    double wx = hx + dirX * x + sideX * z;
                    double wz = hz + dirZ * x + sideZ * z;
                    boolean socket = x == 1 && y == 0 && Math.abs(z) == 2;
                    s.put(wx, hy + y, wz, socket ? s.air : e > 0.55 ? s.fossil : s.air);
                }
            }
        }
        // Jaw: two bone prongs jutting forward and down.
        for (int k = 3; k <= 6; k++) {
            for (int side = -1; side <= 1; side += 2) {
                s.put(hx + dirX * k + sideX * side, hy - 1.5 - k * 0.2, hz + dirZ * k + sideZ * side, s.bone);
            }
        }
        // Horns: curving back and up from the crown.
        int horn = 4 + random.nextInt(3);
        for (int k = 0; k <= horn; k++) {
            double back = -k * 0.8;
            double up = 2 + Math.sqrt(k) * 1.6;
            for (int side = -1; side <= 1; side += 2) {
                s.put(hx + dirX * back + sideX * side * (1.6 + k * 0.25), hy + up,
                        hz + dirZ * back + sideZ * side * (1.6 + k * 0.25), s.bone);
            }
        }
    }

    /** Placement helper: rasterises world-space points, respecting reach and terrain. */
    private static final class Skeleton {
        private final WorldGenLevel level;
        private final BlockPos origin;
        private final BlockState bone;
        private final BlockState fossil;
        private final BlockState air = Blocks.AIR.defaultBlockState();
        private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        private boolean placed;

        private Skeleton(WorldGenLevel level, BlockPos origin) {
            this.level = level;
            this.origin = origin;
            this.bone = state("huskland_husk_bone");
            this.fossil = state("huskland_fossil");
        }

        private static BlockState state(String id) {
            return BuiltInRegistries.BLOCK.get(TheFict.id(id)).defaultBlockState();
        }

        private double ground(double x, double z) {
            int bx = Mth.clamp(Mth.floor(x), origin.getX() - REACH, origin.getX() + REACH);
            int bz = Mth.clamp(Mth.floor(z), origin.getZ() - REACH, origin.getZ() + REACH);
            return level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, bx, bz);
        }

        private void put(double x, double y, double z, BlockState state) {
            int bx = Mth.floor(x);
            int by = Mth.floor(y);
            int bz = Mth.floor(z);
            if (Math.abs(bx - origin.getX()) > REACH || Math.abs(bz - origin.getZ()) > REACH
                    || Math.abs(by - origin.getY()) > 24) {
                return;
            }
            cursor.set(bx, by, bz);
            BlockState current = level.getBlockState(cursor);
            if (!current.getFluidState().isEmpty()) {
                return;
            }
            if (state.isAir()) {
                // Only hollow out what the skull itself placed (eye sockets), never terrain.
                if (current.is(fossil.getBlock())) {
                    level.setBlock(cursor, state, 2);
                }
                return;
            }
            // Bones lie in the sand: they may replace surface sand/sediment/plants, never other stone.
            if (current.isAir() || current.canBeReplaced() || isSoftGround(current)) {
                placed |= level.setBlock(cursor, state, 2);
            }
        }

        private boolean isSoftGround(BlockState state) {
            var key = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
            return key.equals("huskland_sand") || key.equals("huskland_sediment") || key.equals("huskland_sandstone");
        }
    }
}
