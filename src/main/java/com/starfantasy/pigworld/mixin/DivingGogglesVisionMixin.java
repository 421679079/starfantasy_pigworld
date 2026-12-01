package com.starfantasy.pigworld.mixin;

import com.starfantasy.pigworld.DivingGoggles;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Oculus also samples this function, with a priority-1010 guard for absent potion effects.
@Mixin(value = GameRenderer.class, priority = 1100)
public abstract class DivingGogglesVisionMixin {
    @Inject(method = "getNightVisionScale", at = @At("HEAD"), cancellable = true)
    private static void pigworld$underwaterVision(LivingEntity entity, float partialTick, CallbackInfoReturnable<Float> ci) {
        if (entity instanceof LocalPlayer && DivingGoggles.activeUnderwater(entity)) ci.setReturnValue(1.0F);
    }
}
