package com.starfantasy.pigworld.mixin;

import com.starfantasy.pigworld.accessory.FarmingAccessories;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets="cofh.rightclickgetcrops.RCGCEvents",remap=false)
public abstract class RightClickCropHarvestMixin {
    @Inject(method="handleRightClickBlockEvent",at=@At("HEAD"),remap=false)
    private static void farming$begin(PlayerInteractEvent.RightClickBlock event,CallbackInfo ci){
        FarmingAccessories.begin(event.getLevel(),event.getPos(),event.getLevel().getBlockState(event.getPos()),event.getEntity());
    }
    @Inject(method="handleRightClickBlockEvent",at=@At("RETURN"),remap=false)
    private static void farming$end(PlayerInteractEvent.RightClickBlock event,CallbackInfo ci){FarmingAccessories.end(event.isCanceled());}
}
