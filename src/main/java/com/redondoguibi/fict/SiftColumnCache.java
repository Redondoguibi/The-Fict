package com.redondoguibi.fict;

import java.util.Arrays;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Density function {@code thefict:column_cache}: remembers a 2D value for every
 * block column in a 32 x 32 window.
 *
 * <p>Vanilla {@code cache_2d} keeps only the last column. The noise filler walks
 * Z innermost, so that single entry misses on almost every block, and a
 * non-interpolated heightfield would rerun all of its noises per block. This cache
 * keeps the Sift relief exact per block (sheer, block-accurate cliffs) while its
 * noises run once per column.
 *
 * <p>Every {@code mapAll} (each NoiseChunk wires its own router) creates a new
 * instance, and a NoiseChunk is filled by one thread. The first thread to use an
 * instance owns its window. Any other thread computes without the cache. That only
 * happens on the router shared through {@code RandomState}, and it stays correct.
 */
final class SiftColumnCache implements DensityFunction {
    private static final int WINDOW_BITS = 5;
    private static final int MASK = (1 << WINDOW_BITS) - 1;
    private static final MapCodec<SiftColumnCache> DATA_CODEC = DensityFunction.HOLDER_HELPER_CODEC
            .fieldOf("argument").xmap(SiftColumnCache::new, cache -> cache.argument);
    private static final KeyDispatchDataCodec<SiftColumnCache> CODEC = KeyDispatchDataCodec.of(DATA_CODEC);
    private static final DeferredRegister<MapCodec<? extends DensityFunction>> TYPES =
            DeferredRegister.create(Registries.DENSITY_FUNCTION_TYPE, TheFict.MODID);

    private final DensityFunction argument;
    private volatile Thread owner;
    private long[] keys;
    private double[] values;

    private SiftColumnCache(DensityFunction argument) {
        this.argument = argument;
    }

    static void register(IEventBus bus) {
        TYPES.register("column_cache", () -> DATA_CODEC);
        TYPES.register(bus);
    }

    @Override
    public double compute(FunctionContext context) {
        Thread current = Thread.currentThread();
        if (owner != current && !claim(current)) {
            return argument.compute(context);
        }
        int x = context.blockX();
        int z = context.blockZ();
        int slot = (x & MASK) << WINDOW_BITS | (z & MASK);
        long key = (long) x << 32 | (z & 0xFFFFFFFFL);
        if (keys[slot] == key) {
            return values[slot];
        }
        double value = argument.compute(context);
        keys[slot] = key;
        values[slot] = value;
        return value;
    }

    private synchronized boolean claim(Thread current) {
        if (owner == null) {
            keys = new long[1 << (2 * WINDOW_BITS)];
            values = new double[keys.length];
            // x = Integer.MIN_VALUE, z = -1 is never generated, so it is a safe "empty" key.
            Arrays.fill(keys, Long.MIN_VALUE | 0xFFFFFFFFL);
            owner = current;
        }
        return owner == current;
    }

    @Override
    public void fillArray(double[] array, ContextProvider provider) {
        provider.fillAllDirectly(array, this);
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new SiftColumnCache(argument.mapAll(visitor)));
    }

    @Override
    public double minValue() {
        return argument.minValue();
    }

    @Override
    public double maxValue() {
        return argument.maxValue();
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
