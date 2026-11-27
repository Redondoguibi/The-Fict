package com.redondoguibi.fict;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Whether a creature is under a Sprout's beam. The beam's max-health modifier is synced to
 * every client tracking the creature, so the glow mixin can read it on the client too.
 * Public only because mixins live in their own package.
 */
public final class SproutBlessing {
    static final ResourceLocation BEAM = TheFict.id("sprout_beam");
    /** Outline colour of a blessed creature: warm yellow-orange. */
    public static final int COLOUR = 0xFFB52E;

    private SproutBlessing() {}

    public static boolean isBlessed(LivingEntity entity) {
        var health = entity.getAttribute(Attributes.MAX_HEALTH);
        return health != null && health.hasModifier(BEAM);
    }
}
