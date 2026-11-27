package com.redondoguibi.fict;

import net.neoforged.neoforge.client.event.EntityRenderersEvent;

final class SiftEntityRenderers {
    private SiftEntityRenderers() {}

    static void register(EntityRenderersEvent.RegisterRenderers event) {
        // Every species renders its authentic MCD2 mesh; only projectiles still use GeckoLib.
        for (SiftSpecies species : SiftSpecies.values()) {
            event.registerEntityRenderer(SiftEntities.type(species),
                    context -> new Mcd2ExactMeshRenderer(context, species));
        }
        event.registerEntityRenderer(SiftEntities.SPIT.get(), SiftProjectileRenderer::new);
        event.registerEntityRenderer(SiftEntities.SICKLE_ARC.get(), SiftSickleClient.ArcRenderer::new);
        event.registerEntityRenderer(SiftEntities.MONARCH_SHARD.get(), Mcd2ExactMeshRenderer.ShardRenderer::new);
    }
}
