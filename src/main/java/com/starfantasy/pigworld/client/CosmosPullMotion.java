package com.starfantasy.pigworld.client;

import com.starfantasy.pigworld.*;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Normal player physics integrates this velocity, including collisions and native camera interpolation. */
@Mod.EventBusSubscriber(modid=PigWorldMod.ID,value=Dist.CLIENT)
public final class CosmosPullMotion {
    private static ResourceLocation dimension;private static Vec3 velocity;private static long received,receivedTick;
    public static void receive(CosmosNetwork.Pull packet){
        var mc=Minecraft.getInstance();if(mc.level==null||mc.player==null||!mc.level.dimension().location().equals(packet.dimension()))return;
        velocity=packet.to().subtract(packet.from());dimension=packet.dimension();received=System.nanoTime();receivedTick=mc.level.getGameTime();
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event){
        if(event.phase!=TickEvent.Phase.START)return;var mc=Minecraft.getInstance();
        if(velocity==null)return;
        if(mc.level==null||mc.player==null||!mc.player.isAlive()||!mc.level.dimension().location().equals(dimension)||mc.level.getGameTime()-receivedTick>2){velocity=null;return;}
        mc.player.setDeltaMovement(velocity);mc.player.fallDistance=0;
    }
    private CosmosPullMotion(){}
}
