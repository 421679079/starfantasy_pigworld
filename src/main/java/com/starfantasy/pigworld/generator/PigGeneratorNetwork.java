package com.starfantasy.pigworld.generator;

import com.starfantasy.pigworld.PigWorldMod;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class PigGeneratorNetwork {
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            PigWorldMod.id("pig_generator"), () -> "1", "1"::equals, "1"::equals);

    public static void register() {
        CHANNEL.registerMessage(0, Release.class, Release::encode, Release::decode, Release::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    public static void requestRelease(BlockPos clicked, Direction face, int slot) {
        CHANNEL.sendToServer(new Release(clicked, face, slot));
    }

    record Release(BlockPos clicked, Direction face, int slot) {
        void encode(FriendlyByteBuf buffer) {
            buffer.writeBlockPos(clicked);
            buffer.writeEnum(face);
            buffer.writeVarInt(slot);
        }

        static Release decode(FriendlyByteBuf buffer) {
            return new Release(buffer.readBlockPos(), buffer.readEnum(Direction.class), buffer.readVarInt());
        }

        static void handle(Release message, Supplier<NetworkEvent.Context> supplier) {
            var context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player != null) message.release(player);
            });
            context.setPacketHandled(true);
        }

        void release(ServerPlayer player) {
            if (player.getInventory().selected == slot) PigGeneratorItem.releaseAt(player, clicked, face);
        }
    }
}
