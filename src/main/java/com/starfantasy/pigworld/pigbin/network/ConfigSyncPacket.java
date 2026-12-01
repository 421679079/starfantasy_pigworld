package com.starfantasy.pigworld.pigbin.network;

import com.starfantasy.pigworld.pigbin.config.PigBinConfig;
import com.starfantasy.pigworld.pigbin.config.SyncedPigBinConfig;
import com.starfantasy.pigworld.pigbin.data.PigBinData;
import net.minecraft.server.level.ServerPlayer;
import com.starfantasy.pigworld.pigbin.shop.ShopEntry;
import com.starfantasy.pigworld.pigbin.shop.ShopTab;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkEvent;

public final class ConfigSyncPacket {
    private final long unitsPerCoin;
    private final long gachaSingleCost;
    private final int maxBinsPerPlayer;
    private final int inflationDecreasePercentPerRepeat;
    private final int inflationMinimumPricePercent;
    private final Map<ResourceLocation, Long> sellPrices;
    private final List<ShopTab> shopTabs;
    private long shopRevision;

    public ConfigSyncPacket(long unitsPerCoin, long gachaSingleCost, int maxBinsPerPlayer, int inflationDecreasePercentPerRepeat, int inflationMinimumPricePercent, Map<ResourceLocation, Long> sellPrices, List<ShopTab> shopTabs) {
        this.unitsPerCoin = unitsPerCoin;
        this.gachaSingleCost = gachaSingleCost;
        this.maxBinsPerPlayer = maxBinsPerPlayer;
        this.inflationDecreasePercentPerRepeat = inflationDecreasePercentPerRepeat;
        this.inflationMinimumPricePercent = inflationMinimumPricePercent;
        this.sellPrices = new LinkedHashMap<>(sellPrices);
        this.shopTabs = new ArrayList<>(shopTabs);
    }

    public static ConfigSyncPacket current(ServerPlayer player) {
        PigBinData data = PigBinData.get(player.server);
        ConfigSyncPacket packet = new ConfigSyncPacket(PigBinConfig.unitsPerCoin(), PigBinConfig.gachaSingleCost(), PigBinConfig.maxBinsPerPlayer(), PigBinConfig.inflationDecreasePercentPerRepeat(), PigBinConfig.inflationMinimumPricePercent(), PigBinConfig.sellPrices(), data.shopTabs(player.getUUID()));
        packet.shopRevision = data.nextShopRevision(player.getUUID());
        return packet;
    }

    public static void encode(ConfigSyncPacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarLong(packet.shopRevision);
        buffer.writeVarLong(packet.unitsPerCoin);
        buffer.writeVarLong(packet.gachaSingleCost);
        buffer.writeVarInt(packet.maxBinsPerPlayer);
        buffer.writeVarInt(packet.inflationDecreasePercentPerRepeat);
        buffer.writeVarInt(packet.inflationMinimumPricePercent);
        buffer.writeVarInt(packet.sellPrices.size());
        for (Map.Entry<ResourceLocation, Long> entry : packet.sellPrices.entrySet()) {
            buffer.writeResourceLocation(entry.getKey());
            buffer.writeVarLong(entry.getValue());
        }

        buffer.writeVarInt(packet.shopTabs.size());
        for (ShopTab tab : packet.shopTabs) {
            buffer.writeUtf(tab.id());
            buffer.writeUtf(tab.name());
            buffer.writeVarInt(tab.entries().size());
            for (ShopEntry entry : tab.entries()) {
                buffer.writeNbt(entry.save());
            }
        }
    }

    public static ConfigSyncPacket decode(FriendlyByteBuf buffer) {
        long shopRevision = buffer.readVarLong();
        long unitsPerCoin = buffer.readVarLong();
        long gachaSingleCost = buffer.readVarLong();
        int maxBinsPerPlayer = buffer.readVarInt();
        int inflationDecreasePercentPerRepeat = buffer.readVarInt();
        int inflationMinimumPricePercent = buffer.readVarInt();
        int sellPriceCount = buffer.readVarInt();
        Map<ResourceLocation, Long> sellPrices = new LinkedHashMap<>();
        for (int i = 0; i < sellPriceCount; i++) {
            sellPrices.put(buffer.readResourceLocation(), buffer.readVarLong());
        }

        int tabCount = buffer.readVarInt();
        List<ShopTab> shopTabs = new ArrayList<>();
        for (int i = 0; i < tabCount; i++) {
            String id = buffer.readUtf(128);
            String name = buffer.readUtf(256);
            int entryCount = buffer.readVarInt();
            List<ShopEntry> entries = new ArrayList<>();
            for (int j = 0; j < entryCount; j++) {
                entries.add(ShopEntry.load(buffer.readNbt()));
            }
            shopTabs.add(new ShopTab(id, name, entries));
        }
        ConfigSyncPacket packet = new ConfigSyncPacket(unitsPerCoin, gachaSingleCost, maxBinsPerPlayer, inflationDecreasePercentPerRepeat, inflationMinimumPricePercent, sellPrices, shopTabs);
        packet.shopRevision = shopRevision;
        return packet;
    }

    public static void handle(ConfigSyncPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        if (context.getDirection().getReceptionSide().isClient()) {
            context.enqueueWork(() -> {
                SyncedPigBinConfig.apply(packet.unitsPerCoin, packet.gachaSingleCost, packet.maxBinsPerPlayer, packet.inflationDecreasePercentPerRepeat, packet.inflationMinimumPricePercent, packet.sellPrices, packet.shopTabs);
                SyncedPigBinConfig.setShopRevision(packet.shopRevision);
            });
        }
        context.setPacketHandled(true);
    }
}
