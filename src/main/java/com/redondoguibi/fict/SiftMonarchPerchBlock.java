package com.redondoguibi.fict;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

final class SiftMonarchPerchBlock extends BaseEntityBlock {
    private static final MapCodec<SiftMonarchPerchBlock> CODEC = simpleCodec(SiftMonarchPerchBlock::new);
    private static final DeferredRegister<BlockEntityType<?>> TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, TheFict.MODID);
    private static final DeferredHolder<BlockEntityType<?>, BlockEntityType<Perch>> TYPE =
            TYPES.register("monarch_perch", () -> BlockEntityType.Builder
                    .of(Perch::new, SiftBlocks.MONARCH_PERCH.get()).build(null));

    SiftMonarchPerchBlock() {
        this(Properties.ofFullCopy(Blocks.STONE).strength(5).noLootTable().pushReaction(PushReaction.BLOCK));
    }

    private SiftMonarchPerchBlock(Properties properties) {
        super(properties);
    }

    static void register(IEventBus bus) {
        TYPES.register(bus);
    }

    @Override
    protected MapCodec<SiftMonarchPerchBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Perch(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level instanceof ServerLevel
                ? createTickerHelper(type, TYPE.get(), SiftMonarchPerchBlock::checkForPlayer) : null;
    }

    private static void checkForPlayer(Level level, BlockPos pos, BlockState state, Perch perch) {
        if (!(level instanceof ServerLevel server) || server.dimension() != SiftPortals.SIFT
                || server.getDifficulty() == Difficulty.PEACEFUL || server.getGameTime() % 20 != 0) {
            return;
        }
        Vec3 center = Vec3.atBottomCenterOf(pos.above());
        var player = level.getNearestPlayer(center.x, center.y, center.z, 12.0,
                entity -> entity instanceof Player candidate && candidate.isAlive()
                        && !candidate.isSpectator() && !candidate.getAbilities().invulnerable
                        && Math.abs(candidate.getY() - center.y) <= 3);
        if (player == null
                || level.clip(new ClipContext(player.getEyePosition(), center.add(0, 2.5, 0),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() != HitResult.Type.MISS) {
            return;
        }
        SiftMonarch monarch = SiftMonarch.create(server);
        if (monarch == null) {
            return;
        }
        monarch.moveTo(center.x, center.y, center.z, 0, 0);
        if (server.noCollision(monarch, monarch.getBoundingBox()) && server.isUnobstructed(monarch)
                && !server.containsAnyLiquid(monarch.getBoundingBox()) && server.addFreshEntity(monarch)) {
            server.setBlock(pos, BuiltInRegistries.BLOCK.get(TheFict.id("huskland_blue_stone"))
                    .defaultBlockState(), Block.UPDATE_CLIENTS);
            monarch.setTarget(player);
            monarch.entrance();
        }
    }

    private static final class Perch extends BlockEntity {
        private Perch(BlockPos pos, BlockState state) {
            super(TYPE.get(), pos, state);
        }
    }
}
