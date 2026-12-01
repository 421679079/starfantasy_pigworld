package com.starfantasy.pigworld.mixin;

import com.starfantasy.pigworld.BallastBoots;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.fluids.FluidType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LocalPlayer.class)
public abstract class BallastCrouchMixin {
    @Redirect(method = "aiStep", at = @At(value = "INVOKE", remap = false,
        target = "Lnet/minecraft/client/player/LocalPlayer;sinkInFluid(Lnet/minecraftforge/fluids/FluidType;)V"))
    private void pigworld$crouchOnSeabed(LocalPlayer player, FluidType fluid) {
        if (fluid != ForgeMod.WATER_TYPE.get() || !BallastBoots.walkingInWater(player)) player.sinkInFluid(fluid);
    }
}
