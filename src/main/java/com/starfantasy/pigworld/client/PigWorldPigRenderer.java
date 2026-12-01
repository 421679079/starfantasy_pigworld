package com.starfantasy.pigworld.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.pigworld.PigWorldMod;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Pig;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=PigWorldMod.ID,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class PigWorldPigRenderer extends PigRenderer {
    private final CreamRenderer cream;
    public PigWorldPigRenderer(EntityRendererProvider.Context context) { super(context);cream=new CreamRenderer(context); }
    public static boolean usesCream(Pig pig) { return pig.level().dimension().equals(PigWorldMod.WORLD)||com.starfantasy.pigworld.BigPigFeeding.styled(pig); }
    @SubscribeEvent public static void overlays(net.minecraftforge.client.event.RegisterGuiOverlaysEvent event){event.registerAboveAll("cosmos_descent_title",CosmosDescentTitle::render);}
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(com.starfantasy.pigworld.PigWorldEntities.COSMOS.get(),CosmosPigRenderer::new);
        event.registerEntityRenderer(com.starfantasy.pigworld.PigWorldEntities.ZOMBIE.get(),ctx->new SpecialPigRenderer(ctx,12));
        event.registerEntityRenderer(com.starfantasy.pigworld.PigWorldEntities.VILLAGER.get(),PigVillagerRenderer::new);
        event.registerEntityRenderer(net.minecraft.world.entity.EntityType.PIG,PigWorldPigRenderer::new);
        event.registerEntityRenderer(com.starfantasy.pigworld.PigWorldEntities.RAINBOW.get(),ctx->new SpecialPigRenderer(ctx,1));
        event.registerEntityRenderer(com.starfantasy.pigworld.PigWorldEntities.GOLD.get(),ctx->new SpecialPigRenderer(ctx,2));
        event.registerEntityRenderer(com.starfantasy.pigworld.PigWorldEntities.FLYING.get(),ctx->new SpecialPigRenderer(ctx,3));
        event.registerEntityRenderer(com.starfantasy.pigworld.PigWorldEntities.APOCALYPTIUM.get(),ctx->new SpecialPigRenderer(ctx,11));
        for(var mineral:com.starfantasy.pigworld.PigMineral.values())if(mineral.renderKind!=2)
            event.registerEntityRenderer(mineral.type(),ctx->new SpecialPigRenderer(ctx,mineral.renderKind));
    }
    @Override public void render(Pig pig,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light) {
        if(usesCream(pig))cream.render(pig,yaw,partial,pose,buffers,light);
        else super.render(pig,yaw,partial,pose,buffers,light);
    }
    public CreamPigModel creamModel() { return cream.getModel(); }
    /** Inventory icons explicitly use qunyou, independent of the preview entity's dimension. */
    public void renderCreamIcon(Pig pig,float partial,PoseStack pose,MultiBufferSource buffers,int light) {
        cream.render(pig,0,partial,pose,buffers,light);
    }
    private static final class CreamRenderer extends MobRenderer<Pig,CreamPigModel> {
        private static final ResourceLocation TEXTURE=PigWorldMod.id("textures/entity/qunyou.png");
        CreamRenderer(EntityRendererProvider.Context context) { super(context,new CreamPigModel(),.45F); }
        @Override public ResourceLocation getTextureLocation(Pig pig) { return TEXTURE; }
        @Override protected void scale(Pig pig,PoseStack pose,float partial) {
            float scale=CreamPigModel.babyScale(pig);pose.scale(scale,scale,scale);
        }
        @Override protected float getFlipDegrees(Pig pig) { return 0; }
    }
}
