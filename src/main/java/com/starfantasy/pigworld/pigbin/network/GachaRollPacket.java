package com.starfantasy.pigworld.pigbin.network;

import com.starfantasy.pigworld.pigbin.block.BigPigBinBlockEntity;
import com.starfantasy.pigworld.pigbin.config.PigBinConfig;
import com.starfantasy.pigworld.pigbin.data.PigBinData;
import com.starfantasy.pigworld.pigbin.event.PigBinActivityAdvancements;
import com.starfantasy.pigworld.pigbin.gacha.GachaReward;
import com.starfantasy.pigworld.pigbin.gacha.GachaRollResult;
import com.starfantasy.pigworld.pigbin.menu.BigPigBinGachaMenu;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

public final class GachaRollPacket {
    private final BlockPos pos;
    private final int rolls;

    public GachaRollPacket(BlockPos pos, int rolls) {
        this.pos = pos;
        this.rolls = rolls;
    }

    public static void encode(GachaRollPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBlockPos(packet.pos);
        buffer.writeVarInt(packet.rolls);
    }

    public static GachaRollPacket decode(FriendlyByteBuf buffer) {
        return new GachaRollPacket(buffer.readBlockPos(), buffer.readVarInt());
    }

    public static void handle(GachaRollPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> handleOnServer(packet, context.getSender()));
        context.setPacketHandled(true);
    }

    static void handleOnServer(GachaRollPacket packet, ServerPlayer player) {
        if (player == null || !(player.containerMenu instanceof BigPigBinGachaMenu menu) || !menu.pos().equals(packet.pos)) {
            return;
        }

        BlockEntity blockEntity = player.level().getBlockEntity(packet.pos);
        if (!(blockEntity instanceof BigPigBinBlockEntity bin) || !bin.isOwner(player)) {
            return;
        }

        int rolls = packet.rolls == 10 ? 10 : 1;
        long cost = PigBinConfig.gachaSingleCost() * rolls;
        PigBinData data = PigBinData.get(player.server);
        if (!data.withdraw(player.getUUID(), cost)) {
            player.displayClientMessage(Component.translatable("message.starfantasy_pigworld.big_pig_bin.insufficient"), true);
            return;
        }

        List<GachaRollResult> results = new ArrayList<>();
        RandomSource random = player.getRandom();
        int highestPityRarity = 0;
        for (int i = 0; i < rolls; i++) {
            RarityRoll rarityRoll = rollRarity(data, player, random);
            int rarity = rarityRoll.rarity();
            highestPityRarity = Math.max(highestPityRarity, rarityRoll.pityRarity());
            GachaReward reward = rollReward(data, player, rarity, random);
            GachaRollResult result = new GachaRollResult(rarity, reward.itemId(), reward.count());
            data.recordGachaResult(player.getUUID(), rarity);
            if (rarity == 4) {
                data.recordLegendaryTargetResult(player.getUUID(), reward.itemId());
            }
            give(player, result);
            results.add(result);
        }

        PigBinActivityAdvancements.rolled(player, results, highestPityRarity);
        PigBinNetwork.channel.send(PacketDistributor.PLAYER.with(() -> player), new GachaResultPacket(packet.pos, results, highestPityRarity));
    }

    private static RarityRoll rollRarity(PigBinData data, ServerPlayer player, RandomSource random) {
        int minimum = 1;
        int pityRarity = 0;
        for (int rarity = 4; rarity >= 1; rarity--) {
            int pity = PigBinConfig.gachaPity(rarity);
            if (pity > 0 && data.gachaPityCounter(player.getUUID(), rarity) + 1 >= pity) {
                minimum = rarity;
                pityRarity = rarity;
                break;
            }
        }

        int totalWeight = 0;
        for (int rarity = minimum; rarity <= 4; rarity++) {
            totalWeight += Math.max(0, PigBinConfig.gachaWeight(rarity));
        }
        if (totalWeight <= 0) {
            return new RarityRoll(minimum, pityRarity);
        }

        int value = random.nextInt(totalWeight);
        for (int rarity = minimum; rarity <= 4; rarity++) {
            value -= Math.max(0, PigBinConfig.gachaWeight(rarity));
            if (value < 0) {
                return new RarityRoll(rarity, pityRarity);
            }
        }
        return new RarityRoll(minimum, pityRarity);
    }

    private static GachaReward rollReward(PigBinData data, ServerPlayer player, int rarity, RandomSource random) {
        List<GachaReward> rewards = mergedRewards(data, player, rarity);
        if (rarity == 4) {
            ResourceLocation targetItem = data.gachaTargetItem(player.getUUID());
            if (targetItem != null) {
                GachaReward targetReward = findReward(rewards, targetItem);
                if (targetReward == null) {
                    data.clearGachaTarget(player.getUUID());
                } else if (data.gachaTargetCounter(player.getUUID()) + 1 >= PigBinConfig.gachaTargetRequiredHits()) {
                    return targetReward;
                }
            }
        }
        return rewards.get(random.nextInt(rewards.size()));
    }

    private static GachaReward findReward(List<GachaReward> rewards, ResourceLocation itemId) {
        for (GachaReward reward : rewards) {
            if (reward.itemId().equals(itemId)) {
                return reward;
            }
        }
        return null;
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

    private static void give(ServerPlayer player, GachaRollResult result) {
        int remaining = result.count();
        while (remaining > 0) {
            ItemStack template = result.createStack();
            if (template.isEmpty()) {
                return;
            }
            int moved = Math.min(template.getMaxStackSize(), remaining);
            template.setCount(moved);
            if (!player.getInventory().add(template)) {
                player.drop(template, false);
            }
            remaining -= moved;
        }
    }

    private static final class RarityRoll {
        private final int rarity;
        private final int pityRarity;

        private RarityRoll(int rarity, int pityRarity) {
            this.rarity = rarity;
            this.pityRarity = pityRarity;
        }

        private int rarity() {
            return rarity;
        }

        private int pityRarity() {
            return pityRarity;
        }
    }
}
