package com.starfantasy.pigworld.client;

import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import com.starfantasy.pigworld.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.Pig;

public final class CosmosPigRenderer extends MobRenderer<Pig,CreamPigModel> {
    public static ResourceLocation asset(String name){return PigWorldMod.id("textures/entity/cosmos_pig/"+name+".png");}
    private static final ResourceLocation STAR=asset("starfield"),DARK=asset("dark"),WHITE=asset("white"),GLOW=asset("glow"),DISC=asset("white_hole");
    private static final ResourceLocation LIGHT_CORE=asset("light_core");
    public CosmosPigRenderer(EntityRendererProvider.Context ctx){
        super(ctx,new CreamPigModel(13),6F*CosmosPig.ARRIVAL_SCALE);
        addLayer(new RenderLayer<Pig,CreamPigModel>(this){
            @Override public void render(PoseStack pose,MultiBufferSource buffers,int light,Pig pig,float swing,float amount,float partial,float age,float yaw,float pitch){
                var m=getParentModel();m.cosmosPass(1);m.renderToBuffer(pose,buffers.getBuffer(RenderType.eyes(WHITE)),LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY,1,1,1,1);
                m.cosmosPass(2);m.renderToBuffer(pose,buffers.getBuffer(RenderType.entityCutoutNoCull(DARK)),LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY,1,1,1,1);m.cosmosPass(0);
            }
        });
    }
    @Override public boolean shouldRender(Pig pig,Frustum frustum,double x,double y,double z){return !CosmosArrival.hasView(pig.getUUID())&&pig.shouldRenderAtSqrDistance(pig.distanceToSqr(x,y,z))&&frustum.isVisible(pig.getBoundingBox().inflate(CosmosPig.SCALE*.9F));}
    @Override protected void setupRotations(Pig pig,PoseStack pose,float age,float bodyYaw,float partial){
        super.setupRotations(pig,pose,age,bodyYaw,partial);float center=CosmosPig.SCALE*.46F;
        pose.translate(0,center,0);pose.mulPose(Axis.XP.rotationDegrees(-pig.getViewXRot(partial)));pose.translate(0,-center,0);
    }
    @Override protected float getBob(Pig pig,float partial){return ((CosmosPig)pig).age(partial);}
    @Override protected void scale(Pig pig,PoseStack pose,float partial){pose.scale(CosmosPig.SCALE,CosmosPig.SCALE,CosmosPig.SCALE);}
    @Override protected float getFlipDegrees(Pig pig){return 0;}
    @Override public ResourceLocation getTextureLocation(Pig pig){return STAR;}
    @Override public void render(Pig source,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){
        CosmosPig pig=(CosmosPig)source;float age=pig.age(partial);if(age<160)return;
        double y=Mth.lerp(partial,pig.yo,pig.getY());model.cosmosPass(0);
        model.cosmosClip(pig.introducing()?new org.joml.Matrix4f(pose.last().pose()).invert():null,(float)(pig.portalY()-y));
        super.render(pig,yaw,partial,pose,buffers,LightTexture.FULL_BRIGHT);
        if(pig.introducing()&&y+CosmosPig.SCALE*1.6>pig.portalY())return;
        pose.pushPose();float center=CosmosPig.SCALE*.46F;pose.translate(0,center,0);pose.mulPose(Axis.YP.rotationDegrees(-pig.getViewYRot(partial)));pose.mulPose(Axis.XP.rotationDegrees(pig.getViewXRot(partial)));pose.translate(0,-center,0);
        pose.pushPose();pose.scale(CosmosPig.SCALE,CosmosPig.SCALE,CosmosPig.SCALE);pose.translate(0,1.12,-.12);
        pose.pushPose();pose.mulPose(Axis.ZP.rotationDegrees(12));pose.mulPose(Axis.XP.rotationDegrees(25));pose.mulPose(Axis.YP.rotationDegrees(age*1.875F));
        quad(pose,buffers.getBuffer(RenderType.entityTranslucent(DISC)),.53F,true);pose.popPose();
        pose.mulPose(Axis.XP.rotationDegrees(-pig.getViewXRot(partial)));pose.mulPose(Axis.YP.rotationDegrees(pig.getViewYRot(partial)));
        pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        // The core sits in front of the tilted disc to avoid clipping.
        pose.translate(0,0,-.14);
        quad(pose,buffers.getBuffer(RenderType.eyes(GLOW)),.34F,false);
        quad(pose,buffers.getBuffer(RenderType.eyes(LIGHT_CORE)),.15F,false);pose.popPose();pose.popPose();
    }
    public static void quad(PoseStack p,VertexConsumer v,float r,boolean horizontal){
        float[][] points=horizontal?new float[][]{{-r,0,-r},{-r,0,r},{r,0,r},{r,0,-r}}:new float[][]{{-r,r,0},{-r,-r,0},{r,-r,0},{r,r,0}};
        float[][] uv={{0,0},{0,1},{1,1},{1,0}};for(int j=0;j<4;j++){
            // Camera.rotation faces the same -Z side as vanilla SingleQuadParticle.
            int i=horizontal?j:3-j;vertex(p,v,points[i][0],points[i][1],points[i][2],uv[i][0],uv[i][1],1,1,1,1);
        }
    }
    public static void vertex(PoseStack p,VertexConsumer v,float x,float y,float z,float u,float w,float r,float g,float b,float alpha){
        v.vertex(p.last().pose(),x,y,z).color(r,g,b,alpha).uv(u,w).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0,1,0).endVertex();
    }
}
