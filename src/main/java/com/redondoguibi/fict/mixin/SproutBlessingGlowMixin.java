package com.redondoguibi.fict.mixin;

import com.redondoguibi.fict.SproutBlessing;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Client only: a creature blessed by a Sprout glows with a yellow-orange outline. */
@Mixin(Entity.class)
abstract class SproutBlessingGlowMixin {
    @Inject(method = "isCurrentlyGlowing", at = @At("HEAD"), cancellable = true)
    private void thefict$blessedGlow(CallbackInfoReturnable<Boolean> result) {
        if (blessedOnClient()) {
            result.setReturnValue(true);
        }
    }

    @Inject(method = "getTeamColor", at = @At("HEAD"), cancellable = true)
    private void thefict$blessedColour(CallbackInfoReturnable<Integer> result) {
        if (blessedOnClient()) {
            result.setReturnValue(SproutBlessing.COLOUR);
        }
    }

    private boolean blessedOnClient() {
        return (Object) this instanceof LivingEntity living && living.level().isClientSide()
                && SproutBlessing.isBlessed(living);
    }
}
