package com.redondoguibi.fict;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkDataEvent;

final class SiftWaterMigration {
    private static final String MIGRATED = "thefict:ichor_springs";

    private SiftWaterMigration() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener(SiftWaterMigration::load);
        NeoForge.EVENT_BUS.addListener(SiftWaterMigration::save);
    }

    private static void load(ChunkDataEvent.Load event) {
        if (!(event.getChunk() instanceof LevelChunk chunk)
                || !(event.getLevel() instanceof ServerLevel level) || level.dimension() != SiftPortals.SIFT
                || event.getData().getBoolean(MIGRATED)) {
            return;
        }
        var ichor = SiftFluids.ICHOR.get().defaultFluidState().createLegacyBlock();
        boolean changed = false;
        // Disk loading can run off the server thread. Only touch the sections
        // owned by this chunk, before water and ichor can update their neighbors.
        for (var section : chunk.getSections()) {
            if (!section.maybeHas(state -> state.is(Blocks.WATER))) {
                continue;
            }
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        var state = section.getBlockState(x, y, z);
                        if (state.is(Blocks.WATER)) {
                            section.setBlockState(x, y, z, ichor.setValue(LiquidBlock.LEVEL,
                                    state.getValue(LiquidBlock.LEVEL)));
                            changed = true;
                        }
                    }
                }
            }
        }
        if (changed) {
            chunk.setUnsaved(true);
            chunk.setLightCorrect(false);
        }
    }

    private static void save(ChunkDataEvent.Save event) {
        if (event.getChunk() instanceof LevelChunk && event.getLevel() instanceof ServerLevel level
                && level.dimension() == SiftPortals.SIFT) {
            event.getData().putBoolean(MIGRATED, true);
        }
    }
}
