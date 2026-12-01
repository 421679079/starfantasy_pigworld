package com.starfantasy.pigworld.pigbin.network;

import com.starfantasy.pigworld.pigbin.config.PigBinConfig;
import com.starfantasy.pigworld.pigbin.data.PigBinData;
import com.starfantasy.pigworld.pigbin.event.PigBinActivityAdvancements;
import com.starfantasy.pigworld.pigbin.menu.BigPigBinShopMenu;
import com.starfantasy.pigworld.pigbin.registry.PigBinRegistry;
import com.starfantasy.pigworld.pigbin.shop.ShopEntry;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;

public final class ShopBuyPacket {
    private final BlockPos pos;
    private final String tabId;
    private final int entryIndex;
    private final int bundles;
    private final long shopRevision;

    public ShopBuyPacket(BlockPos pos, String tabId, int entryIndex, int bundles, long shopRevision) {
        this.pos = pos;
        this.tabId = tabId;
        this.entryIndex = entryIndex;
        this.bundles = bundles;
        this.shopRevision = shopRevision;
    }

    public static void encode(ShopBuyPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBlockPos(packet.pos);
        buffer.writeUtf(packet.tabId);
        buffer.writeVarInt(packet.entryIndex);
        buffer.writeVarInt(packet.bundles);
        buffer.writeVarLong(packet.shopRevision);
    }

    public static ShopBuyPacket decode(FriendlyByteBuf buffer) {
        return new ShopBuyPacket(buffer.readBlockPos(), buffer.readUtf(128), buffer.readVarInt(), buffer.readVarInt(), buffer.readVarLong());
    }

    public static void handle(ShopBuyPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> handleOnServer(packet, context.getSender()));
        context.setPacketHandled(true);
    }

    static void handleOnServer(ShopBuyPacket packet, ServerPlayer player) {
        if (player == null || !isOpenAt(player, packet.pos)) {
            return;
        }
        BlockEntity blockEntity = player.level().getBlockEntity(packet.pos);
        if (!(blockEntity instanceof com.starfantasy.pigworld.pigbin.block.BigPigBinBlockEntity bin) || !bin.isOwner(player)) {
            return;
        }

        PigBinData data = PigBinData.get(player.server);
        if (packet.shopRevision != data.shopRevision(player.getUUID())) {
            PigBinNetwork.syncConfigTo(player);
            player.displayClientMessage(Component.translatable("message.starfantasy_pigworld.big_pig_bin.shop_changed"), true);
            return;
        }
        ShopEntry entry = data.shopTabs(player.getUUID()).stream()
                .filter(tab -> tab.id().equals(packet.tabId))
                .filter(tab -> packet.entryIndex >= 0 && packet.entryIndex < tab.entries().size())
                .map(tab -> tab.entries().get(packet.entryIndex)).findFirst().orElse(null);
        if (entry == null) {
            player.displayClientMessage(Component.translatable("message.starfantasy_pigworld.big_pig_bin.shop_missing"), true);
            return;
        }

        if (packet.bundles < 1 || packet.bundles > 999 || entry.createStack(1).isEmpty()) return;
        int bundles = packet.bundles;
        if (entry.priceUnits() > Long.MAX_VALUE / bundles || entry.unitCount() > Integer.MAX_VALUE / bundles) return;
        long cost = entry.priceUnits() * bundles;
        if (!data.withdraw(player.getUUID(), cost)) {
            player.displayClientMessage(Component.translatable("message.starfantasy_pigworld.big_pig_bin.insufficient"), true);
            return;
        }

        give(player, entry, bundles);
        PigBinActivityAdvancements.purchased(player);
        player.playNotifySound(PigBinRegistry.BUY.get(), SoundSource.PLAYERS, 0.8F, 1.0F);
        player.displayClientMessage(Component.translatable("message.starfantasy_pigworld.big_pig_bin.shop_bought", PigBinConfig.formatMoney(cost)), true);
    }

    private static boolean isOpenAt(ServerPlayer player, BlockPos pos) {
        if (player.containerMenu instanceof BigPigBinShopMenu menu) {
            return menu.pos().equals(pos) && menu.stillValid(player);
        }
        return false;
    }

    private static void give(ServerPlayer player, ShopEntry entry, int bundles) {
        int remaining = entry.unitCount() * bundles;
        while (remaining > 0) {
            ItemStack stack = entry.createStack(1);
            if (stack.isEmpty()) {
                return;
            }
            int moved = Math.min(stack.getMaxStackSize(), remaining);
            stack.setCount(moved);
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
            remaining -= moved;
        }
    }
}
