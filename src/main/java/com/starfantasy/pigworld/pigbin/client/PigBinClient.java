package com.starfantasy.pigworld.pigbin.client;

import com.starfantasy.pigworld.pigbin.config.PigBinConfig;
import com.starfantasy.pigworld.pigbin.config.SyncedPigBinConfig;
import com.starfantasy.pigworld.pigbin.registry.PigBinRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

public final class PigBinClient {
    private PigBinClient() {
    }

    public static void register() {
        PigBinClientConfig.register();
        FMLJavaModLoadingContext.get().getModEventBus().addListener(PigBinClient::clientSetup);
        MinecraftForge.EVENT_BUS.addListener(PigBinClient::itemTooltip);
        MinecraftForge.EVENT_BUS.addListener(PigBinClient::clientLoggingOut);
    }

    private static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(PigBinRegistry.BIG_PIG_BIN_MENU.get(), BigPigBinScreen::new);
            MenuScreens.register(PigBinRegistry.BIG_PIG_BIN_SHOP_MENU.get(), BigPigBinShopScreen::new);
            MenuScreens.register(PigBinRegistry.BIG_PIG_BIN_GACHA_MENU.get(), BigPigBinGachaScreen::new);
            MenuScreens.register(PigBinRegistry.BIG_PIG_BIN_GACHA_HISTORY_MENU.get(), BigPigBinGachaHistoryScreen::new);
            MenuScreens.register(PigBinRegistry.BIG_PIG_BIN_GACHA_RATES_MENU.get(), BigPigBinGachaRatesScreen::new);
            MenuScreens.register(PigBinRegistry.BIG_PIG_BIN_GACHA_POOL_MENU.get(), BigPigBinGachaPoolScreen::new);
        });
    }

    private static void itemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        long unitPrice = SyncedPigBinConfig.getSellPriceUnits(stack);
        if (unitPrice <= 0L) {
            return;
        }

        int count = Math.max(1, stack.getCount());
        long totalPrice = unitPrice * count;
        event.getToolTip().add(Component.translatable("tooltip.starfantasy_pigworld.sell_price", PigBinConfig.formatMoney(unitPrice)).withStyle(ChatFormatting.GOLD));
        event.getToolTip().add(Component.translatable("tooltip.starfantasy_pigworld.sell_total_price", PigBinConfig.formatMoney(totalPrice)).withStyle(ChatFormatting.DARK_AQUA));
    }

    private static void clientLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        SyncedPigBinConfig.clear();
        PigBinClientPacketHandler.clear();
    }
}
