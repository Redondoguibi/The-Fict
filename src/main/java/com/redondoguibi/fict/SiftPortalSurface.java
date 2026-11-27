package com.redondoguibi.fict;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

final class SiftPortalSurface extends BlockEntity {
    private static final DeferredRegister<BlockEntityType<?>> TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, TheFict.MODID);
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SiftPortalSurface>> TYPE =
            TYPES.register("sift_portal_surface", () -> BlockEntityType.Builder
                    .of(SiftPortalSurface::new, SiftBlocks.PORTAL.get()).build(null));
    private int start;
    private int width = 1;
    private int height = 1;

    SiftPortalSurface(BlockPos pos, BlockState state) {
        super(TYPE.get(), pos, state);
    }

    static void register(IEventBus bus) {
        TYPES.register(bus);
    }

    void configure(SiftPortals.Gate gate) {
        start = gate.across().getAxisDirection() == Direction.AxisDirection.POSITIVE ? gate.left() : -gate.right();
        width = gate.right() - gate.left() + 1;
        height = gate.height();
        setChanged();
        var state = getBlockState();
        level.sendBlockUpdated(getBlockPos(), state, state, Block.UPDATE_CLIENTS);
    }

    boolean alongX() {
        return getBlockState().getValue(BlockStateProperties.HORIZONTAL_AXIS) == Direction.Axis.X;
    }

    int start() { return start; }
    int width() { return width; }
    int height() { return height; }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("start", start);
        tag.putInt("width", width);
        tag.putInt("height", height);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        start = Mth.clamp(tag.getInt("start"), -20, 0);
        width = Mth.clamp(tag.getInt("width"), 1, 20);
        height = Mth.clamp(tag.getInt("height"), 1, 7);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
