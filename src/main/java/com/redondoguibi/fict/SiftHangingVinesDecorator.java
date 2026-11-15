package com.redondoguibi.fict;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

final class SiftHangingVinesDecorator extends TreeDecorator {
    private static final MapCodec<SiftHangingVinesDecorator> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BlockState.CODEC.fieldOf("state").forGetter(decorator -> decorator.state),
            Codec.floatRange(0, 1).fieldOf("probability").forGetter(decorator -> decorator.probability),
            Codec.intRange(2, 8).fieldOf("max_length").forGetter(decorator -> decorator.maxLength)
    ).apply(instance, SiftHangingVinesDecorator::new));
    private static final DeferredRegister<TreeDecoratorType<?>> TYPES =
            DeferredRegister.create(Registries.TREE_DECORATOR_TYPE, TheFict.MODID);
    private static final DeferredHolder<TreeDecoratorType<?>, TreeDecoratorType<SiftHangingVinesDecorator>> TYPE =
            TYPES.register("hanging_vines", () -> new TreeDecoratorType<>(CODEC));

    private final BlockState state;
    private final float probability;
    private final int maxLength;

    private SiftHangingVinesDecorator(BlockState state, float probability, int maxLength) {
        this.state = state;
        this.probability = probability;
        this.maxLength = maxLength;
    }

    static void register(IEventBus bus) {
        TYPES.register(bus);
    }

    @Override
    protected TreeDecoratorType<?> type() {
        return TYPE.get();
    }

    @Override
    public void place(Context context) {
        var random = context.random();
        List<BlockPos> roots = new ArrayList<>();
        for (BlockPos leaf : Util.shuffledCopy(context.leaves(), random)) {
            BlockPos tip = leaf.below();
            if (random.nextFloat() >= probability || !context.isAir(tip) || !context.isAir(tip.below())) {
                continue;
            }
            if (roots.stream().anyMatch(root -> Math.abs(root.getX() - tip.getX()) <= 1
                    && Math.abs(root.getZ() - tip.getZ()) <= 1)) {
                continue;
            }
            roots.add(tip);
            int length = random.nextIntBetweenInclusive(2, maxLength);
            for (int depth = 0; depth < length; depth++) {
                BlockPos segment = tip.below(depth);
                if (!context.isAir(segment)) {
                    break;
                }
                context.setBlock(segment, state);
            }
        }
    }
}
