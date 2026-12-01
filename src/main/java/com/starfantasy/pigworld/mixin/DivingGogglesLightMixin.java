package com.starfantasy.pigworld.mixin;

import com.starfantasy.pigworld.DivingGoggles;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.effect.MobEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;

@Mixin(LightTexture.class)
public abstract class DivingGogglesLightMixin {
    @Redirect(method = "updateLightTexture", slice = @Slice(
        from = @At(value = "FIELD", target = "Lnet/minecraft/world/effect/MobEffects;NIGHT_VISION:Lnet/minecraft/world/effect/MobEffect;"),
        to = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;getNightVisionScale(Lnet/minecraft/world/entity/LivingEntity;F)F")),
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;hasEffect(Lnet/minecraft/world/effect/MobEffect;)Z"))
    private boolean pigworld$brightenUnderwater(LocalPlayer player, MobEffect effect) {
        return player.hasEffect(effect) || DivingGoggles.activeUnderwater(player);
    }
}
