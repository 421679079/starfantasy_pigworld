package com.starfantasy.pigworld.pigbin.config;

import com.starfantasy.pigworld.pigbin.shop.ShopTab;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

public final class SyncedPigBinConfig {
    private static boolean active;
    private static long shopRevision;

    public static long shopRevision() { return shopRevision; }

    public static void setShopRevision(long revision) { shopRevision = revision; }
    private static long unitsPerCoin;
    private static long gachaSingleCost;
    private static int maxBinsPerPlayer;
    private static int inflationDecreasePercentPerRepeat;
    private static int inflationMinimumPricePercent;
    private static Map<ResourceLocation, Long> sellPrices = Map.of();
    private static List<ShopTab> shopTabs = List.of();

    private SyncedPigBinConfig() {
    }

    public static void apply(long syncedUnitsPerCoin, long syncedGachaSingleCost, int syncedMaxBinsPerPlayer, int syncedInflationDecreasePercentPerRepeat, int syncedInflationMinimumPricePercent, Map<ResourceLocation, Long> syncedSellPrices, List<ShopTab> syncedShopTabs) {
        active = true;
        unitsPerCoin = syncedUnitsPerCoin;
        gachaSingleCost = syncedGachaSingleCost;
        maxBinsPerPlayer = syncedMaxBinsPerPlayer;
        inflationDecreasePercentPerRepeat = syncedInflationDecreasePercentPerRepeat;
        inflationMinimumPricePercent = syncedInflationMinimumPricePercent;
        sellPrices = Collections.unmodifiableMap(new LinkedHashMap<>(syncedSellPrices));
        shopTabs = Collections.unmodifiableList(new ArrayList<>(syncedShopTabs));
    }

    public static void clear() {
        shopRevision = 0L;
        active = false;
        sellPrices = Map.of();
        shopTabs = List.of();
    }

    public static long unitsPerCoin() {
        return active ? unitsPerCoin : PigBinConfig.unitsPerCoin();
    }

    public static long gachaSingleCost() {
        return active ? gachaSingleCost : PigBinConfig.gachaSingleCost();
    }

    public static int maxBinsPerPlayer() {
        return active ? maxBinsPerPlayer : PigBinConfig.maxBinsPerPlayer();
    }

    public static boolean inflationActive() {
        if (!active) {
            return PigBinConfig.inflationActive();
        }
        return inflationDecreasePercentPerRepeat > 0 && inflationMinimumPricePercent < 100;
    }

    public static long getSellPriceUnits(ItemStack stack) {
        if (!active) {
            return PigBinConfig.getSellPriceUnits(stack);
        }
        if (stack.isEmpty()) {
            return 0L;
        }
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null) {
            return 0L;
        }
        return sellPrices.getOrDefault(id, 0L);
    }

    public static List<ShopTab> shopTabs() {
        return active ? shopTabs : PigBinConfig.shopTabs();
    }
}
