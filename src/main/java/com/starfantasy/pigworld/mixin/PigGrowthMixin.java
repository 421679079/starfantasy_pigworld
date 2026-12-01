package com.starfantasy.pigworld.mixin;

import com.starfantasy.pigworld.RarePigSpawns;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.animal.Pig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AgeableMob.class)
public abstract class PigGrowthMixin {
    // setAge invokes this boundary only when the baby/adult sign changes.
    // Both natural aging and ageUp/feeding use this same vanilla path.
    @Inject(method="setAge",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/AgeableMob;ageBoundaryReached()V"))
    private void pigworld$grown(int age,CallbackInfo ci){
        if(age>=0&&(Object)this instanceof Pig pig)RarePigSpawns.grown(pig);
    }
}
