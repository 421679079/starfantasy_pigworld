package com.starfantasy.pigworld.pigbin.network;

import com.starfantasy.pigworld.pigbin.block.BigPigBinBlockEntity;
import com.starfantasy.pigworld.pigbin.menu.BigPigBinMenu;
import com.starfantasy.pigworld.pigbin.menu.BigPigBinShopMenu;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkHooks;

public final class OpenShopPacket {
    private final BlockPos pos;

    public OpenShopPacket(BlockPos pos) {
        this.pos = pos;
    }

    public static void encode(OpenShopPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBlockPos(packet.pos);
    }

    public static OpenShopPacket decode(FriendlyByteBuf buffer) {
        return new OpenShopPacket(buffer.readBlockPos());
    }

    public static void handle(OpenShopPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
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

            PigBinNetwork.syncConfigTo(player);
            NetworkHooks.openScreen(
                    player,
                    new SimpleMenuProvider(
                            (containerId, inventory, menuPlayer) -> new BigPigBinShopMenu(containerId, inventory, bin),
                            Component.translatable("screen.starfantasy_pigworld.big_pig_bin.shop_title")
                    ),
                    packet.pos
            );
        });
        context.setPacketHandled(true);
    }

    private static boolean isOpenAt(ServerPlayer player, BlockPos pos) {
        if (player.containerMenu instanceof BigPigBinMenu menu) {
            return menu.pos().equals(pos);
        }
        if (player.containerMenu instanceof BigPigBinShopMenu menu) {
            return menu.pos().equals(pos);
        }
        return false;
    }
}
