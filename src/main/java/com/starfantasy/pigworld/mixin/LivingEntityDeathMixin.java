package com.starfantasy.pigworld.mixin;

import com.starfantasy.pigworld.PigWorldMod;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Pig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(LivingEntity.class)
public abstract class LivingEntityDeathMixin {
    @ModifyConstant(method = "tickDeath", constant = @Constant(intValue = 20))
    private int pigworld$finishDeathClip(int vanilla) {
        LivingEntity entity = (LivingEntity)(Object)this;
        // death is 1.1 s = 22 ticks. Keep the last pose for one tick before vanilla removal.
        return entity instanceof Pig && (entity.level().dimension().equals(PigWorldMod.WORLD)||com.starfantasy.pigworld.PigWorldEntities.isCustomPig(entity)||com.starfantasy.pigworld.BigPigFeeding.styled((Pig)entity)) ? 23 : vanilla;
    }
}
