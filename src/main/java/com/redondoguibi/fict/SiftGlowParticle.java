package com.redondoguibi.fict;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/**
 * Soft, self-lit glow built from MCD2's T_Glow sprite.
 *
 * <p>{@link Kind#MOTE} is the slow, twinkling speck of golden light that drifts
 * just above Sift ground in MCD2 gameplay. {@link Kind#ICHOR} rises from Ichor
 * surfaces in the fluid's own colours.
 */
final class SiftGlowParticle extends TextureSheetParticle {
    enum Kind { MOTE, ICHOR }

    private final Kind kind;
    private final float phase;
    private final float twinkle;
    private final float sway;
    private final float baseSize;
    private final float peakAlpha;

    private SiftGlowParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz,
                             SpriteSet sprites, Kind kind, float red, float green, float blue) {
        super(level, x, y, z);
        this.kind = kind;
        pickSprite(sprites);
        setColor(red, green, blue);
        phase = random.nextFloat() * Mth.TWO_PI;
        hasPhysics = false;
        gravity = 0;
        if (kind == Kind.MOTE) {
            lifetime = 110 + random.nextInt(90);
            baseSize = 0.06F + random.nextFloat() * 0.07F;
            twinkle = 0.05F + random.nextFloat() * 0.07F;
            sway = 0.0012F + random.nextFloat() * 0.0012F;
            peakAlpha = 0.8F + random.nextFloat() * 0.2F;
            friction = 0.96F;
            xd = (random.nextDouble() - 0.5) * 0.008;
            yd = (random.nextDouble() - 0.3) * 0.004;
            zd = (random.nextDouble() - 0.5) * 0.008;
        } else {
            lifetime = 26 + random.nextInt(22);
            baseSize = 0.09F + random.nextFloat() * 0.09F;
            twinkle = 0.18F;
            sway = 0.0008F;
            peakAlpha = 0.8F;
            friction = 0.94F;
            xd = vx + (random.nextDouble() - 0.5) * 0.004;
            yd = vy + 0.012 + random.nextDouble() * 0.01;
            zd = vz + (random.nextDouble() - 0.5) * 0.004;
        }
        quadSize = baseSize;
        setAlpha(0);
    }

    static ParticleProvider<ColorParticleOption> mote(SpriteSet sprites) {
        return (option, level, x, y, z, vx, vy, vz) -> new SiftGlowParticle(level, x, y, z, vx, vy, vz,
                sprites, Kind.MOTE, option.getRed(), option.getGreen(), option.getBlue());
    }

    static ParticleProvider<SimpleParticleType> ichor(SpriteSet sprites) {
        // Ichor surface colour (ichor_still.png frames average #6D89D5), lifted toward its pink highlights.
        return (type, level, x, y, z, vx, vy, vz) -> new SiftGlowParticle(level, x, y, z, vx, vy, vz,
                sprites, Kind.ICHOR, 0.78F, 0.66F, 1.0F);
    }

    @Override
    public void tick() {
        super.tick();
        if (removed) {
            return;
        }
        float t = phase + age * 0.07F;
        xd += Mth.sin(t) * sway;
        zd += Mth.cos(t * 0.83F) * sway;
        float progress = (float) age / lifetime;
        float fadeIn = Mth.clamp(progress / (kind == Kind.MOTE ? 0.18F : 0.1F), 0, 1);
        float fadeOut = Mth.clamp((1 - progress) / 0.35F, 0, 1);
        float flicker = 0.72F + 0.28F * Mth.sin(phase + age * twinkle * 2.2F);
        setAlpha(peakAlpha * fadeIn * fadeOut * flicker);
    }

    @Override
    public float getQuadSize(float partialTick) {
        float breathe = 1 + 0.18F * Mth.sin(phase + (age + partialTick) * twinkle);
        return baseSize * breathe;
    }

    @Override
    public int getLightColor(float partialTick) {
        return LightTexture.FULL_BRIGHT;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
