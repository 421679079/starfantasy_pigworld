package com.starfantasy.pigworld.pigbin.network;

import com.starfantasy.pigworld.pigbin.block.BigPigBinBlockEntity;
import com.starfantasy.pigworld.pigbin.menu.BigPigBinGachaHistoryMenu;
import com.starfantasy.pigworld.pigbin.menu.BigPigBinGachaMenu;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkHooks;

public final class OpenGachaHistoryPacket {
    private final BlockPos pos;

    public OpenGachaHistoryPacket(BlockPos pos) {
        this.pos = pos;
    }

    public static void encode(OpenGachaHistoryPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBlockPos(packet.pos);
    }

    public static OpenGachaHistoryPacket decode(FriendlyByteBuf buffer) {
        return new OpenGachaHistoryPacket(buffer.readBlockPos());
    }

    public static void handle(OpenGachaHistoryPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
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
                            (containerId, inventory, menuPlayer) -> new BigPigBinGachaHistoryMenu(containerId, inventory, bin),
                            Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_history_title")
                    ),
                    packet.pos
            );
        });
        context.setPacketHandled(true);
    }

    private static boolean isOpenAt(ServerPlayer player, BlockPos pos) {
        if (player.containerMenu instanceof BigPigBinGachaMenu menu) {
            return menu.pos().equals(pos);
        }
        if (player.containerMenu instanceof BigPigBinGachaHistoryMenu menu) {
            return menu.pos().equals(pos);
        }
        return false;
    }
}
