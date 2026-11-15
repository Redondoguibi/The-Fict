package com.redondoguibi.fict;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionResult;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

final class SiftMonarchEncounter {
    private SiftMonarchEncounter() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener(SiftMonarchEncounter::useFossil);
        NeoForge.EVENT_BUS.addListener(SiftMonarchEncounter::onReinforcementRemoved);
    }

    private static void useFossil(PlayerInteractEvent.RightClickBlock event) {
        var level = event.getLevel();
        var pos = event.getPos();
        if (level.dimension() != SiftPortals.SIFT || !event.getItemStack().is(SiftBlocks.SOUL_BLOCK.get().asItem())
                || !BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock())
                        .equals(TheFict.id("huskland_fossil"))
                || !level.getBiome(pos).is(TheFict.id("humbler_huskland"))) {
            return;
        }
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        event.setCanceled(true);
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        var player = event.getEntity();
        if (player.isSpectator() || !server.mayInteract(player, pos)) {
            return;
        }
        if (server.getDifficulty() == Difficulty.PEACEFUL) {
            player.displayClientMessage(Component.translatable("message.thefict.monarch.peaceful"), true);
            return;
        }
        if (!server.getEntitiesOfClass(SiftMonarch.class, player.getBoundingBox().inflate(80),
                monarch -> !monarch.isEcho() && monarch.isAlive()).isEmpty()) {
            player.displayClientMessage(Component.translatable("message.thefict.monarch.active"), true);
            return;
        }
        SiftMonarch monarch = SiftMonarch.create(server);
        if (monarch == null || !SiftMonarch.placeNearby(server, monarch, pos, 4, 9)
                || !server.addFreshEntity(monarch)) {
            player.displayClientMessage(Component.translatable("message.thefict.monarch.space"), true);
            return;
        }
        if (!player.getAbilities().instabuild) {
            event.getItemStack().shrink(1);
        }
        if (!player.getAbilities().invulnerable) {
            monarch.setTarget(player);
        }
        monarch.entrance();
    }

    private static void onReinforcementRemoved(EntityLeaveLevelEvent event) {
        if (!(event.getEntity() instanceof SiftMob mob)
                || mob.species() != SiftSpecies.STALKER && mob.species() != SiftSpecies.SCAVENGER
                || !(mob.level() instanceof ServerLevel server) || mob.getRemovalReason() == null
                || !mob.getRemovalReason().shouldDestroy()) {
            return;
        }
        var tag = mob.getPersistentData();
        if (tag.hasUUID("MonarchSummoner")
                && server.getEntity(tag.getUUID("MonarchSummoner")) instanceof SiftMonarch monarch) {
            monarch.forgetReinforcement(mob.getUUID());
        }
    }
}
