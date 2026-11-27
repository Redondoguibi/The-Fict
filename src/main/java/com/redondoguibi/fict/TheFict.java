package com.redondoguibi.fict;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(TheFict.MODID)
public class TheFict {
    public static final String MODID = "thefict";

    public TheFict(IEventBus modBus, ModContainer container) {
        SiftConfig.register(container);
        SiftWorldConfig.register(modBus);
        SiftBlocks.register(modBus);
        SiftColumnCache.register(modBus);
        SiftOutcropFeature.register(modBus);
        SiftSkeletonFeature.register(modBus);
        SiftHangingVinesDecorator.register(modBus);
        SiftLandmarkStructure.register(modBus);
        SiftMonarchNest.register(modBus);
        SiftEquipment.register(modBus);
        SiftFluids.register(modBus);
        SiftWaterMigration.register();
        SiftSounds.register(modBus);
        SiftParticles.register(modBus);
        modBus.addListener(SiftVisual::register);
        SiftEntities.register(modBus);
        SiftSproutGoal.register();
        EchoStatueBlock.register(modBus);
        SiftMonarchPerchBlock.register(modBus);
        SiftPortals.register();
        SiftPortalSurface.register(modBus);
        SiftMonarchEncounter.register();
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
