package com.starfantasy.pigworld.pigbin.network;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public final class GachaTargetSyncPacket {
    private final BlockPos pos;
    private final ResourceLocation targetItem;
    private final int targetCounter;
    private final int targetRequiredHits;

    public GachaTargetSyncPacket(BlockPos pos, ResourceLocation targetItem, int targetCounter, int targetRequiredHits) {
        this.pos = pos;
        this.targetItem = targetItem;
        this.targetCounter = Math.max(0, targetCounter);
        this.targetRequiredHits = Math.max(1, targetRequiredHits);
    }

    public BlockPos pos() {
        return pos;
    }

    public ResourceLocation targetItem() {
        return targetItem;
    }

    public int targetCounter() {
        return targetCounter;
    }

    public int targetRequiredHits() {
        return targetRequiredHits;
    }

    public static void encode(GachaTargetSyncPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBlockPos(packet.pos);
        buffer.writeBoolean(packet.targetItem != null);
        if (packet.targetItem != null) {
            buffer.writeResourceLocation(packet.targetItem);
        }
        buffer.writeVarInt(packet.targetCounter);
        buffer.writeVarInt(packet.targetRequiredHits);
    }

    public static GachaTargetSyncPacket decode(FriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        ResourceLocation targetItem = buffer.readBoolean() ? buffer.readResourceLocation() : null;
        int targetCounter = buffer.readVarInt();
        int targetRequiredHits = buffer.readVarInt();
        return new GachaTargetSyncPacket(pos, targetItem, targetCounter, targetRequiredHits);
    }

    public static void handle(GachaTargetSyncPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        if (context.getDirection().getReceptionSide().isClient()) {
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                    com.starfantasy.pigworld.pigbin.client.PigBinClientPacketHandler.handleGachaTargetSync(packet)));
        }
        context.setPacketHandled(true);
    }
}
