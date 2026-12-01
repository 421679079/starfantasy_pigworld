package com.starfantasy.pigworld.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.pigworld.PigWorldMod;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Pig;

public final class SpecialPigRenderer extends MobRenderer<Pig,CreamPigModel> {
    private final int kind;
    private final ResourceLocation texture;
    private static final ResourceLocation[] APOCALYPTIUM_FRAMES=new ResourceLocation[32];
    static {for(int i=0;i<APOCALYPTIUM_FRAMES.length;i++)APOCALYPTIUM_FRAMES[i]=PigWorldMod.id("textures/entity/apocalyptium/frame_"+i+".png");}
    public SpecialPigRenderer(EntityRendererProvider.Context context,int kind){
        super(context,new CreamPigModel(kind),.45F);this.kind=kind;
        var mineral=com.starfantasy.pigworld.PigMineral.forRender(kind);
        String name=kind==12?"zombie_pig":kind==11?"qunyou_apocalyptium":kind==1?"qunyou_rainbow":kind==3?"qunyou_flying":mineral!=null?mineral.id:"qunyou";
        texture=PigWorldMod.id("textures/entity/"+name+".png");
    }
    @Override public ResourceLocation getTextureLocation(Pig pig){return kind==11?APOCALYPTIUM_FRAMES[Math.floorMod(pig.tickCount/2,32)]:texture;}
    @Override protected void scale(Pig pig,PoseStack pose,float partial){float scale=kind==3?1:CreamPigModel.babyScale(pig);pose.scale(scale,scale,scale);}
    @Override protected float getFlipDegrees(Pig pig){return 0;}
    @Override public RenderType getRenderType(Pig pig,boolean visible,boolean translucent,boolean glowing){
        // The cutout pass writes depth and hides interior expression planes.
        if(kind!=3&&visible)return RenderType.entityCutoutNoCull(getTextureLocation(pig));
        return super.getRenderType(pig,visible,translucent,glowing);
    }
}
