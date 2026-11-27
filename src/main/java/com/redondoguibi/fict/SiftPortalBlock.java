package com.redondoguibi.fict;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.level.pathfinder.PathType;

final class SiftPortalBlock extends BaseEntityBlock implements Portal {
    private static final MapCodec<SiftPortalBlock> CODEC = simpleCodec(SiftPortalBlock::new);
    static final EnumProperty<Surface> SURFACE = EnumProperty.create("surface", Surface.class);

    SiftPortalBlock() {
        this(Properties.of().noCollission().noOcclusion().noLootTable().strength(-1, 3600000)
                .lightLevel(state -> 12));
    }

    private SiftPortalBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X)
                .setValue(SURFACE, Surface.LEGACY));
    }

    enum Surface implements StringRepresentable {
        LEGACY("legacy"), FIELD("field"), CENTER("center");

        private final String name;

        Surface(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    @Override
    protected MapCodec<SiftPortalBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return state.getValue(SURFACE) == Surface.LEGACY ? RenderShape.MODEL : RenderShape.INVISIBLE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(SURFACE) == Surface.CENTER ? new SiftPortalSurface(pos, state) : null;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_AXIS, SURFACE);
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
        if (random.nextInt(12) == 0) {
            boolean alongX = state.getValue(BlockStateProperties.HORIZONTAL_AXIS) == Direction.Axis.X;
            double x = pos.getX() + (alongX ? random.nextDouble() : 0.5);
            double z = pos.getZ() + (alongX ? 0.5 : random.nextDouble());
            level.addParticle(SiftParticles.PORTAL.get(), x, pos.getY() + random.nextDouble(), z,
                    alongX ? 0 : (random.nextDouble() - 0.5) * 0.08, 0.025,
                    alongX ? (random.nextDouble() - 0.5) * 0.08 : 0);
        }
    }
}
