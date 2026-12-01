package com.starfantasy.pigworld.client;

import com.starfantasy.pigworld.PigWorldMod;
import com.starfantasy.pigworld.generator.PigGeneratorBlockEntity;
import com.starfantasy.pigworld.generator.PigGeneratorItem;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = PigWorldMod.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PigWorldClient {
    @SubscribeEvent public static void fishingModel(net.minecraftforge.client.event.ModelEvent.RegisterAdditional event){
        event.register(new net.minecraft.resources.ResourceLocation("minecraft","item/fishing_rod_cast"));
    }
    @SubscribeEvent public static void setup(net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent event){event.enqueueWork(()->{
        net.minecraft.client.gui.screens.MenuScreens.register(com.starfantasy.pigworld.VillagerMenus.GAME_TABLE.get(), LinkScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(com.starfantasy.pigworld.VillagerMenus.MEMORY_TABLE.get(), MemoryScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(com.starfantasy.pigworld.VillagerMenus.TRIPLE_TABLE.get(), TripleScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(com.starfantasy.pigworld.VillagerMenus.HIDE_PIG_TABLE.get(), HidePigScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(com.starfantasy.pigworld.VillagerMenus.MERGE_PIG_TABLE.get(), MergePigScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(com.starfantasy.pigworld.VillagerMenus.WHACK_PIG_TABLE.get(), WhackPigScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(com.starfantasy.pigworld.VillagerMenus.BIG_PIG.get(),BigPigScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(com.starfantasy.pigworld.VillagerMenus.BACKPACK.get(),CitizenBackpackScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(com.starfantasy.pigworld.VillagerMenus.ALCHEMY.get(),AlchemyScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(com.starfantasy.pigworld.VillagerMenus.PIG_GENERATOR.get(),PigGeneratorScreen::new);
    });}
    @SubscribeEvent public static void blockEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(PigGeneratorBlockEntity.TYPE.get(), PigGeneratorRenderer::new);
    }
    @SubscribeEvent public static void tooltipComponents(RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(PigGeneratorItem.EntityPreview.class, PigGeneratorTooltip::create);
    }
    @SubscribeEvent public static void effects(RegisterDimensionSpecialEffectsEvent event) {
        event.register(PigWorldMod.id("pigworld"), new DimensionSpecialEffects(168, true, DimensionSpecialEffects.SkyType.NORMAL, false, false) {
            @Override public Vec3 getBrightnessDependentFogColor(Vec3 color, float daylight) {
                return color.multiply(daylight * 0.94 + 0.06, daylight * 0.94 + 0.06, daylight * 0.91 + 0.09);
            }
            @Override public boolean isFoggyAt(int x, int z) { return false; }
        });
    }
}
