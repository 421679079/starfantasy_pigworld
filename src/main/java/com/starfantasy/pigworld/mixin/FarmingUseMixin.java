package com.starfantasy.pigworld.mixin;

import com.starfantasy.pigworld.accessory.FarmingAccessories;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class FarmingUseMixin {
    @Inject(method="use",at=@At("HEAD"))
    private void farming$begin(Level level,Player player,InteractionHand hand,BlockHitResult hit,CallbackInfoReturnable<InteractionResult> cir){
        FarmingAccessories.begin(level,hit.getBlockPos(),(BlockState)(Object)this,player);
    }
    @Inject(method="use",at=@At("RETURN"))
    private void farming$end(Level level,Player player,InteractionHand hand,BlockHitResult hit,CallbackInfoReturnable<InteractionResult> cir){FarmingAccessories.end(cir.getReturnValue().consumesAction());}
}
