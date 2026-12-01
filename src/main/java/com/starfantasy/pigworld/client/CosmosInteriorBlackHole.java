package com.starfantasy.pigworld.client;

import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import com.starfantasy.pigworld.CosmosPig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.world.phys.Vec3;

public final class CosmosInteriorBlackHole {
    public static boolean visible(Vec3 camera,Vec3 center){
        return camera.distanceToSqr(center)<Math.pow(CosmosPig.SCALE*.26,2);
    }
    public static void render(PoseStack pose,MultiBufferSource buffers,Vec3 camera,Vec3 center,float age){
        if(age<160||!visible(camera,center))return;
        Vec3 relative=center.subtract(camera);
        pose.pushPose();pose.translate(relative.x,relative.y,relative.z);
        pose.pushPose();
        pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        var black=buffers.getBuffer(RenderType.entityCutoutNoCull(CosmosPigRenderer.asset("dark")));
        for(int i=0;i<96;i++){
            float a=(float)(i*Math.PI*2/96),b=(float)((i+1)*Math.PI*2/96);
            face(pose,black,new float[][]{{0,0,0},{(float)Math.cos(a)*6.5F,(float)Math.sin(a)*6.5F,0},{(float)Math.cos(b)*6.5F,(float)Math.sin(b)*6.5F,0},{0,0,0}},0,0,0,false);
        }
        pose.popPose();
        pose.pushPose();pose.mulPose(Axis.ZP.rotationDegrees(12));pose.mulPose(Axis.XP.rotationDegrees(18));
        pose.mulPose(Axis.YP.rotation(age*.012F));
        var light=buffers.getBuffer(RenderType.eyes(CosmosPigRenderer.asset("white")));
        for(int band=0;band<24;band++){
            float inner=6.7F+band*.525F,outer=inner+.525F;
            for(int i=0;i<128;i++){
                float a=(float)(i*Math.PI*2/128),b=(float)((i+1)*Math.PI*2/128);
                float[][] points={{a,inner},{b,inner},{b,outer},{a,outer}};
                for(int side=0;side<2;side++)for(int j=0;j<4;j++){
                    float[] p=points[side==0?j:3-j];float angle=p[0],radius=p[1],t=(radius-6.7F)/12.6F;
                    float stream=(float)(.48+.52*Math.pow(.5+.5*Math.sin(angle*4-t*10-age*.045),3));
                    float energy=(float)(Math.pow(Math.max(0,1-t),1.9)*stream);
                    CosmosPigRenderer.vertex(pose,light,(float)Math.cos(angle)*radius,0,(float)Math.sin(angle)*radius,.5F,.5F,energy*.22F,energy*.59F,energy*.92F,1);
                }
            }
        }
        pose.popPose();
        pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        light=buffers.getBuffer(RenderType.eyes(CosmosPigRenderer.asset("white")));
        for(int i=0;i<128;i++){
            float a=(float)(i*Math.PI*2/128),b=(float)((i+1)*Math.PI*2/128);
            face(pose,light,new float[][]{{(float)Math.cos(a)*6.52F,(float)Math.sin(a)*6.52F,0},{(float)Math.cos(b)*6.52F,(float)Math.sin(b)*6.52F,0},{(float)Math.cos(b)*6.62F,(float)Math.sin(b)*6.62F,0},{(float)Math.cos(a)*6.62F,(float)Math.sin(a)*6.62F,0}},.12F,.4F,.7F,true);
        }
        pose.popPose();
    }
    private static void face(PoseStack pose,VertexConsumer out,float[][] points,float r,float g,float b,boolean both){
        for(int side=0;side<(both?2:1);side++)for(int j=0;j<4;j++){
            var p=points[side==0?j:3-j];CosmosPigRenderer.vertex(pose,out,p[0],p[1],p[2],.5F,.5F,r,g,b,1);
        }
    }
    private CosmosInteriorBlackHole(){}
}
