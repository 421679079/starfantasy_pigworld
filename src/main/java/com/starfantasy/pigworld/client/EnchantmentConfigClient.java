package com.starfantasy.pigworld.client;

import com.starfantasy.pigworld.PigWorldMod;
import com.starfantasy.pigworld.enchantment.EnchantmentConfig;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = PigWorldMod.ID, value = Dist.CLIENT)
public final class EnchantmentConfigClient {
    @SubscribeEvent
    public static void onDisconnect(ClientPlayerNetworkEvent.LoggingOut event) {
        EnchantmentConfig.clearServerValues();
    }

    private EnchantmentConfigClient() {}
}
