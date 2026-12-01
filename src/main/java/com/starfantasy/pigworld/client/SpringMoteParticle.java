package com.starfantasy.pigworld.client;

import com.starfantasy.pigworld.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.client.renderer.LightTexture;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=PigWorldMod.ID,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class SpringMoteParticle extends TextureSheetParticle {
    private SpringMoteParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y, z);
        lifetime=80+random.nextInt(40);hasPhysics=false;gravity=0;friction=1;
        xd=(random.nextDouble()-.5)*.004;yd=.013+random.nextDouble()*.009;zd=(random.nextDouble()-.5)*.004;
        quadSize=.06F+random.nextFloat()*.05F;alpha=0;
        switch(random.nextInt(3)) {
            case 0 -> setColor(1F,.72F,.88F);
            case 1 -> setColor(.79F,.7F,1F);
            default -> setColor(1F,.96F,1F);
        }
        pickSprite(sprites);
    }
    @Override public void tick() {
        super.tick();
        alpha=Math.max(0,Math.min(1,Math.min(age/12F,(lifetime-age)/28F)))*.85F;
    }
    @Override public int getLightColor(float partial){return LightTexture.FULL_BRIGHT;}
    @Override public ParticleRenderType getRenderType(){return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;}
    @SubscribeEvent public static void register(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(PigWorldParticles.SPRING_MOTE.get(),sprites->(options,level,x,y,z,vx,vy,vz)->new SpringMoteParticle(level,x,y,z,sprites));
    }
}
