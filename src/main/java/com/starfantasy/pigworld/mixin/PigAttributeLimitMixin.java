package com.starfantasy.pigworld.mixin;

import com.starfantasy.pigworld.PigAttributeLimits;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(AttributeInstance.class)
public abstract class PigAttributeLimitMixin implements PigAttributeLimits {
    @Unique private double pigworld$minimumMaximum;
    @Shadow protected abstract void setDirty();
    public void pigworld$minimumMaximum(double value){pigworld$minimumMaximum=value;setDirty();}
    @Redirect(method="calculateValue",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/ai/attributes/Attribute;sanitizeValue(D)D"))
    private double pigworld$cap(Attribute attribute,double value){
        if(pigworld$minimumMaximum>0&&attribute instanceof RangedAttribute range)
            return Double.isNaN(value)?range.getMinValue():Mth.clamp(value,range.getMinValue(),Math.max(range.getMaxValue(),pigworld$minimumMaximum));
        return attribute.sanitizeValue(value);
    }
}
