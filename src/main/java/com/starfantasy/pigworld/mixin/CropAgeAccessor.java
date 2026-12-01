package com.starfantasy.pigworld.mixin;

import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(CropBlock.class)
public interface CropAgeAccessor {
    @Invoker("getAgeProperty") IntegerProperty farming$getAgeProperty();
}
