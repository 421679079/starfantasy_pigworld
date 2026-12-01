package com.starfantasy.pigworld.mixin;

import com.starfantasy.pigworld.RarePig;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraftforge.common.ForgeHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(LivingEntity.class)
public abstract class ApocalyptiumDamageMixin {
    // After armor, resistance, absorption and ALL Forge LivingDamageEvent listeners.
    // Combat tracking and actual health subtraction consume the same capped amount.
    @Redirect(method="actuallyHurt",at=@At(value="INVOKE",target="Lnet/minecraftforge/common/ForgeHooks;onLivingDamage(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/damagesource/DamageSource;F)F",remap=false))
    private float pigworld$capFinalDamage(LivingEntity entity,DamageSource source,float damage){
        float result=ForgeHooks.onLivingDamage(entity,source,damage);
        return entity instanceof RarePig pig&&pig.apocalyptium()?Math.min(result,10):result;
    }
}
