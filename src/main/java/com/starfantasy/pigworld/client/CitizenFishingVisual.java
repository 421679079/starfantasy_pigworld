package com.starfantasy.pigworld.client;

import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import com.starfantasy.pigworld.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Client-only rod/line/float, driven by three transition-only synced values on the pig. */
final class CitizenFishingVisual {
    private static final ResourceLocation FLOAT=new ResourceLocation("minecraft","textures/entity/fishing_hook.png");
    private static final ResourceLocation CAST_MODEL=new ResourceLocation("minecraft","item/fishing_rod_cast");
    private static final ItemStack ROD=new ItemStack(Items.FISHING_ROD);
    private Matrix4f origin;
    private Vector3f tip;
    void begin(PoseStack pose){origin=new Matrix4f(pose.last().pose());tip=null;}
    private static float elapsed(PigVillager pig,float partial){return Math.max(0,pig.level().getGameTime()-pig.fishingStart()+partial);}
    void rod(PigVillager pig,CreamPigModel model,PoseStack pose,MultiBufferSource buffers,int light,float partial){
        if(pig.fishingTarget()==null||!pig.isAlive()||pig.isSleeping())return;
        float age=elapsed(pig,partial);
        float swing=pig.fishingReeling()?-25*Mth.sin(Mth.clamp(age/12,0,1)*Mth.PI):age<8?-55*Mth.sin(age/8*Mth.PI):age<16?20*Mth.sin((age-8)/8*Mth.PI):0;
        pose.pushPose();model.mouthPose(pose);pose.scale(1.65F,1.65F,1.65F);
        pose.mulPose(Axis.YP.rotationDegrees(-90));pose.mulPose(Axis.ZP.rotationDegrees(swing));
        // The rod pivots at the pig's mouth.
        pose.translate(-.35,.35,0);
        var minecraft=Minecraft.getInstance();
        minecraft.getItemRenderer().render(ROD,ItemDisplayContext.FIXED,false,pose,buffers,light,OverlayTexture.NO_OVERLAY,minecraft.getModelManager().getModel(CAST_MODEL));
        tip=new Matrix4f(origin).invert().mul(pose.last().pose()).transformPosition(new Vector3f(-.42F,.42F,0));
        pose.popPose();
    }
    void line(PigVillager pig,PoseStack pose,MultiBufferSource buffers,int light,float partial){
        if(tip==null||pig.fishingTarget()==null)return;
        Vec3 position=new Vec3(Mth.lerp(partial,pig.xo,pig.getX()),Mth.lerp(partial,pig.yo,pig.getY()),Mth.lerp(partial,pig.zo,pig.getZ()));
        Vec3 target=CitizenFishing.floatPosition(pig.fishingTarget()).subtract(position);
        float age=elapsed(pig,partial),progress=Mth.clamp(age/(pig.fishingReeling()?12:16),0,1);
        Vector3f end=new Vector3f((float)target.x,(float)target.y,(float)target.z);
        if(pig.fishingReeling())end.lerp(tip,progress).add(0,.25F*Mth.sin(progress*Mth.PI),0);
        else if(progress<1)end=new Vector3f(tip).lerp(end,progress).add(0,.65F*Mth.sin(progress*Mth.PI),0);
        else end.add(0,.025F*Mth.sin(age*.25F),0);
        var line=buffers.getBuffer(RenderType.lines());
        for(int i=0;i<24;i++){
            float a=i/24F,b=(i+1)/24F;
            var from=new Vector3f(tip).lerp(end,a).add(0,-.2F*Mth.sin(a*Mth.PI),0);
            var to=new Vector3f(tip).lerp(end,b).add(0,-.2F*Mth.sin(b*Mth.PI),0);
            var normal=new Vector3f(to).sub(from).normalize();
            line.vertex(pose.last().pose(),from.x,from.y,from.z).color(35,28,25,255).normal(pose.last().normal(),normal.x,normal.y,normal.z).endVertex();
            line.vertex(pose.last().pose(),to.x,to.y,to.z).color(35,28,25,255).normal(pose.last().normal(),normal.x,normal.y,normal.z).endVertex();
        }
        pose.pushPose();pose.translate(end.x,end.y,end.z);
        pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());pose.scale(.28F,.28F,.28F);
        var vertices=buffers.getBuffer(RenderType.entityCutoutNoCull(FLOAT));
        vertex(vertices,pose,-.5F,-.5F,0,1,light);vertex(vertices,pose,.5F,-.5F,1,1,light);
        vertex(vertices,pose,.5F,.5F,1,0,light);vertex(vertices,pose,-.5F,.5F,0,0,light);
        pose.popPose();
    }
    private static void vertex(VertexConsumer v,PoseStack p,float x,float y,float u,float w,int light){
        v.vertex(p.last().pose(),x,y,0).color(255,255,255,255).uv(u,w).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(p.last().normal(),0,1,0).endVertex();
    }
}
