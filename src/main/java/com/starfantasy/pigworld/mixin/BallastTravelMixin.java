package com.starfantasy.pigworld.mixin;

import com.starfantasy.pigworld.BallastBoots;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.fluids.FluidType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LivingEntity.class)
public abstract class BallastTravelMixin {
    @Shadow protected abstract boolean isAffectedByFluids();

    // Only bypass the water travel branch. Vanilla then supplies gravity, friction and collision.
    @Redirect(method = "travel", at = @At(value = "INVOKE", ordinal = 0,
        target = "Lnet/minecraft/world/entity/LivingEntity;isAffectedByFluids()Z"))
    private boolean pigworld$waterTravel(LivingEntity entity) {
        return isAffectedByFluids() && !BallastBoots.walkingInWater(entity);
    }

    // Forge tests its FluidType as well as vanilla water depth when choosing a jump.
    @Redirect(method = "aiStep", at = @At(value = "INVOKE", remap = false,
        target = "Lnet/minecraft/world/entity/LivingEntity;getMaxHeightFluidType()Lnet/minecraftforge/fluids/FluidType;"))
    private FluidType pigworld$jumpFluid(LivingEntity entity) {
        FluidType type = entity.getMaxHeightFluidType();
        return type == ForgeMod.WATER_TYPE.get() && BallastBoots.walkingInWater(entity)
            ? ForgeMod.EMPTY_TYPE.get() : type;
    }

    @Redirect(method = "aiStep", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/LivingEntity;getFluidHeight(Lnet/minecraft/tags/TagKey;)D"))
    private double pigworld$jumpWaterDepth(LivingEntity entity, TagKey<Fluid> tag) {
        return tag == FluidTags.WATER && BallastBoots.walkingInWater(entity) ? 0.0 : entity.getFluidHeight(tag);
    }
}
