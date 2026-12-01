package com.starfantasy.pigworld.mixin;

import com.starfantasy.pigworld.PigAnimationAccess;
import com.starfantasy.pigworld.PigWorldMod;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Pig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Animal.class)
public abstract class AnimalLoveMixin implements PigAnimationAccess {
    @Unique private int pigworld$feedStart = Integer.MIN_VALUE;
    @Override public int pigworld$feedStart() { return pigworld$feedStart; }

    @Inject(method = "handleEntityEvent", at = @At("HEAD"))
    private void pigworld$love(byte event, CallbackInfo ci) {
        Animal animal = (Animal)(Object)this;
        if (event == 18 && animal instanceof Pig) {
            pigworld$feedStart = animal.tickCount;
        }
    }
}
