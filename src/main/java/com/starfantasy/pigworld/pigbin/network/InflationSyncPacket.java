package com.starfantasy.pigworld.pigbin.network;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public final class InflationSyncPacket {
    private final BlockPos pos;
    private final Map<ResourceLocation, Integer> percents;

    public InflationSyncPacket(BlockPos pos, Map<ResourceLocation, Integer> percents) {
        this.pos = pos;
        this.percents = new LinkedHashMap<>(percents);
    }

    public BlockPos pos() {
        return pos;
    }

    public Map<ResourceLocation, Integer> percents() {
        return Map.copyOf(percents);
    }

    public static void encode(InflationSyncPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBlockPos(packet.pos);
        buffer.writeVarInt(packet.percents.size());
        for (Map.Entry<ResourceLocation, Integer> entry : packet.percents.entrySet()) {
            buffer.writeResourceLocation(entry.getKey());
            buffer.writeVarInt(Math.max(0, Math.min(100, entry.getValue())));
        }
    }

    public static InflationSyncPacket decode(FriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        int count = buffer.readVarInt();
        Map<ResourceLocation, Integer> percents = new LinkedHashMap<>();
        for (int i = 0; i < count; i++) {
            percents.put(buffer.readResourceLocation(), Math.max(0, Math.min(100, buffer.readVarInt())));
        }
        return new InflationSyncPacket(pos, percents);
    }

    public static void handle(InflationSyncPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        if (context.getDirection().getReceptionSide().isClient()) {
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                    com.starfantasy.pigworld.pigbin.client.PigBinClientPacketHandler.handleInflationSync(packet)));
        }
        context.setPacketHandled(true);
    }
}
