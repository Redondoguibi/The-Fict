package com.redondoguibi.fict;

import java.util.Locale;

enum SiftSpecies {
    SINGER(Behavior.SINGER, 1.3F, 2.7F, 40, "idle", "walk", "sing"),
    ECHO_GOLEM(Behavior.PANIC, 1.0F, 1.85F, 24, "idle", "walk", null),
    BLUB(Behavior.PASSIVE, 0.65F, 0.65F, 8, "sitting", "hopping", null),
    BLUB_MEADOWS(Behavior.PASSIVE, 0.65F, 0.65F, 8, "variant_idle", "hopping", null),
    BLUB_CARAPACE(Behavior.PASSIVE, 0.65F, 0.65F, 8, "variant_idle", "hopping", null),
    NUZZLE(Behavior.PANIC, 0.85F, 1.1F, 12, "idle", "idle", null),
    SLABBER(Behavior.PASSIVE, 0.95F, 0.9F, 12, "idle", "walk", "lick"),
    LOOTKIN(Behavior.PANIC, 1.05F, 1.55F, 8),
    PRICKLE(Behavior.PASSIVE, 1.08F, 0.80F, 10),
    TUNER(Behavior.PASSIVE, 1.68F, 2.00F, 12),
    WOBBLE(Behavior.PASSIVE, 1.65F, 1.20F, 10),
    NESTER(Behavior.CHARGE, 0.85F, 1.0F, 18, "idle", "walk", "ram"),
    POLLINATOR(Behavior.RANGED, 0.8F, 1.25F, 16, "idle", "walk", "spit"),
    SEEDLING(Behavior.MELEE, 0.55F, 0.85F, 10, "running", "running", "attack"),
    SENTINEL(Behavior.RANGED, 2.10F, 1.75F, 24),
    SPROUT(Behavior.SUPPORT, 1.80F, 3.70F, 14),
    BLOOMBUD(Behavior.MELEE, 0.75F, 1.05F, 16, "animation.bloombud.idle", "walk", "attack"),
    FUSEFLY(Behavior.FUSE, 0.60F, 1.02F, 12),
    HURLER(Behavior.RANGED, 1.60F, 1.30F, 24),
    ROAMROOT(Behavior.RANGED, 2.00F, 3.15F, 20),
    SCAVENGER(Behavior.RANGED, 1.0F, 1.25F, 22, "idle", "move", "shoot"),
    STALKER(Behavior.CHARGE, 0.9F, 1.15F, 22, "idle", "run", "dash"),
    MONARCH(Behavior.BOSS, 2.3F, 5.4F, 240);

    enum Behavior {
        SINGER, PASSIVE, PANIC, MELEE, CHARGE, RANGED, SUPPORT, FUSE, BOSS
    }

    final String id = name().toLowerCase(Locale.ROOT);
    final Behavior behavior;
    final float width;
    final float height;
    final int health;
    final String idle;
    final String walk;
    final String action;

    SiftSpecies(Behavior behavior, float width, float height, int health) {
        this(behavior, width, height, health, "", "", "");
    }

    SiftSpecies(Behavior behavior, float width, float height, int health, String idle, String walk, String action) {
        this.behavior = behavior;
        this.width = width;
        this.height = height;
        this.health = health;
        String prefix = "animation." + id + ".";
        this.idle = idle.isEmpty() ? prefix + "idle" : idle;
        this.walk = walk.isEmpty() ? prefix + "walk" : walk;
        this.action = "".equals(action) ? prefix + "action" : action;
    }

    boolean hostile() {
        return switch (behavior) {
            case MELEE, CHARGE, RANGED, SUPPORT, FUSE, BOSS -> true;
            default -> false;
        };
    }

    boolean flies() {
        return behavior == Behavior.SUPPORT || behavior == Behavior.FUSE;
    }

    boolean isSifter() {
        return this == NESTER || this == POLLINATOR || this == SEEDLING || this == SENTINEL || this == SPROUT;
    }

    boolean hasOriginalMesh() {
        return switch (this) {
            case LOOTKIN, PRICKLE, TUNER, WOBBLE, SENTINEL, SPROUT, FUSEFLY, HURLER, ROAMROOT, MONARCH -> true;
            default -> false;
        };
    }

    boolean isBlub() {
        return this == BLUB || this == BLUB_MEADOWS || this == BLUB_CARAPACE;
    }

    double scale() {
        return switch (this) {
            case NESTER -> 1.25;
            case SCAVENGER, STALKER -> 1.30;
            default -> 1.0;
        };
    }
}
