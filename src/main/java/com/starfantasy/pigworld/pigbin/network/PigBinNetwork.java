package com.starfantasy.pigworld.pigbin.network;

import com.starfantasy.pigworld.pigbin.PigBinModule;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class PigBinNetwork {
    private static final String PROTOCOL = "12";
    private static int packetId;
    public static SimpleChannel channel;

    private PigBinNetwork() {
    }

    public static void register() {
        channel = NetworkRegistry.newSimpleChannel(
                new ResourceLocation(PigBinModule.MOD_ID, "pig_bin"),
                () -> PROTOCOL,
                PROTOCOL::equals,
                PROTOCOL::equals
        );
        channel.registerMessage(packetId++, BankActionPacket.class, BankActionPacket::encode, BankActionPacket::decode, BankActionPacket::handle);
        channel.registerMessage(packetId++, OpenShopPacket.class, OpenShopPacket::encode, OpenShopPacket::decode, OpenShopPacket::handle);
        channel.registerMessage(packetId++, OpenGachaPacket.class, OpenGachaPacket::encode, OpenGachaPacket::decode, OpenGachaPacket::handle);
        channel.registerMessage(packetId++, OpenBigPigBinPacket.class, OpenBigPigBinPacket::encode, OpenBigPigBinPacket::decode, OpenBigPigBinPacket::handle);
        channel.registerMessage(packetId++, ShopBuyPacket.class, ShopBuyPacket::encode, ShopBuyPacket::decode, ShopBuyPacket::handle);
        channel.registerMessage(packetId++, GachaRollPacket.class, GachaRollPacket::encode, GachaRollPacket::decode, GachaRollPacket::handle);
        channel.registerMessage(packetId++, GachaResultPacket.class, GachaResultPacket::encode, GachaResultPacket::decode, GachaResultPacket::handle);
        channel.registerMessage(packetId++, OpenGachaHistoryPacket.class, OpenGachaHistoryPacket::encode, OpenGachaHistoryPacket::decode, OpenGachaHistoryPacket::handle);
        channel.registerMessage(packetId++, OpenGachaRatesPacket.class, OpenGachaRatesPacket::encode, OpenGachaRatesPacket::decode, OpenGachaRatesPacket::handle);
        channel.registerMessage(packetId++, OpenGachaPoolPacket.class, OpenGachaPoolPacket::encode, OpenGachaPoolPacket::decode, OpenGachaPoolPacket::handle);
        channel.registerMessage(packetId++, GachaTargetPacket.class, GachaTargetPacket::encode, GachaTargetPacket::decode, GachaTargetPacket::handle);
        channel.registerMessage(packetId++, GachaTargetSyncPacket.class, GachaTargetSyncPacket::encode, GachaTargetSyncPacket::decode, GachaTargetSyncPacket::handle);
        channel.registerMessage(packetId++, ConfigSyncPacket.class, ConfigSyncPacket::encode, ConfigSyncPacket::decode, ConfigSyncPacket::handle);
        channel.registerMessage(packetId++, InflationSyncPacket.class, InflationSyncPacket::encode, InflationSyncPacket::decode, InflationSyncPacket::handle);
    }

    public static void syncConfigTo(ServerPlayer player) {
        channel.send(PacketDistributor.PLAYER.with(() -> player), ConfigSyncPacket.current(player));
    }

    public static void syncConfigToAll(MinecraftServer server) {
        if (server.getPlayerCount() <= 0) {
            return;
        }
        server.getPlayerList().getPlayers().forEach(PigBinNetwork::syncConfigTo);
    }

    public static void syncInflationTo(ServerPlayer player, BlockPos pos, Map<ResourceLocation, Integer> percents) {
        channel.send(PacketDistributor.PLAYER.with(() -> player), new InflationSyncPacket(pos, percents));
    }
}
