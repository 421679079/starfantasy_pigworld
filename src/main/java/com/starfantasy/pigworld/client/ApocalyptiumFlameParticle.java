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
public final class ApocalyptiumFlameParticle extends TextureSheetParticle {
    private final SpriteSet sprites;
    private ApocalyptiumFlameParticle(ClientLevel level,double x,double y,double z,double scale,SpriteSet sprites){
        super(level,x,y,z);this.sprites=sprites;lifetime=32;hasPhysics=false;gravity=0;friction=1;
        xd=(random.nextDouble()-.5)*.004;yd=.013;zd=(random.nextDouble()-.5)*.004;
        quadSize=(float)(.12*scale);setSpriteFromAge(sprites);
    }
    @Override public void tick(){super.tick();if(!removed){setSprite(sprites.get(Math.min(age,lifetime-1),lifetime-1));alpha=Math.min(1,(lifetime-age)/8F);}}
    @Override public float getQuadSize(float partial){return quadSize*(1+(age+partial)/64F);}
    @Override public int getLightColor(float partial){return LightTexture.FULL_BRIGHT;}
    @Override public ParticleRenderType getRenderType(){return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;}
    @SubscribeEvent public static void register(RegisterParticleProvidersEvent event){
        event.registerSpriteSet(PigWorldParticles.APOCALYPTIUM_FLAME.get(),sprites->(options,level,x,y,z,scale,vy,vz)->new ApocalyptiumFlameParticle(level,x,y,z,scale,sprites));
    }
}
