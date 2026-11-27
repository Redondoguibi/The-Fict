package com.redondoguibi.fict;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

/**
 * Iridescent Ichor colour field.
 *
 * <p>In MCD2 (Humbler Huskland pools, the Monarch arena) Ichor is an oil-slick
 * liquid: patches of pink, violet, blue, teal and green that span several blocks.
 * A fluid sprite repeats on every block, so the sprite only carries a pale
 * shimmer, and this smooth world-space field picks each block's colour.
 */
final class SiftIchorColor {
    private static final int[] PALETTE = {
            0xFF6FCF, // pink
            0xA57BFF, // violet
            0x4F9DFF, // blue
            0x35E0CF, // teal
            0x62E39B, // green
            0xF1EBC6  // pale cream highlight
    };
    static final int DEFAULT = 0xFFB59CFF;

    private SiftIchorColor() {}

    static int at(BlockPos pos) {
        double field = noise(pos.getX() / 7.0, pos.getZ() / 7.0) * 0.7
                + noise(pos.getX() / 2.7 + 31.7, pos.getZ() / 2.7 - 11.3) * 0.3
                + pos.getY() * 0.013;
        double t = Mth.frac(field * 1.6) * PALETTE.length;
        int index = (int) t;
        int from = PALETTE[index % PALETTE.length];
        int to = PALETTE[(index + 1) % PALETTE.length];
        float blend = (float) (t - index);
        blend = blend * blend * (3 - 2 * blend);
        return 0xFF000000 | lerp(from >> 16, to >> 16, blend) << 16
                | lerp(from >> 8, to >> 8, blend) << 8 | lerp(from, to, blend);
    }

    private static int lerp(int a, int b, float t) {
        return Mth.clamp(Math.round(Mth.lerp(t, a & 0xFF, b & 0xFF)), 0, 255);
    }

    /** Smooth 2D value noise in [0, 1). */
    private static double noise(double x, double z) {
        int x0 = Mth.floor(x);
        int z0 = Mth.floor(z);
        double fx = x - x0;
        double fz = z - z0;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        double a = Mth.lerp(fx, hash(x0, z0), hash(x0 + 1, z0));
        double b = Mth.lerp(fx, hash(x0, z0 + 1), hash(x0 + 1, z0 + 1));
        return Mth.lerp(fz, a, b);
    }

    private static double hash(int x, int z) {
        long h = x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 29;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 32;
        return (h & 0xFFFFFF) / (double) 0x1000000;
    }
}
