package com.starfantasy.pigworld.mixin;

import com.starfantasy.pigworld.StarSpringSite;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public abstract class StarSpringProtectionMixin {
    @Inject(method="setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",at=@At("HEAD"),cancellable=true)
    private void pigworld$protectChanges(BlockPos pos,BlockState state,int flags,int depth,CallbackInfoReturnable<Boolean> cir){
        if(StarSpringSite.protectedAt((Level)(Object)this,pos))cir.setReturnValue(false);
    }
    @Inject(method="destroyBlock(Lnet/minecraft/core/BlockPos;ZLnet/minecraft/world/entity/Entity;I)Z",at=@At("HEAD"),cancellable=true)
    private void pigworld$protectDrops(BlockPos pos,boolean drops,Entity source,int depth,CallbackInfoReturnable<Boolean> cir){
        if(StarSpringSite.protectedAt((Level)(Object)this,pos))cir.setReturnValue(false);
    }
}
