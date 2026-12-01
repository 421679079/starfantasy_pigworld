package com.starfantasy.pigworld.mixin;

import com.starfantasy.pigworld.accessory.FarmingAccessories;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerGameMode.class)
public abstract class FarmingGameModeMixin {
    @Shadow protected ServerLevel level;
    @Shadow @Final protected ServerPlayer player;
    @Inject(method="destroyBlock",at=@At("HEAD"))
    private void farming$begin(BlockPos pos,CallbackInfoReturnable<Boolean> cir){FarmingAccessories.begin(level,pos,level.getBlockState(pos),player);}
    @Inject(method="destroyBlock",at=@At("RETURN"))
    private void farming$end(BlockPos pos,CallbackInfoReturnable<Boolean> cir){FarmingAccessories.end(cir.getReturnValue());}
}
