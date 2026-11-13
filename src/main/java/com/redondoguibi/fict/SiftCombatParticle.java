package com.redondoguibi.fict;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

final class SiftCombatParticle extends TextureSheetParticle {
    enum Material {
        ICHOR(14, 0.17F, 0.68F, 0.91F, true, false),
        SCULK(12, 0.12F, 0.35F, 0.90F, true, true),
        POLLEN(19, 0.12F, -0.04F, 0.93F, false, true),
        EMBER(16, 0.13F, 0.30F, 0.92F, true, true),
        SOOT(23, 0.30F, -0.07F, 0.92F, false, false),
        DART(5, 0.16F, 0.17F, 0.82F, false, true),
        ROTOR(9, 0.15F, 0.21F, 0.88F, false, true),
        BEAD(15, 0.21F, 0.53F, 0.90F, true, false),
        BUBBLE(10, 0.15F, -0.15F, 0.89F, false, false),
        HUSK(16, 0.16F, 0.34F, 0.90F, true, false);

        private final int lifetime;
        private final float size;
        private final float gravity;
        private final float friction;
        private final boolean collides;
        private final boolean glows;

        Material(int lifetime, float size, float gravity, float friction, boolean collides, boolean glows) {
            this.lifetime = lifetime;
            this.size = size;
            this.gravity = gravity;
            this.friction = friction;
            this.collides = collides;
            this.glows = glows;
        }

        ParticleProvider<SimpleParticleType> provider(SpriteSet sprites) {
            return (type, level, x, y, z, vx, vy, vz) ->
                    new SiftCombatParticle(level, x, y, z, vx, vy, vz, sprites, this);
        }
    }

    private final SpriteSet sprites;
    private final Material material;
    private final float spin;

    private SiftCombatParticle(ClientLevel level, double x, double y, double z,
                               double vx, double vy, double vz, SpriteSet sprites, Material material) {
        super(level, x, y, z);
        this.sprites = sprites;
        this.material = material;
        xd = vx;
        yd = vy;
        zd = vz;
        hasPhysics = material.collides;
        gravity = material.gravity;
        friction = material.friction;
        lifetime = material.lifetime + random.nextInt(7);
        quadSize = material.size * (0.75F + random.nextFloat() * 0.50F);
        spin = switch (material) {
            case SCULK, EMBER, ROTOR, HUSK -> (random.nextFloat() - 0.5F) * 0.46F;
            default -> 0;
        };
        roll = oRoll = material == Material.ICHOR || material == Material.BEAD ? (float)(vx * -2) : spin * 6;
        setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        if (onGround && (material == Material.ICHOR || material == Material.BEAD)) {
            age = Math.max(age, lifetime - 5);
            xd *= 0.3;
            zd *= 0.3;
        }
        oRoll = roll;
        roll += spin;
        setSpriteFromAge(sprites);
        setAlpha(Mth.clamp((lifetime - age) / 6F, 0, 1));
    }

    @Override
    public float getQuadSize(float partialTick) {
        float progress = (age + partialTick) / lifetime;
        return switch (material) {
            case SOOT, BUBBLE -> quadSize * (0.7F + 0.85F * progress);
            case DART -> quadSize * (1 - 0.55F * progress);
            default -> quadSize;
        };
    }

    @Override
    public int getLightColor(float partialTick) {
        return material.glows && age < lifetime / 2 ? LightTexture.FULL_BRIGHT : super.getLightColor(partialTick);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
