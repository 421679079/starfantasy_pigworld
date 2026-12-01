package com.starfantasy.pigworld.pigbin.network;

import com.starfantasy.pigworld.pigbin.block.BigPigBinBlockEntity;
import com.starfantasy.pigworld.pigbin.menu.BigPigBinGachaHistoryMenu;
import com.starfantasy.pigworld.pigbin.menu.BigPigBinGachaMenu;
import com.starfantasy.pigworld.pigbin.menu.BigPigBinGachaPoolMenu;
import com.starfantasy.pigworld.pigbin.menu.BigPigBinGachaRatesMenu;
import com.starfantasy.pigworld.pigbin.menu.BigPigBinMenu;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkHooks;

public final class OpenGachaPacket {
    private final BlockPos pos;

    public OpenGachaPacket(BlockPos pos) {
        this.pos = pos;
    }

    public static void encode(OpenGachaPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBlockPos(packet.pos);
    }

    public static OpenGachaPacket decode(FriendlyByteBuf buffer) {
        return new OpenGachaPacket(buffer.readBlockPos());
    }

    public static void handle(OpenGachaPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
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

            NetworkHooks.openScreen(
                    player,
                    new SimpleMenuProvider(
                            (containerId, inventory, menuPlayer) -> new BigPigBinGachaMenu(containerId, inventory, bin),
                            Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_title")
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
        if (player.containerMenu instanceof BigPigBinGachaMenu menu) {
            return menu.pos().equals(pos);
        }
        if (player.containerMenu instanceof BigPigBinGachaHistoryMenu menu) {
            return menu.pos().equals(pos);
        }
        if (player.containerMenu instanceof BigPigBinGachaRatesMenu menu) {
            return menu.pos().equals(pos);
        }
        if (player.containerMenu instanceof BigPigBinGachaPoolMenu menu) {
            return menu.pos().equals(pos);
        }
        return false;
    }
}
