package com.redondoguibi.fict;

import net.minecraft.client.particle.SoulParticle;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.Sheets;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import org.joml.Matrix4f;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.minecraft.client.renderer.FogRenderer;
import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import org.joml.Vector3f;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@Mod(value = TheFict.MODID, dist = Dist.CLIENT)
public class TheFictClient {
    public TheFictClient(IEventBus bus, ModContainer container) {
        // Mods > The Fict > Config edits config/thefict-common.toml and thefict-client.toml.
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        bus.addListener(TheFictClient::registerFluids);
        bus.addListener(SiftSickleClient::register);
        bus.addListener(TheFictClient::registerSky);
        bus.addListener(SiftEntityRenderers::register);
        bus.addListener(EchoStatueRenderer::register);
        bus.addListener(SiftPortalSurfaceRenderer::register);
        bus.addListener(EchoStatueRenderer::registerItem);
        bus.addListener(TheFictClient::registerParticles);
        // Sign sheet materials for our wood types (textures/entity/signs/<wood>.png).
        bus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(
                () -> SiftBlocks.WOOD_TYPES.forEach(Sheets::addWoodType)));
        SiftVfxRenderer.register();
        SiftAtmosphere.register();
        SiftMonarchBossbar.register();
        SiftProjectileVfx.register();
    }

    private static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(SiftParticles.PORTAL.get(), SoulParticle.EmissiveProvider::new);
        event.registerSpriteSet(SiftParticles.ICHOR.get(), SoulParticle.Provider::new);
        event.registerSpriteSet(SiftParticles.SINGER_WAVE.get(), SiftAttackParticle::wave);
        event.registerSpriteSet(SiftParticles.ICHOR_SPLASH.get(), SiftAttackParticle::splash);
        event.registerSpriteSet(SiftParticles.SOUL_FRAGMENT.get(), SiftSoulParticle::provider);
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
        event.registerSpriteSet(SiftParticles.MOTE.get(), SiftGlowParticle::mote);
        event.registerSpriteSet(SiftParticles.ICHOR_GLOW.get(), SiftGlowParticle::ichor);
        for (var trill : SiftParticles.TRILLS) {
            event.registerSpriteSet(trill.get(), SoulParticle.EmissiveProvider::new);
        }
    }

    private static void registerFluids(RegisterClientExtensionsEvent event) {
        event.registerFluidType(new IClientFluidTypeExtensions() {
            // Pale shimmer sprites, coloured per block by an iridescent world-space field.
            @Override
            public ResourceLocation getStillTexture() {
                return TheFict.id("block/ichor_shimmer_still");
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return TheFict.id("block/ichor_shimmer_flow");
            }

            @Override
            public int getTintColor() {
                return SiftIchorColor.DEFAULT;
            }

            @Override
            public int getTintColor(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
                return SiftIchorColor.at(pos);
            }

            // Inside ichor: a thick fog in the ichor's own iridescent colour at the camera.
            @Override
            public Vector3f modifyFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance,
                                           float darkenWorldAmount, Vector3f fluidFogColor) {
                int rgb = SiftIchorColor.at(camera.getBlockPosition());
                return new Vector3f((rgb >> 16 & 0xFF) / 255F * 0.55F, (rgb >> 8 & 0xFF) / 255F * 0.55F,
                        (rgb & 0xFF) / 255F * 0.6F);
            }

            @Override
            public void modifyFogRender(Camera camera, FogRenderer.FogMode mode, float renderDistance,
                                        float partialTick, float nearDistance, float farDistance, FogShape shape) {
                float far = (float) (double) SiftConfig.get(SiftConfig.ICHOR_FOG_DISTANCE);
                RenderSystem.setShaderFogStart(mode == FogRenderer.FogMode.FOG_SKY ? 0 : -1.5F);
                RenderSystem.setShaderFogEnd(far);
                RenderSystem.setShaderFogShape(FogShape.SPHERE);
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

                    @Override
                    public boolean renderSky(ClientLevel level, int ticks, float partialTick, Matrix4f modelViewMatrix,
                                             Camera camera, Matrix4f projectionMatrix, boolean isFoggy,
                                             Runnable setupFog) {
                        // No sun, moon or stars: the Sift sky is a lit gradient with aurora curtains.
                        return SiftSkyRenderer.render(level, ticks, partialTick, modelViewMatrix, camera);
                    }
                });
    }
}
