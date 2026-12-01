package com.starfantasy.pigworld.client;

import com.starfantasy.pigworld.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

@Mod.EventBusSubscriber(modid=PigWorldMod.ID,value=Dist.CLIENT)
public final class RarePigParticles {
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event){
        if(event.phase!=TickEvent.Phase.END)return;var mc=Minecraft.getInstance();
        if(mc.level==null||mc.player==null||mc.isPaused()||mc.level.getGameTime()%2!=0)return;
        for(var entity:mc.level.entitiesForRendering())if(entity instanceof RarePig pig&&pig.isAlive()&&pig.distanceToSqr(mc.player)<48*48){
            if(pig.apocalyptium()){
                if((mc.level.getGameTime()+pig.getId())%4>=2||pig.isInvisible())continue;
                double scale=pig.isBaby()?.5:1;
                for(int i=0;i<2;i++){
                    double side=i==0?(pig.getRandom().nextDouble()-.5)*.65:(pig.getRandom().nextBoolean()?1:-1)*.46;
                    double back=(pig.getRandom().nextDouble()-.25)*.7;
                    double yaw=Math.toRadians(pig.yBodyRot);
                    double x=pig.getX()+(side*Math.cos(yaw)-back*Math.sin(yaw))*scale;
                    double z=pig.getZ()+(side*Math.sin(yaw)+back*Math.cos(yaw))*scale;
                    mc.level.addParticle(PigWorldParticles.APOCALYPTIUM_FLAME.get(),x,pig.getY()+(i==0?.87:.4+pig.getRandom().nextDouble()*.35)*scale,z,scale,0,0);
                }
                continue;
            }
            if(mc.level.getGameTime()%10!=0)continue;
            if(pig.getType()!=PigWorldEntities.RAINBOW.get()&&pig.getType()!=PigWorldEntities.REDSTONE.get())continue;
            Vector3f color;
            if(pig.getType()==PigWorldEntities.REDSTONE.get())color=new Vector3f(1,.06F,.02F);
            else{int rgb=java.awt.Color.HSBtoRGB((pig.tickCount/120F+pig.getId()*.137F)%1,.35F,1);color=new Vector3f(((rgb>>16)&255)/255F,((rgb>>8)&255)/255F,(rgb&255)/255F);}
            mc.level.addParticle(new DustParticleOptions(color,.65F),pig.getRandomX(.9),pig.getRandomY()+.1,pig.getRandomZ(.9),0,.015,0);
        }
    }
}
