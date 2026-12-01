package com.starfantasy.pigworld.client;

import com.mojang.blaze3d.vertex.*;
import com.starfantasy.pigworld.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=PigWorldMod.ID,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class StarSpringRenderer implements BlockEntityRenderer<StarSpringBlockEntity> {
    private static final RenderType CLOUD=RenderType.entityTranslucent(SpringSurfaceTexture.WATER);
    private static final RenderType STARS=RenderType.eyes(SpringSurfaceTexture.STARS);
    public StarSpringRenderer(BlockEntityRendererProvider.Context context){}
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event){event.registerBlockEntityRenderer(StarSpringBlockEntity.TYPE.get(),StarSpringRenderer::new);}

    @Override public void render(StarSpringBlockEntity block,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        var level=block.getLevel();if(level==null)return;
        var pos=block.getBlockPos();
        if(level.getBlockState(pos.above()).isSolidRender(level,pos.above()))return;
        // World-space UVs keep the surface continuous across blocks.
        double seconds=((level.getGameTime()%1_228_800L)+partial)/20.0;
        SpringSurfaceTexture.update(level.getGameTime());
        plane(pose,buffers.getBuffer(CLOUD),pos.getX(),pos.getZ(),.875F,16,seconds/256,seconds/512,.88F);
        var eye=Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        plane(pose,buffers.getBuffer(STARS),pos.getX(),pos.getZ(),.877F,16,seconds/1024+eye.x/192,seconds/2048+eye.z/192,1F);
    }
    static void plane(PoseStack pose,VertexConsumer out,int x,int z,float y,double period,double driftU,double driftV,float alpha){
        double u=x/period+driftU,v=z/period+driftV;
        // Remove only a common integer for this quad; texture REPEAT joins edges.
        u-=Math.floor(u);v-=Math.floor(v);
        vertex(pose,out,0,y,0,u,v,alpha);
        vertex(pose,out,0,y,1,u,v+1/period,alpha);
        vertex(pose,out,1,y,1,u+1/period,v+1/period,alpha);
        vertex(pose,out,1,y,0,u+1/period,v,alpha);
    }
    static void vertex(PoseStack pose,VertexConsumer out,float x,float y,float z,double u,double v,float alpha){
        var p=pose.last();
        out.vertex(p.pose(),x,y,z).color(1F,1F,1F,alpha).uv((float)u,(float)v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(p.normal(),0,1,0).endVertex();
    }
    @Override public int getViewDistance(){return 96;}
}
