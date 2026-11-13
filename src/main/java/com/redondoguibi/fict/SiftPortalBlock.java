package com.redondoguibi.fict;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.level.pathfinder.PathType;

final class SiftPortalBlock extends Block implements Portal {
    SiftPortalBlock() {
        super(Properties.of().noCollission().noOcclusion().noLootTable().strength(-1, 3600000)
                .lightLevel(state -> 12));
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_AXIS);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!level.isClientSide() && entity.canUsePortal(false)) {
            entity.setAsInsidePortal(this, pos);
        }
    }

    @Override
    public DimensionTransition getPortalDestination(ServerLevel level, Entity entity, BlockPos pos) {
        return SiftPortals.destination(level, entity, pos);
    }

    @Override
    public PathType getBlockPathType(BlockState state, BlockGetter level, BlockPos pos, Mob mob) {
        return mob instanceof SiftMob ? PathType.BLOCKED : null;
    }

    @Override
    public PathType getAdjacentBlockPathType(BlockState state, BlockGetter level, BlockPos pos, Mob mob, PathType original) {
        return mob instanceof SiftMob siftMob && siftMob.species() != SiftSpecies.SINGER
                && siftMob.species() != SiftSpecies.ECHO_GOLEM ? PathType.DANGER_OTHER : null;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(5) == 0) {
            boolean alongX = state.getValue(BlockStateProperties.HORIZONTAL_AXIS) == Direction.Axis.X;
            double x = pos.getX() + (alongX ? random.nextDouble() : 0.5);
            double z = pos.getZ() + (alongX ? 0.5 : random.nextDouble());
            level.addParticle(SiftParticles.PORTAL.get(), x, pos.getY() + random.nextDouble(), z, 0, 0.03, 0);
        }
        if (random.nextInt(1800) == 0) {
            level.playLocalSound(pos, SiftSounds.get("ambient.portal_hum"), net.minecraft.sounds.SoundSource.BLOCKS,
                    0.45F, 1, false);
        }
    }
}
