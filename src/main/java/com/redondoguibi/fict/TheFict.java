package com.redondoguibi.fict;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(TheFict.MODID)
public class TheFict {
    public static final String MODID = "thefict";

    public TheFict(IEventBus modBus) {
        SiftBlocks.register(modBus);
        SiftOutcropFeature.register(modBus);
        SiftHangingVinesDecorator.register(modBus);
        SiftLandmarkStructure.register(modBus);
        SiftEquipment.register(modBus);
        SiftFluids.register(modBus);
        SiftSounds.register(modBus);
        SiftParticles.register(modBus);
        modBus.addListener(SiftVisual::register);
        SiftEntities.register(modBus);
        EchoStatueBlock.register(modBus);
        SiftPortals.register();
        SiftMonarchEncounter.register();
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
