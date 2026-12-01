package com.starfantasy.pigworld.pigbin.client;

import com.starfantasy.pigworld.pigbin.network.InflationSyncPacket;
import com.starfantasy.pigworld.pigbin.network.GachaTargetSyncPacket;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

public final class PigBinClientPacketHandler {
    private static final Map<BlockPos, Map<ResourceLocation, Integer>> INFLATION_CACHE = new HashMap<>();

    private PigBinClientPacketHandler() {
    }

    public static void handleInflationSync(InflationSyncPacket packet) {
        Map<ResourceLocation, Integer> percents = new LinkedHashMap<>(packet.percents());
        INFLATION_CACHE.put(packet.pos(), percents);
        if (Minecraft.getInstance().screen instanceof BigPigBinScreen screen && screen.isFor(packet.pos())) {
            screen.setInflationPercents(percents);
        }
    }

    public static void handleGachaTargetSync(GachaTargetSyncPacket packet) {
        if (Minecraft.getInstance().screen instanceof BigPigBinGachaPoolScreen screen && screen.isFor(packet.pos())) {
            screen.updateTarget(packet.targetItem(), packet.targetCounter(), packet.targetRequiredHits());
        }
    }

    public static Map<ResourceLocation, Integer> consumeInflation(BlockPos pos) {
        Map<ResourceLocation, Integer> percents = INFLATION_CACHE.remove(pos);
        return percents == null ? Map.of() : percents;
    }

    public static void clear() {
        INFLATION_CACHE.clear();
    }
}
