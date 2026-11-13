package com.redondoguibi.fict;

// These actions have no sound authored for the corresponding MCD2 creature.
final class SiftAudioAvailability {
    private SiftAudioAvailability() {}

    static boolean isSilent(String event) {
        return switch (event) {
            case "entity.blub.death" -> true;
            case "entity.blub.hurt" -> true;
            case "entity.scavenger.ambient" -> true;
            case "entity.singer.death" -> true;
            case "entity.singer.hurt" -> true;
            case "entity.singer.step" -> true;
            case "entity.slabber.death" -> true;
            case "entity.tuner.death" -> true;
            case "entity.tuner.hurt" -> true;
            default -> false;
        };
    }
}
