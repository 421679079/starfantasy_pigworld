package com.starfantasy.pigworld.pigbin.network;

import com.starfantasy.pigworld.pigbin.PigBinModule;
import com.starfantasy.pigworld.pigbin.config.PigBinConfig;
import com.starfantasy.pigworld.pigbin.data.PigBinData;
import com.starfantasy.pigworld.pigbin.menu.BigPigBinMenu;
import com.starfantasy.pigworld.pigbin.registry.PigBinRegistry;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

public final class BankActionPacket {
    public static final int DEPOSIT_ALL = 0;
    public static final int WITHDRAW = 1;

    private final BlockPos pos;
    private final int action;
    private final int amount;

    public BankActionPacket(BlockPos pos, int action, int amount) {
        this.pos = pos;
        this.action = action;
        this.amount = amount;
    }

    public static void encode(BankActionPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBlockPos(packet.pos);
        buffer.writeVarInt(packet.action);
        buffer.writeVarInt(packet.amount);
    }

    public static BankActionPacket decode(FriendlyByteBuf buffer) {
        return new BankActionPacket(buffer.readBlockPos(), buffer.readVarInt(), buffer.readVarInt());
    }

    public static void handle(BankActionPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || !(player.containerMenu instanceof BigPigBinMenu menu) || !menu.pos().equals(packet.pos)) {
                return;
            }

            if (packet.action == DEPOSIT_ALL) {
                depositAll(player);
            } else if (packet.action == WITHDRAW) {
                withdraw(player, packet.amount);
            }
        });
        context.setPacketHandled(true);
    }

    private static void depositAll(ServerPlayer player) {
        int count = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!stack.is(PigBinRegistry.MONEY.get())) {
                continue;
            }
            count += stack.getCount();
            stack.setCount(0);
        }
        if (count <= 0) {
            player.displayClientMessage(Component.translatable("message.starfantasy_pigworld.big_pig_bin.deposit_empty"), true);
            return;
        }
        long units = count * PigBinConfig.unitsPerCoin();
        PigBinData.get(player.server).addBalance(player.getUUID(), units, false);
        player.getInventory().setChanged();
        player.displayClientMessage(Component.translatable("message.starfantasy_pigworld.big_pig_bin.deposited", PigBinConfig.formatMoney(units)), true);
    }

    private static void withdraw(ServerPlayer player, int requestedCoins) {
        PigBinData data = PigBinData.get(player.server);
        long unitsPerCoin = PigBinConfig.unitsPerCoin();
        int maxCoins = (int) (PigBinModule.MAX_MONEY / unitsPerCoin);
        int availableCoins = (int) Math.min(maxCoins, data.balance(player.getUUID()) / unitsPerCoin);
        int coins = Math.max(0, Math.min(Math.min(availableCoins, requestedCoins), PigBinModule.MAX_WITHDRAW_COINS_PER_ACTION));
        if (coins <= 0) {
            player.displayClientMessage(Component.translatable("message.starfantasy_pigworld.big_pig_bin.insufficient"), true);
            return;
        }

        long units = coins * unitsPerCoin;
        if (!data.withdraw(player.getUUID(), units)) {
            player.displayClientMessage(Component.translatable("message.starfantasy_pigworld.big_pig_bin.insufficient"), true);
            return;
        }

        int remaining = coins;
        while (remaining > 0) {
            int moved = Math.min(64, remaining);
            ItemStack stack = new ItemStack(PigBinRegistry.MONEY.get(), moved);
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
            remaining -= moved;
        }
        player.displayClientMessage(Component.translatable("message.starfantasy_pigworld.big_pig_bin.withdrawn", coins), true);
    }
}
