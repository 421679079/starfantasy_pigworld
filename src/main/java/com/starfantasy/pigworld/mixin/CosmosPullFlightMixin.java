package com.starfantasy.pigworld.mixin;

import com.starfantasy.pigworld.CosmosPullConnection;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class CosmosPullFlightMixin implements CosmosPullConnection {
    @Shadow @Final private MinecraftServer server;
    @Shadow private boolean clientIsFloating;
    @Shadow private int aboveGroundTickCount;
    @Unique private int pigworld$lastPull=Integer.MIN_VALUE;
    @Override public void pigworld$pulling(int serverTick){pigworld$lastPull=serverTick;}
    @Inject(method="tick",at=@At("HEAD"))
    private void pigworld$authorizedForce(CallbackInfo ci){
        long age=(long)server.getTickCount()-pigworld$lastPull;
        if(age>=0&&age<=3){clientIsFloating=false;aboveGroundTickCount=0;}
    }
}
