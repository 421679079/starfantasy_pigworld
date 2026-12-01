package com.starfantasy.pigworld.pigbin.network;

import com.starfantasy.pigworld.pigbin.block.BigPigBinBlockEntity;
import com.starfantasy.pigworld.pigbin.config.PigBinConfig;
import com.starfantasy.pigworld.pigbin.data.PigBinData;
import com.starfantasy.pigworld.pigbin.gacha.GachaReward;
import com.starfantasy.pigworld.pigbin.menu.BigPigBinGachaPoolMenu;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

public final class GachaTargetPacket {
    private final BlockPos pos;
    private final ResourceLocation itemId;

    public GachaTargetPacket(BlockPos pos, ResourceLocation itemId) {
        this.pos = pos;
        this.itemId = itemId;
    }

    public static void encode(GachaTargetPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBlockPos(packet.pos);
        buffer.writeResourceLocation(packet.itemId);
    }

    public static GachaTargetPacket decode(FriendlyByteBuf buffer) {
        return new GachaTargetPacket(buffer.readBlockPos(), buffer.readResourceLocation());
    }

    public static void handle(GachaTargetPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || !(player.containerMenu instanceof BigPigBinGachaPoolMenu menu) || !menu.pos().equals(packet.pos) || menu.rarity() != 4) {
                return;
            }

            BlockEntity blockEntity = player.level().getBlockEntity(packet.pos);
            if (!(blockEntity instanceof BigPigBinBlockEntity bin) || !bin.isOwner(player)) {
                return;
            }

            PigBinData data = PigBinData.get(player.server);
            List<GachaReward> rewards = mergedRewards(data, player, 4);
            if (findReward(rewards, packet.itemId) == null) {
                return;
            }

            ResourceLocation currentTarget = data.gachaTargetItem(player.getUUID());
            if (packet.itemId.equals(currentTarget)) {
                data.clearGachaTarget(player.getUUID());
            } else {
                data.setGachaTarget(player.getUUID(), packet.itemId);
            }

            ResourceLocation targetItem = data.gachaTargetItem(player.getUUID());
            int targetCounter = data.gachaTargetCounter(player.getUUID());
            int targetRequiredHits = PigBinConfig.gachaTargetRequiredHits();
            menu.updateTarget(targetItem, targetCounter, targetRequiredHits);
            PigBinNetwork.channel.send(PacketDistributor.PLAYER.with(() -> player), new GachaTargetSyncPacket(packet.pos, targetItem, targetCounter, targetRequiredHits));
        });
        context.setPacketHandled(true);
    }

    private static List<GachaReward> mergedRewards(PigBinData data, ServerPlayer player, int rarity) {
        Map<ResourceLocation, GachaReward> rewards = new LinkedHashMap<>();
        for (GachaReward reward : PigBinConfig.gachaRewards(rarity)) {
            rewards.putIfAbsent(reward.itemId(), reward);
        }
        for (ResourceLocation itemId : data.gachaExtraRewards(player.getUUID(), rarity)) {
            rewards.putIfAbsent(itemId, new GachaReward(itemId, 1));
        }
        return List.copyOf(rewards.values());
    }

    private static GachaReward findReward(List<GachaReward> rewards, ResourceLocation itemId) {
        for (GachaReward reward : rewards) {
            if (reward.itemId().equals(itemId)) {
                return reward;
            }
        }
        return null;
    }
}
