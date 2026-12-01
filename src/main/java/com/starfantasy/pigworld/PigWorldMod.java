package com.starfantasy.pigworld;

import com.starfantasy.pigworld.enchantment.EnchantmentConfig;
import com.starfantasy.pigworld.enchantment.EnchantmentConfigSync;
import com.starfantasy.pigworld.enchantment.PigWorldEnchantments;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(PigWorldMod.ID)
public final class PigWorldMod {
    public static final String ID = "starfantasy_pigworld";
    public static final ResourceKey<Level> WORLD = ResourceKey.create(Registries.DIMENSION, id("pigworld"));
    public static net.minecraft.network.chat.MutableComponent worldName() { return net.minecraft.network.chat.Component.translatable(WORLD.location().toLanguageKey("dimension")); }
    public static ResourceLocation id(String path) { return new ResourceLocation(ID, path); }

    public PigWorldMod() {
        PigWorldConfig.register();
        BigPigConfig.register();
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        PigWorldEnchantments.REGISTER.register(bus);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, EnchantmentConfig.SPEC, EnchantmentConfig.FILE_NAME);
        EnchantmentConfigSync.register();
        bus.addListener(EnchantmentConfigSync::onConfigReload);
        PigWorldContent.BLOCKS.register(bus);
        com.starfantasy.pigworld.accessory.AccessoryItems.register();
        com.starfantasy.pigworld.config.ItemConfig.register();
        com.starfantasy.pigworld.fluid.FluidRepulsionBlocks.register(bus);
        com.starfantasy.pigworld.fluid.FluidNetwork.register();
        PigWorldContent.ITEMS.register(bus);
        PigWorldContent.FEATURES.register(bus);
        StarSpringShelf.TYPES.register(bus);
        PigWorldContent.TABS.register(bus);
        PigWorldEntities.TYPES.register(bus);
        PigWorldParticles.TYPES.register(bus);
        StarSpringBlockEntity.TYPES.register(bus);
        com.starfantasy.pigworld.table.GameTableEntity.TYPES.register(bus);
        SeawaterFilterBlockEntity.TYPES.register(bus);
        com.starfantasy.pigworld.generator.PigGeneratorBlockEntity.TYPES.register(bus);
        PigWorldSounds.SOUNDS.register(bus);
        VillagerMenus.MENUS.register(bus);
        VillagerMenus.POIS.register(bus);
        VillageFoundationProcessor.TYPES.register(bus);
        WildernessCottageStructure.TYPES.register(bus);
        WildernessCottageStructure.PIECES.register(bus);
        VillageClearancePlacement.TYPES.register(bus);
        com.starfantasy.pigworld.pigbin.PigBinModule.register(bus);
        bus.addListener((net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent event) ->
            event.enqueueWork(() -> net.minecraft.world.level.block.ComposterBlock.COMPOSTABLES.put(
                PigWorldContent.GLOW_KELP_ITEM.get(), net.minecraft.world.level.block.ComposterBlock.COMPOSTABLES.getFloat(net.minecraft.world.item.Items.KELP))));
        FlightNetwork.register();
        AlchemyNetwork.register();
        BigPigNetwork.register();
        CosmosNetwork.register();
        com.starfantasy.pigworld.generator.PigGeneratorNetwork.register();
        bus.addListener((net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent event)->event.enqueueWork(()->net.minecraftforge.common.world.ForgeChunkManager.setForcedChunkLoadingCallback(ID,CosmosPigLifecycle::validateTickets)));
        bus.addListener(EventPriority.LOWEST, PigWorldContent::excludeFromVanillaTabs);
    }
}
