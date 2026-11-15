package com.redondoguibi.fict;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;

final class SiftPlantBlock extends BushBlock {
    private static final MapCodec<SiftPlantBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            propertiesCodec(),
            Codec.BOOL.optionalFieldOf("hangs_from_leaves", false).forGetter((SiftPlantBlock block) -> block.hangsFromLeaves)
    ).apply(instance, SiftPlantBlock::new));
    private final boolean hangsFromLeaves;

    SiftPlantBlock() {
        this(false);
    }

    SiftPlantBlock(boolean hangsFromLeaves) {
        this(Properties.ofFullCopy(Blocks.SHORT_GRASS), hangsFromLeaves);
    }

    private SiftPlantBlock(Properties properties, boolean hangsFromLeaves) {
        super(properties);
        this.hangsFromLeaves = hangsFromLeaves;
    }

    @Override
    protected MapCodec<SiftPlantBlock> codec() {
        return CODEC;
    }

    @Override
    protected boolean mayPlaceOn(BlockState ground, BlockGetter level, BlockPos pos) {
        return ground.isFaceSturdy(level, pos, Direction.UP);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (hangsFromLeaves) {
            var above = level.getBlockState(pos.above());
            if (above.is(BlockTags.LEAVES) || above.is(this)) {
                return true;
            }
        }
        return super.canSurvive(state, level, pos);
    }
}
