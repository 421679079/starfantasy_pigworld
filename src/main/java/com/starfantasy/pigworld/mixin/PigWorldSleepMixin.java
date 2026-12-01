package com.starfantasy.pigworld.mixin;

import com.starfantasy.pigworld.PigWorldMod;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Pigworld reads the overworld clock through DerivedLevelData, whose time setter is a no-op. */
@Mixin(ServerLevel.class)
public abstract class PigWorldSleepMixin {
    @Redirect(method="tick",at=@At(value="INVOKE",target="Lnet/minecraft/server/level/ServerLevel;setDayTime(J)V"))
    private void pigworld$advanceSharedClockAfterSleep(ServerLevel level,long time){
        // Vanilla already checked deep sleep, the player percentage and doDaylightCycle.
        // The time argument includes Forge's sleep-event adjustment.
        if(level.dimension().equals(PigWorldMod.WORLD))level.getServer().overworld().setDayTime(time);
        else level.setDayTime(time);
    }
}
