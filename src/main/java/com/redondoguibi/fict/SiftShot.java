package com.redondoguibi.fict;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

enum SiftShot {
    ICHOR_POD(1, "ichor_pod", 0.90F, 0.030, 0.45, 2),
    SCULK_DART(2, "sculk_dart", 1.55F, 0.006, 0.03, 1),
    SENTINEL_ROTOR(3, "sentinel_rotor", 1.16F, 0.012, 0.07, 2),
    BLUE_GLOB(4, "blue_glob", 0.93F, 0.035, 0.26, 3),
    THORN_BURR(5, "thorn_burr", 1.03F, 0.029, 0.18, 3);

    final int id;
    final String asset;
    final float speed;
    final double gravity;
    private final double lift;
    private final float spread;

    SiftShot(int id, String asset, float speed, double gravity, double lift, float spread) {
        this.id = id;
        this.asset = asset;
        this.speed = speed;
        this.gravity = gravity;
        this.lift = lift;
        this.spread = spread;
    }

    void launch(SiftSpit projectile, LivingEntity target) {
        double dx = target.getX() - projectile.getX();
        double dz = target.getZ() - projectile.getZ();
        double dy = target.getY(0.5) - projectile.getY() + Math.hypot(dx, dz) * lift;
        projectile.shoot(dx, dy, dz, speed, spread);
    }

    static SiftShot byId(int id) {
        return switch (id) {
            case 1 -> ICHOR_POD;
            case 2 -> SCULK_DART;
            case 4 -> BLUE_GLOB;
            case 5 -> THORN_BURR;
            default -> SENTINEL_ROTOR;
        };
    }

    static SiftShot fromOwner(Entity owner) {
        if (owner instanceof SiftMob mob) {
            return switch (mob.species()) {
                case POLLINATOR -> ICHOR_POD;
                case SCAVENGER -> SCULK_DART;
                case HURLER -> BLUE_GLOB;
                case ROAMROOT -> THORN_BURR;
                default -> SENTINEL_ROTOR;
            };
        }
        return SENTINEL_ROTOR;
    }
}
