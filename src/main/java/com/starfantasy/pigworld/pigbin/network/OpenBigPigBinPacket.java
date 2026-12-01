package com.starfantasy.pigworld.pigbin.network;

import com.starfantasy.pigworld.pigbin.block.BigPigBinBlockEntity;
import com.starfantasy.pigworld.pigbin.menu.BigPigBinGachaMenu;
import com.starfantasy.pigworld.pigbin.menu.BigPigBinShopMenu;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkHooks;

public final class OpenBigPigBinPacket {
    private final BlockPos pos;

    public OpenBigPigBinPacket(BlockPos pos) {
        this.pos = pos;
    }

    public static void encode(OpenBigPigBinPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBlockPos(packet.pos);
    }

    public static OpenBigPigBinPacket decode(FriendlyByteBuf buffer) {
        return new OpenBigPigBinPacket(buffer.readBlockPos());
    }

    public static void handle(OpenBigPigBinPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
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

            NetworkHooks.openScreen(player, bin, packet.pos);
        });
        context.setPacketHandled(true);
    }

    private static boolean isOpenAt(ServerPlayer player, BlockPos pos) {
        if (player.containerMenu instanceof BigPigBinShopMenu menu) {
            return menu.pos().equals(pos);
        }
        if (player.containerMenu instanceof BigPigBinGachaMenu menu) {
            return menu.pos().equals(pos);
        }
        return false;
    }
}
