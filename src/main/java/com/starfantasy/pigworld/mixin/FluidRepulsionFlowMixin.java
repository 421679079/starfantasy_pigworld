package com.starfantasy.pigworld.mixin;

import com.starfantasy.pigworld.fluid.FluidRepulsion;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FlowingFluid.class)
public abstract class FluidRepulsionFlowMixin {
    @Inject(method="canHoldFluid",at=@At("RETURN"),cancellable=true)
    private void repulsion$blockIncoming(BlockGetter level,BlockPos pos,BlockState state,Fluid fluid,CallbackInfoReturnable<Boolean> cir){
        if(cir.getReturnValue()&&level instanceof ServerLevel server&&FluidRepulsion.blocksFlow(server,pos,fluid))cir.setReturnValue(false);
    }
}
