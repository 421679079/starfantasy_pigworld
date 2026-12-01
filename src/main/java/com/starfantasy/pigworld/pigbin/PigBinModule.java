package com.starfantasy.pigworld.pigbin;

import com.mojang.logging.LogUtils;
import com.starfantasy.pigworld.pigbin.client.PigBinClient;
import com.starfantasy.pigworld.pigbin.config.PigBinConfig;
import com.starfantasy.pigworld.pigbin.event.PigBinEvents;
import com.starfantasy.pigworld.pigbin.network.PigBinNetwork;
import com.starfantasy.pigworld.pigbin.registry.PigBinRegistry;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import com.starfantasy.pigworld.PigWorldMod;
import net.minecraftforge.common.MinecraftForge;
import org.slf4j.Logger;

public final class PigBinModule {
    public static final String MOD_ID = PigWorldMod.ID;
    public static final long UNITS_PER_COIN = 1000L;
    public static final long MAX_MONEY = 999_999_999L;
    public static final int MAX_WITHDRAW_COINS_PER_ACTION = 2000;
    public static final Logger LOGGER = LogUtils.getLogger();

    private PigBinModule() {}

    public static void register(IEventBus modBus) {
        PigBinRegistry.register(modBus);

        PigBinConfig.load();
        PigBinNetwork.register();
        MinecraftForge.EVENT_BUS.register(PigBinEvents.class);
        DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> PigBinClient::register);
    }
}
