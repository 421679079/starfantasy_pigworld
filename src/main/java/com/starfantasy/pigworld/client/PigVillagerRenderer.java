package com.starfantasy.pigworld.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.starfantasy.pigworld.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.ItemDisplayContext;

public final class PigVillagerRenderer extends MobRenderer<Pig,CreamPigModel> {
    private static final ResourceLocation TEXTURE=PigWorldMod.id("textures/entity/qunyou_villager.png");
    private final CitizenFishingVisual fishingVisual=new CitizenFishingVisual();
    public PigVillagerRenderer(EntityRendererProvider.Context context){
        super(context,new CreamPigModel(10),.38F);
        addLayer(new RenderLayer<Pig,CreamPigModel>(this){
            @Override public void render(PoseStack pose,MultiBufferSource buffers,int light,Pig pig,float swing,float amount,float partial,float age,float yaw,float pitch){
                if(pig instanceof PigVillager citizen)fishingVisual.rod(citizen,getParentModel(),pose,buffers,light,partial);
                if(pig.getMainHandItem().isEmpty())return;pose.pushPose();getParentModel().mouthPose(pose);
                Minecraft.getInstance().getItemRenderer().renderStatic(pig.getMainHandItem(),ItemDisplayContext.FIXED,light,OverlayTexture.NO_OVERLAY,pose,buffers,pig.level(),pig.getId());pose.popPose();
            }
        });
    }
    @Override public ResourceLocation getTextureLocation(Pig pig){return TEXTURE;}
    @Override protected void scale(Pig pig,PoseStack pose,float partial){float s=.85F*CreamPigModel.babyScale(pig);pose.scale(s,s,s);}
    @Override protected float getFlipDegrees(Pig pig){return 0;}
    @Override protected void setupRotations(Pig pig,PoseStack pose,float age,float yaw,float partial){
        if(pig.isSleeping()){pose.mulPose(Axis.YP.rotationDegrees(180-yaw));return;}
        super.setupRotations(pig,pose,age,yaw,partial);
        if(pig instanceof PigVillager citizen&&citizen.working()==4&&pig.isAlive()){
            pose.translate(Math.sin(age*1.5)*.008,0,0);
            pose.mulPose(Axis.ZP.rotationDegrees((float)Math.sin(age*1.2)*.45F));
        }
    }
    @Override public void render(Pig pig,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){
        fishingVisual.begin(pose);
        super.render(pig,yaw,partial,pose,buffers,light);
        if(pig instanceof PigVillager citizen&&!pig.isInvisible())fishingVisual.line(citizen,pose,buffers,light,partial);
        if(!pig.isSleeping()||!pig.isAlive()||pig.isInvisible())return;
        var mc=Minecraft.getInstance();float time=(pig.tickCount+partial)/20F;
        double a=Math.toRadians(pig.yBodyRot);
        for(int i=0;i<3;i++){
            float age=(time+i*1.2F)%3.6F,u=age/3.6F,alpha=Math.min(1,Math.min(age/.22F,(3.6F-age)/.6F));
            if(alpha<.02)continue;pose.pushPose();pose.translate(-Math.sin(a)*.48,.48,Math.cos(a)*.48);
            pose.mulPose(entityRenderDispatcher.cameraOrientation());pose.translate(-.15-.7*u,.15+.8*u,0);
            float s=.035F*(.6F+u);pose.scale(-s,-s,s);
            mc.font.drawInBatch("z",0,0,((int)(alpha*255)<<24)|0x826A98,false,pose.last().pose(),buffers,Font.DisplayMode.NORMAL,0,light);pose.popPose();
        }
    }
}
