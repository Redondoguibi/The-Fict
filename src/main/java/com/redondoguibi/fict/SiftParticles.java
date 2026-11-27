package com.redondoguibi.fict;

import java.util.List;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

final class SiftParticles {
    private static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, TheFict.MODID);
    static final DeferredHolder<ParticleType<?>, SimpleParticleType> PORTAL = particle("sift_portal_mist");
    static final DeferredHolder<ParticleType<?>, SimpleParticleType> ICHOR = particle("ichor_bubble");
    static final DeferredHolder<ParticleType<?>, SimpleParticleType> SINGER_WAVE = particle("singer_sound_wave");
    static final DeferredHolder<ParticleType<?>, SimpleParticleType> ICHOR_SPLASH = particle("ichor_splash");
    static final DeferredHolder<ParticleType<?>, SimpleParticleType> SOUL_FRAGMENT = particle("soul_fragment");
    static final DeferredHolder<ParticleType<?>, SimpleParticleType> ICHOR_DROP = particle("ichor_drop");
    static final DeferredHolder<ParticleType<?>, SimpleParticleType> SCULK_FLAKE = particle("sculk_flake");
    static final DeferredHolder<ParticleType<?>, SimpleParticleType> SPROUT_POLLEN = particle("sprout_pollen");
    static final DeferredHolder<ParticleType<?>, SimpleParticleType> FUSE_EMBER = particle("fuse_ember");
    static final DeferredHolder<ParticleType<?>, SimpleParticleType> FUSE_SOOT = particle("fuse_soot");
    static final DeferredHolder<ParticleType<?>, SimpleParticleType> SIFT_NOTE = particle("sift_note");
    static final DeferredHolder<ParticleType<?>, SimpleParticleType> DART_SPLINTER = particle("dart_splinter");
    static final DeferredHolder<ParticleType<?>, SimpleParticleType> ROTOR_CHIP = particle("rotor_chip");
    static final DeferredHolder<ParticleType<?>, SimpleParticleType> BLUE_BEAD = particle("blue_bead");
    static final DeferredHolder<ParticleType<?>, SimpleParticleType> BLUE_BUBBLE = particle("blue_bubble");
    static final DeferredHolder<ParticleType<?>, SimpleParticleType> BURR_HUSK = particle("burr_husk");
    // Soft glows built from MCD2's T_Glow (scripts/build_sift_atmosphere_sprites.py).
    // The ambient mote is tinted per biome by its colour option.
    static final DeferredHolder<ParticleType<?>, ParticleType<ColorParticleOption>> MOTE =
            PARTICLES.register("sift_mote", () -> new ParticleType<ColorParticleOption>(false) {
                @Override
                public MapCodec<ColorParticleOption> codec() {
                    return ColorParticleOption.codec(this);
                }

                @Override
                public StreamCodec<? super RegistryFriendlyByteBuf, ColorParticleOption> streamCodec() {
                    return ColorParticleOption.streamCodec(this);
                }
            });
    static final DeferredHolder<ParticleType<?>, SimpleParticleType> ICHOR_GLOW = particle("ichor_glow");
    static final List<DeferredHolder<ParticleType<?>, SimpleParticleType>> TRILLS = List.of(
            particle("trill_blue"), particle("trill_yellow"), particle("trill_purple"));

    private SiftParticles() {}

    private static DeferredHolder<ParticleType<?>, SimpleParticleType> particle(String id) {
        return PARTICLES.register(id, () -> new SimpleParticleType(false));
    }

    static void register(IEventBus bus) {
        PARTICLES.register(bus);
    }
}
