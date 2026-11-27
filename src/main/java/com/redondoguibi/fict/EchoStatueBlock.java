package com.redondoguibi.fict;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import java.util.EnumMap;
import java.util.Map;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

final class EchoStatueBlock extends BaseEntityBlock {
    private static final MapCodec<EchoStatueBlock> CODEC = simpleCodec(EchoStatueBlock::new);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, TheFict.MODID);
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StatueData>> TYPE =
            BLOCK_ENTITIES.register("echo_golem_statue",
                    () -> BlockEntityType.Builder.of(StatueData::new, SiftBlocks.STATUE.get()).build(null));

    EchoStatueBlock() {
        // noOcclusion: the shape is not a full cube, so neighbours must not cull their faces.
        this(Properties.ofFullCopy(Blocks.STONE).pushReaction(PushReaction.BLOCK).noOcclusion());
    }

    // ---------------------------------------------------------------- shape
    // Boxes in pixels around the deactivated Caretaker Golem mesh (echo_golem_statue__idle at the
    // species render scale), for a statue facing SOUTH: the model's front (+z) points the way
    // the block faces. Feet plate, legs, torso, the snout and the wide head, which overhangs
    // the block by 2 px on each side and reaches 26.5 px up.
    private static final double[][] BOXES = {
            {2, 0, 2, 14, 2, 15},
            {2, 2, 5.5, 14, 8, 11},
            {2, 8, 2, 14, 18, 15},
            {6, 10, 15, 10, 14, 17.5},
            {-2, 18, 1, 18, 26.5, 16},
    };
    private static final Map<Direction, VoxelShape> OUTLINES = new EnumMap<>(Direction.class);
    private static final Map<Direction, VoxelShape> COLLISIONS = new EnumMap<>(Direction.class);

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            VoxelShape outline = Shapes.empty();
            VoxelShape collision = Shapes.empty();
            for (double[] b : BOXES) {
                double[] r = rotate(b, facing);
                outline = Shapes.joinUnoptimized(outline, box(r[0], r[1], r[2], r[3], r[4], r[5]), BooleanOp.OR);
                // Collision stays inside the block column and at fence height (1.5 blocks).
                collision = Shapes.joinUnoptimized(collision, box(Math.max(0, r[0]), r[1], Math.max(0, r[2]),
                        Math.min(16, r[3]), Math.min(24, r[4]), Math.min(16, r[5])), BooleanOp.OR);
            }
            OUTLINES.put(facing, outline.optimize());
            COLLISIONS.put(facing, collision.optimize());
        }
    }

    /** Turns a SOUTH-facing box (x1 y1 z1 x2 y2 z2, pixels) to face the given way, as the renderer turns the mesh. */
    private static double[] rotate(double[] b, Direction facing) {
        return switch (facing) {
            case NORTH -> new double[]{16 - b[3], b[1], 16 - b[5], 16 - b[0], b[4], 16 - b[2]};
            case EAST -> new double[]{b[2], b[1], 16 - b[3], b[5], b[4], 16 - b[0]};
            case WEST -> new double[]{16 - b[5], b[1], b[0], 16 - b[2], b[4], b[3]};
            default -> b.clone();
        };
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return OUTLINES.get(state.getValue(BlockStateProperties.HORIZONTAL_FACING));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return COLLISIONS.get(state.getValue(BlockStateProperties.HORIZONTAL_FACING));
    }

    private EchoStatueBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
    }

    static void register(IEventBus bus) {
        BLOCK_ENTITIES.register(bus);
    }

    @Override
    protected MapCodec<EchoStatueBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StatueData(pos, state);
    }

    static InteractionResult extractSoul(SiftMob golem, Player player) {
        Level level = golem.level();
        if (player.isSpectator() || !golem.isAlive() || golem.isPassenger() || golem.isVehicle()) {
            return InteractionResult.PASS;
        }
        BlockPos pos = golem.blockPosition();
        if (!level.isEmptyBlock(pos) || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
                || !player.mayUseItemAt(pos, Direction.UP, new ItemStack(SiftBlocks.STATUE.get()))) {
            return InteractionResult.FAIL;
        }
        if (level instanceof ServerLevel server) {
            var state = SiftBlocks.STATUE.get().defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, golem.getDirection());
            if (!server.setBlockAndUpdate(pos, state) || !(server.getBlockEntity(pos) instanceof StatueData statue)) {
                return InteractionResult.FAIL;
            }
            statue.golem = golem.saveWithoutId(new CompoundTag());
            statue.setChanged();
            golem.discard();
            ItemStack soul = new ItemStack(SiftBlocks.SOUL_BLOCK.get());
            if (!player.addItem(soul)) {
                player.drop(soul, false);
            }
            server.playSound(null, pos, SiftSounds.get("ambient.soul_block_remove"), SoundSource.BLOCKS, 1, 1);
            SiftCombatEffects.soulTransfer(server, pos, false);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                               Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(SiftBlocks.SOUL_BLOCK.get().asItem())) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (player.isSpectator() || !player.mayUseItemAt(pos, hit.getDirection(), stack)) {
            return ItemInteractionResult.FAIL;
        }
        if (level instanceof ServerLevel server && server.getBlockEntity(pos) instanceof StatueData statue) {
            SiftMob golem = SiftEntities.type(SiftSpecies.ECHO_GOLEM).create(server);
            if (golem == null) {
                return ItemInteractionResult.FAIL;
            }
            if (statue.golem != null) {
                golem.load(statue.golem);
            }
            Vec3 feet = Vec3.atBottomCenterOf(pos);
            golem.moveTo(feet.x, feet.y, feet.z, state.getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot(), 0);
            golem.setDeltaMovement(Vec3.ZERO);
            // Ignore the statue itself in the collision check until it has been removed.
            if (!server.isEmptyBlock(pos.above()) || !server.removeBlock(pos, false)) {
                return ItemInteractionResult.FAIL;
            }
            if (!server.noCollision(golem) || !server.addFreshEntity(golem)) {
                server.setBlockAndUpdate(pos, state);
                if (server.getBlockEntity(pos) instanceof StatueData restored) {
                    restored.golem = statue.golem;
                    restored.setChanged();
                }
                return ItemInteractionResult.FAIL;
            }
            stack.consume(1, player);
            server.playSound(null, pos, SiftSounds.get("ambient.soul_block_restore"), SoundSource.BLOCKS, 1, 1);
            SiftCombatEffects.soulTransfer(server, pos, true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    static final class StatueData extends BlockEntity {
        private CompoundTag golem;

        StatueData(BlockPos pos, BlockState state) {
            super(TYPE.get(), pos, state);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            golem = tag.contains("Golem") ? tag.getCompound("Golem") : null;
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            if (golem != null) {
                tag.put("Golem", golem);
            }
        }
    }
}
