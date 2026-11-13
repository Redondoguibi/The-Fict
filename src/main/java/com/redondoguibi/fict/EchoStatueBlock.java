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
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

final class EchoStatueBlock extends BaseEntityBlock {
    private static final MapCodec<EchoStatueBlock> CODEC = simpleCodec(EchoStatueBlock::new);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, TheFict.MODID);
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StatueData>> TYPE =
            BLOCK_ENTITIES.register("echo_golem_statue",
                    () -> BlockEntityType.Builder.of(StatueData::new, SiftBlocks.STATUE.get()).build(null));

    EchoStatueBlock() {
        this(Properties.ofFullCopy(Blocks.STONE).pushReaction(PushReaction.BLOCK));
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

    static final class StatueData extends BlockEntity implements GeoBlockEntity {
        private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
        private CompoundTag golem;

        StatueData(BlockPos pos, BlockState state) {
            super(TYPE.get(), pos, state);
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return animationCache;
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
