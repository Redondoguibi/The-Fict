package com.redondoguibi.fict;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.SimpleParticleType;

final class SiftAttackParticle extends TextureSheetParticle {
    private final SpriteSet sprites;
    private final boolean wave;

    private SiftAttackParticle(ClientLevel level, double x, double y, double z,
                               double vx, double vy, double vz, SpriteSet sprites, boolean wave) {
        super(level, x, y, z);
        this.sprites = sprites;
        this.wave = wave;
        xd = vx;
        yd = vy;
        zd = vz;
        hasPhysics = false;
        friction = wave ? 0.90F : 0.87F;
        gravity = wave ? 0 : 0.15F;
        lifetime = wave ? 15 : 15 + random.nextInt(5);
        quadSize = wave ? 0.46F : 0.17F + random.nextFloat() * 0.08F;
        setSpriteFromAge(sprites);
    }

    static ParticleProvider<SimpleParticleType> wave(SpriteSet sprites) {
        return (type, level, x, y, z, vx, vy, vz) ->
                new SiftAttackParticle(level, x, y, z, vx, vy, vz, sprites, true);
    }

    static ParticleProvider<SimpleParticleType> splash(SpriteSet sprites) {
        return (type, level, x, y, z, vx, vy, vz) ->
                new SiftAttackParticle(level, x, y, z, vx, vy, vz, sprites, false);
    }

    @Override
    public void tick() {
        super.tick();
        setSpriteFromAge(sprites);
        setAlpha(Math.clamp((lifetime - age) / (wave ? 10F : 6F), 0, 1));
    }

    @Override
    public float getQuadSize(float partialTick) {
        return wave ? quadSize * (0.8F + 2.2F * (age + partialTick) / lifetime) : quadSize;
    }

    @Override
    public int getLightColor(float partialTick) {
        return wave ? LightTexture.FULL_BRIGHT : super.getLightColor(partialTick);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
