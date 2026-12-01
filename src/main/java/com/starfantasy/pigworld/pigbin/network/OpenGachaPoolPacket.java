package com.starfantasy.pigworld.pigbin.network;

import com.starfantasy.pigworld.pigbin.block.BigPigBinBlockEntity;
import com.starfantasy.pigworld.pigbin.config.PigBinConfig;
import com.starfantasy.pigworld.pigbin.data.PigBinData;
import com.starfantasy.pigworld.pigbin.gacha.GachaReward;
import com.starfantasy.pigworld.pigbin.menu.BigPigBinGachaPoolMenu;
import com.starfantasy.pigworld.pigbin.menu.BigPigBinGachaRatesMenu;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkHooks;

public final class OpenGachaPoolPacket {
    private final BlockPos pos;
    private final int rarity;

    public OpenGachaPoolPacket(BlockPos pos, int rarity) {
        this.pos = pos;
        this.rarity = Math.max(1, Math.min(4, rarity));
    }

    public static void encode(OpenGachaPoolPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBlockPos(packet.pos);
        buffer.writeVarInt(packet.rarity);
    }

    public static OpenGachaPoolPacket decode(FriendlyByteBuf buffer) {
        return new OpenGachaPoolPacket(buffer.readBlockPos(), buffer.readVarInt());
    }

    public static void handle(OpenGachaPoolPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || !isOpenAt(player, packet.pos)) {
                return;
            }

            BlockEntity blockEntity = player.level().getBlockEntity(packet.pos);
            if (!(blockEntity instanceof BigPigBinBlockEntity bin) || !bin.isOwner(player)) {
                return;
            }

            PigBinData data = PigBinData.get(player.server);
            List<GachaReward> rewards = mergedRewards(data, player, packet.rarity);
            ResourceLocation targetItem = null;
            int targetCounter = 0;
            int targetRequiredHits = PigBinConfig.gachaTargetRequiredHits();
            if (packet.rarity == 4) {
                targetItem = data.gachaTargetItem(player.getUUID());
                if (targetItem != null && findReward(rewards, targetItem) == null) {
                    data.clearGachaTarget(player.getUUID());
                    targetItem = null;
                }
                targetCounter = data.gachaTargetCounter(player.getUUID());
            }
            ResourceLocation menuTargetItem = targetItem;
            int menuTargetCounter = targetCounter;
            NetworkHooks.openScreen(
                    player,
                    new SimpleMenuProvider(
                            (containerId, inventory, menuPlayer) -> new BigPigBinGachaPoolMenu(containerId, inventory, bin, packet.rarity, rewards, menuTargetItem, menuTargetCounter, targetRequiredHits),
                            Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_pool_title",
                                    Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_rarity_" + packet.rarity))
                    ),
                    buffer -> {
                        buffer.writeBlockPos(packet.pos);
                        buffer.writeVarInt(packet.rarity);
                        buffer.writeVarInt(rewards.size());
                        for (GachaReward reward : rewards) {
                            buffer.writeResourceLocation(reward.itemId());
                            buffer.writeVarInt(reward.count());
                        }
                        buffer.writeBoolean(menuTargetItem != null);
                        if (menuTargetItem != null) {
                            buffer.writeResourceLocation(menuTargetItem);
                        }
                        buffer.writeVarInt(menuTargetCounter);
                        buffer.writeVarInt(targetRequiredHits);
                    }
            );
        });
        context.setPacketHandled(true);
    }

    private static boolean isOpenAt(ServerPlayer player, BlockPos pos) {
        if (player.containerMenu instanceof BigPigBinGachaRatesMenu menu) {
            return menu.pos().equals(pos);
        }
        if (player.containerMenu instanceof BigPigBinGachaPoolMenu menu) {
            return menu.pos().equals(pos);
        }
        return false;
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
