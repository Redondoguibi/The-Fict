package com.redondoguibi.fict;

/**
 * Timings measured in 20 TPS game ticks. Original animation lengths come
 * from the baked MCD2 GLB clips (20 frames/sec); projectile release occurs
 * partway through the windup, not when the clip starts.
 */
final class SiftCombatTiming {
    private SiftCombatTiming() {}

    static int projectileReleaseTicks(SiftSpecies species) {
        return switch (species) {
            case POLLINATOR -> 7;  // GeckoLib spit: 12 ticks
            case SCAVENGER -> 5;   // GeckoLib shoot: 9 ticks
            case SENTINEL -> 31;   // CrestedSentinel_Attack: 59 ticks
            case HURLER -> 22;     // Bonker_CoughUp: 39 ticks
            case ROAMROOT -> 13;   // Wellspring_Ranged_RangedAttack: 23 ticks
            default -> 1;
        };
    }

    static int rangedCooldownTicks(SiftSpecies species) {
        return switch (species) {
            case POLLINATOR -> 68;
            case SCAVENGER -> 27;
            case SENTINEL -> 65;
            case HURLER -> 46;
            case ROAMROOT -> 32;
            default -> 40;
        };
    }

    static int meleeWindupTicks(SiftSpecies species) {
        return switch (species) {
            case FUSEFLY -> 11;
            case SPROUT -> 18;
            default -> 7;
        };
    }

    static int meleeIntervalTicks(SiftSpecies species) {
        return switch (species) {
            case FUSEFLY -> 36;  // Pufflet_Bump stage2 = 32 ticks
            case SPROUT -> 43;   // FloatySentinel_BasicAttack = 39 ticks
            default -> 24;
        };
    }

    static int supportDurationTicks() {
        return 100;  // SiftSproutGoal max duration (clip resampled to this length)
    }
}
