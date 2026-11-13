package com.redondoguibi.fict;

import net.minecraft.client.particle.SoulParticle;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@Mod(value = TheFict.MODID, dist = Dist.CLIENT)
public class TheFictClient {
    public TheFictClient(IEventBus bus) {
        bus.addListener(TheFictClient::registerFluids);
        bus.addListener(SiftSickleClient::register);
        bus.addListener(TheFictClient::registerSky);
        bus.addListener(SiftEntityRenderers::register);
        bus.addListener(EchoStatueRenderer::register);
        bus.addListener(EchoStatueRenderer::registerItem);
        bus.addListener(TheFictClient::registerParticles);
        SiftVfxRenderer.register();
        SiftProjectileVfx.register();
    }

    private static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(SiftParticles.PORTAL.get(), SoulParticle.EmissiveProvider::new);
        event.registerSpriteSet(SiftParticles.ICHOR.get(), SoulParticle.Provider::new);
        event.registerSpriteSet(SiftParticles.SINGER_WAVE.get(), SiftAttackParticle::wave);
        event.registerSpriteSet(SiftParticles.ICHOR_SPLASH.get(), SiftAttackParticle::splash);
        event.registerSpriteSet(SiftParticles.SOUL_FRAGMENT.get(), SoulParticle.EmissiveProvider::new);
        event.registerSpriteSet(SiftParticles.ICHOR_DROP.get(), SiftCombatParticle.Material.ICHOR::provider);
        event.registerSpriteSet(SiftParticles.SCULK_FLAKE.get(), SiftCombatParticle.Material.SCULK::provider);
        event.registerSpriteSet(SiftParticles.SPROUT_POLLEN.get(), SiftCombatParticle.Material.POLLEN::provider);
        event.registerSpriteSet(SiftParticles.FUSE_EMBER.get(), SiftCombatParticle.Material.EMBER::provider);
        event.registerSpriteSet(SiftParticles.FUSE_SOOT.get(), SiftCombatParticle.Material.SOOT::provider);
        event.registerSpriteSet(SiftParticles.SIFT_NOTE.get(), SoulParticle.EmissiveProvider::new);
        event.registerSpriteSet(SiftParticles.DART_SPLINTER.get(), SiftCombatParticle.Material.DART::provider);
        event.registerSpriteSet(SiftParticles.ROTOR_CHIP.get(), SiftCombatParticle.Material.ROTOR::provider);
        event.registerSpriteSet(SiftParticles.BLUE_BEAD.get(), SiftCombatParticle.Material.BEAD::provider);
        event.registerSpriteSet(SiftParticles.BLUE_BUBBLE.get(), SiftCombatParticle.Material.BUBBLE::provider);
        event.registerSpriteSet(SiftParticles.BURR_HUSK.get(), SiftCombatParticle.Material.HUSK::provider);
        for (var trill : SiftParticles.TRILLS) {
            event.registerSpriteSet(trill.get(), SoulParticle.EmissiveProvider::new);
        }
    }

    private static void registerFluids(RegisterClientExtensionsEvent event) {
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return TheFict.id("block/ichor_still");
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return TheFict.id("block/ichor_flow");
            }
        }, SiftFluids.ICHOR_TYPE.get());
    }

    private static void registerSky(RegisterDimensionSpecialEffectsEvent event) {
        event.register(TheFict.id("the_sift"),
                new DimensionSpecialEffects(Float.NaN, false, DimensionSpecialEffects.SkyType.NORMAL, false, false) {
                    @Override
                    public Vec3 getBrightnessDependentFogColor(Vec3 fogColor, float brightness) {
                        return fogColor;
                    }

                    @Override
                    public boolean isFoggyAt(int x, int z) {
                        return false;
                    }

                    @Override
                    public float[] getSunriseColor(float time, float partialTick) {
                        return null;
                    }
                });
    }
}
