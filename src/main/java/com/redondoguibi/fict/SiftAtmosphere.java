package com.redondoguibi.fict;

import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FogType;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client-side air of The Sift: floating specks of light and distance haze.
 *
 * <p>The MCD2 Sift is never empty air. Small golden lights drift just above the
 * ground, and
 * distant terraces fade into a coloured haze (SIFT_PORTAL_REFERENCE.webp,
 * lullaby_hills_reference.webp). Both effects are visual only. They respect the
 * player's particle setting and do not touch lighting.
 */
final class SiftAtmosphere {
    private static final ResourceKey<Biome> HUSKLAND = ResourceKey.create(
            net.minecraft.core.registries.Registries.BIOME, TheFict.id("humbler_huskland"));
    private static final ResourceKey<Biome> LULLABY = ResourceKey.create(
            net.minecraft.core.registries.Registries.BIOME, TheFict.id("lullaby_hills"));
    private static final int RADIUS = 18;

    private SiftAtmosphere() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener(SiftAtmosphere::spawnMotes);
        NeoForge.EVENT_BUS.addListener(SiftAtmosphere::haze);
    }

    private static boolean inSift(ClientLevel level) {
        return level != null && level.dimension() == SiftPortals.SIFT;
    }

    private static void spawnMotes(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (!inSift(level) || minecraft.isPaused() || minecraft.player == null
                || !SiftConfig.get(SiftConfig.AMBIENT_MOTES)) {
            return;
        }
        ParticleStatus status = minecraft.options.particles().get();
        int attempts = status == ParticleStatus.ALL ? 5 : status == ParticleStatus.DECREASED ? 2 : 0;
        RandomSource random = level.random;
        BlockPos origin = minecraft.player.blockPosition();
        for (int i = 0; i < attempts; i++) {
            int x = origin.getX() + random.nextInt(RADIUS * 2 + 1) - RADIUS;
            int z = origin.getZ() + random.nextInt(RADIUS * 2 + 1) - RADIUS;
            // MOTION_BLOCKING is one of the heightmaps the server sends to clients.
            int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
            if (Math.abs(ground - origin.getY()) > 12) {
                continue;
            }
            double y = ground + 0.2 + random.nextDouble() * random.nextDouble() * 3.2;
            if (!level.getFluidState(BlockPos.containing(x, y, z)).isEmpty()) {
                continue;
            }
            int color = moteColor(level, BlockPos.containing(x, y, z));
            level.addParticle(ColorParticleOption.create(SiftParticles.MOTE.get(), color),
                    x + random.nextDouble(), y, z + random.nextDouble(), 0, 0, 0);
        }
    }

    /** Golden specks everywhere (MCD2 captures 1 and 4); Lullaby adds a few teal ones. */
    private static int moteColor(ClientLevel level, BlockPos pos) {
        int roll = level.random.nextInt(6);
        if (roll == 0 && level.getBiome(pos).is(LULLABY)) {
            return 0xFF8FF0E0;
        }
        return roll < 2 ? 0xFFFFF2A8 : 0xFFFFCF4A;
    }

    /**
     * Sky panes: three RGB colours, then intensity. From the MCD2 gameplay captures:
     * the Meadow is turquoise/white with a pink haze; Lullaby Hills has teal and
     * coral squares over slate; Huskland is the same idea, less saturated and with
     * a warmer peach in place of the coral.
     */
    static float[] skyPanes(ClientLevel level, BlockPos pos) {
        if (level != null && pos != null) {
            var biome = level.getBiome(pos);
            if (biome.is(LULLABY)) {
                return new float[]{0.42F, 0.86F, 0.84F, 0.95F, 0.52F, 0.58F, 0.70F, 0.95F, 0.95F, 0.30F};
            }
            if (biome.is(HUSKLAND)) {
                return new float[]{0.52F, 0.74F, 0.72F, 0.92F, 0.70F, 0.56F, 0.80F, 0.84F, 0.82F, 0.22F};
            }
        }
        return new float[]{0.55F, 0.92F, 0.92F, 0.95F, 0.68F, 0.80F, 0.85F, 0.98F, 0.98F, 0.24F};
    }

    /** Pulls terrain fog in from the far edge so distant terraces sit in haze. */
    private static void haze(ViewportEvent.RenderFog event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!inSift(minecraft.level) || event.getMode() != FogRenderer.FogMode.FOG_TERRAIN
                || event.getType() != FogType.NONE) {
            return;
        }
        float far = event.getFarPlaneDistance();
        event.setNearPlaneDistance(far * 0.5F);
        event.setFarPlaneDistance(far);
        event.setCanceled(true);
    }
}
