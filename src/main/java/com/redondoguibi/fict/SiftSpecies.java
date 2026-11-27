package com.redondoguibi.fict;

import java.util.Locale;

enum SiftSpecies {
    SINGER(Behavior.SINGER, 1.84F, 2.70F, 40),
    ECHO_GOLEM(Behavior.PANIC, 1.63F, 2.41F, 24),
    // One Blub; its look (Lullaby / Meadow / Carapace) follows the biome it spawns in.
    BLUB(Behavior.PASSIVE, 1.30F, 0.98F, 8),
    NUZZLE(Behavior.PANIC, 1.19F, 1.54F, 12),
    SLABBER(Behavior.PASSIVE, 1.43F, 1.35F, 12),
    LOOTKIN(Behavior.PANIC, 1.05F, 1.55F, 8),
    PRICKLE(Behavior.PASSIVE, 1.08F, 0.80F, 10),
    WOBBLE(Behavior.PASSIVE, 1.65F, 1.20F, 10),
    // Wild/Groobler Sentinels render at native size, like their Crested Sentinel
    // and Sprout relatives; the AABB follows the idle/walk bounds of the GLB.
    NESTER(Behavior.CHARGE, 1.20F, 2.96F, 18),
    POLLINATOR(Behavior.RANGED, 1.20F, 2.12F, 16),
    SEEDLING(Behavior.MELEE, 1.40F, 0.85F, 10),
    SENTINEL(Behavior.RANGED, 2.10F, 1.75F, 20),
    SPROUT(Behavior.SUPPORT, 1.80F, 3.70F, 16),
    BLOOMBUD(Behavior.MELEE, 1.60F, 1.52F, 16),
    FUSEFLY(Behavior.FUSE, 0.60F, 1.02F, 12),
    HURLER(Behavior.RANGED, 1.60F, 1.30F, 24),
    ROAMROOT(Behavior.RANGED, 2.00F, 3.15F, 20),
    SCAVENGER(Behavior.RANGED, 2.04F, 1.96F, 22),
    STALKER(Behavior.CHARGE, 2.17F, 1.80F, 28),
    MONARCH(Behavior.BOSS, 2.3F, 5.4F, 300);

    enum Behavior {
        SINGER, PASSIVE, PANIC, MELEE, CHARGE, RANGED, SUPPORT, FUSE, BOSS
    }

    final String id = name().toLowerCase(Locale.ROOT);
    final Behavior behavior;
    final float width;
    final float height;
    final int health;

    SiftSpecies(Behavior behavior, float width, float height, int health) {
        this.behavior = behavior;
        this.width = width;
        this.height = height;
        this.health = health;
    }

    boolean hostile() {
        return switch (behavior) {
            case MELEE, CHARGE, RANGED, SUPPORT, FUSE, BOSS -> true;
            default -> false;
        };
    }

    /** Default movement speed attribute (config speedMultiplier scales it). */
    double baseSpeed() {
        return this == MONARCH ? 0.235 : behavior == Behavior.CHARGE ? 0.29 : 0.22;
    }

    boolean flies() {
        return behavior == Behavior.SUPPORT || behavior == Behavior.FUSE;
    }

    boolean isSifter() {
        return this == NESTER || this == POLLINATOR || this == SEEDLING || this == SENTINEL || this == SPROUT;
    }

    boolean isBlub() {
        return this == BLUB;
    }

    // Native GLB proportions and texels are preserved, uniformly scaled; AABBs cover
    // the idle/walk bounds. Sculkers (Scavenger, Stalker) are 1.2x their first import;
    // Bloombud, Slabber, Blub and Nuzzle 1.4-1.5x. Config mobs.<id>.size multiplies all.
    float nativeRenderScale() {
        return switch (this) {
            case BLOOMBUD -> 0.640060F;
            case SINGER -> 0.473022F;
            case ECHO_GOLEM -> 0.906826F;
            case NUZZLE -> 0.811553F;
            case SLABBER -> 0.607823F;
            case SEEDLING -> 0.678595F;
            case SCAVENGER -> 0.919992F;
            case STALKER -> 0.745682F;
            case BLUB -> 0.529659F;
            default -> 1.0F;
        };
    }

    double scale() {
        return 1.0;
    }
}
