package com.starfantasy.pigworld.mixin;

import com.starfantasy.pigworld.BallastBoots;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class BallastPlayerMixin {
    @Inject(method = "updateSwimming", at = @At("HEAD"), cancellable = true)
    private void pigworld$walkUpright(CallbackInfo ci) {
        Player player = (Player) (Object) this;
        if (BallastBoots.walkingInWater(player)) {
            player.setSwimming(false);
            ci.cancel();
        }
    }

    @Inject(method = "isPushedByFluid", at = @At("HEAD"), cancellable = true)
    private void pigworld$resistCurrent(CallbackInfoReturnable<Boolean> ci) {
        if (BallastBoots.walkingInWater((Player) (Object) this)) ci.setReturnValue(false);
    }
}
