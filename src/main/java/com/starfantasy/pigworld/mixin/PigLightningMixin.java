package com.starfantasy.pigworld.mixin;

import com.starfantasy.pigworld.PigWorldMod;
import com.starfantasy.pigworld.ZombiePigConversion;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.animal.Pig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Pig.class)
public abstract class PigLightningMixin {
    @Inject(method="thunderHit",at=@At("HEAD"),cancellable=true)
    private void pigworld$zombiePig(ServerLevel level,LightningBolt lightning,CallbackInfo ci){
        var pig=(Pig)(Object)this;
        if(pig.getType()==EntityType.PIG&&level.dimension().equals(PigWorldMod.WORLD)){
            ZombiePigConversion.convert(pig,level);
            ci.cancel();
        }
    }
}
