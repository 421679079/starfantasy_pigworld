package com.starfantasy.pigworld.client;

import com.starfantasy.pigworld.PigWorldMod;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=PigWorldMod.ID,value=Dist.CLIENT)
public final class PigWorldAmbience {
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if(event.phase!=TickEvent.Phase.END)return;
        var mc=Minecraft.getInstance();var level=mc.level;
        if(level==null||mc.player==null||mc.isPaused()||!level.dimension().equals(PigWorldMod.WORLD)||level.getGameTime()%2!=0)return;
        var random=level.random;
        for(int i=0;i<2;i++){
            double x=mc.player.getX()+random.nextDouble()*32-16;
            double y=mc.player.getY()+random.nextDouble()*10+1;
            double z=mc.player.getZ()+random.nextDouble()*32-16;
            var pos=BlockPos.containing(x,y,z);
            if(level.isEmptyBlock(pos)&&level.canSeeSky(pos))level.addParticle(ParticleTypes.CHERRY_LEAVES,x,y,z,0,0,0);
        }
    }
}
