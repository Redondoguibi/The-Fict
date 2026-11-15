package com.redondoguibi.fict;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/**
 * A drifting, breathing soul wisp. Sprite deformation is authored in
 * soul_wisp_* frames; this class adds unique motion to each instance.
 */
final class SiftSoulParticle extends TextureSheetParticle {
    private final SpriteSet sprites;
    private final float phase;
    private final float sway;
    private final float swaySpeed;
    private final float rollSpeed;
    private final float size;

    private SiftSoulParticle(ClientLevel level, double x, double y, double z,
                             double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z);
        this.sprites = sprites;
        this.phase = random.nextFloat() * Mth.TWO_PI;
        this.sway = 0.00045F + random.nextFloat() * 0.00065F;
        this.swaySpeed = 0.095F + random.nextFloat() * 0.065F;
        this.rollSpeed = (random.nextFloat() - 0.5F) * 0.009F;
        this.size = 0.38F + random.nextFloat() * 0.17F;
        this.xd = vx * 0.60 + (random.nextDouble() - 0.5) * 0.009;
        this.yd = vy * 0.50 + 0.012 + random.nextDouble() * 0.015;
        this.zd = vz * 0.60 + (random.nextDouble() - 0.5) * 0.009;
        this.hasPhysics = false;
        this.gravity = 0;
        this.friction = 0.955F;
        this.lifetime = 30 + random.nextInt(19);
        this.quadSize = size;
        this.roll = this.oRoll = (random.nextFloat() - 0.5F) * 0.09F;
        setSpriteFromAge(sprites);
        setAlpha(0);
    }

    static ParticleProvider<SimpleParticleType> provider(SpriteSet sprites) {
        return (type, level, x, y, z, vx, vy, vz) ->
                new SiftSoulParticle(level, x, y, z, vx, vy, vz, sprites);
    }

    @Override
    public void tick() {
        super.tick();
        if (removed) {
            return;
        }

        // A small continuously varying sideways force, not a fixed zig-zag.
        float t = phase + age * swaySpeed;
        xd += Math.sin(t) * sway;
        zd += Math.cos(t * 0.77F + phase) * sway;
        yd += (0.018 - yd) * 0.020;
        oRoll = roll;
        roll += rollSpeed * (0.4F + 0.6F * Mth.sin(t));
        setSpriteFromAge(sprites);

        float progress = (float) age / lifetime;
        float arrive = Mth.clamp(progress / 0.14F, 0, 1);
        float depart = Mth.clamp((1 - progress) / 0.32F, 0, 1);
        setAlpha(0.83F * arrive * arrive * depart * depart);
    }

    @Override
    public float getQuadSize(float partialTick) {
        float progress = Mth.clamp((age + partialTick) / lifetime, 0, 1);
        float appear = Mth.clamp(progress * 7, 0, 1);
        float disappear = Mth.clamp((1 - progress) * 4, 0, 1);
        float breathe = 1 + 0.035F * Mth.sin(phase + (age + partialTick) * 0.16F);
        return size * (0.70F + 0.30F * appear) * (0.72F + 0.28F * disappear) * breathe;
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
