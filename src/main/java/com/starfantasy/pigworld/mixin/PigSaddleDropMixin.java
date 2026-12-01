package com.starfantasy.pigworld.mixin;

import com.starfantasy.pigworld.WorldPigSaddles;
import net.minecraft.world.entity.animal.Pig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(Pig.class)
public abstract class PigSaddleDropMixin {
    @Redirect(method="dropEquipment",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/animal/Pig;isSaddled()Z"))
    private boolean pigworld$dropRealSaddle(Pig pig){return pig.isSaddled()&&!WorldPigSaddles.hasDefaultSaddle(pig);}
}
