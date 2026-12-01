package com.starfantasy.pigworld.pigbin.network;

import com.starfantasy.pigworld.pigbin.gacha.GachaRollResult;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public final class GachaResultPacket {
    private final BlockPos pos;
    private final List<GachaRollResult> results;
    private final int highestPityRarity;

    public GachaResultPacket(BlockPos pos, List<GachaRollResult> results, int highestPityRarity) {
        this.pos = pos;
        this.results = List.copyOf(results);
        this.highestPityRarity = Math.max(0, Math.min(4, highestPityRarity));
    }

    public BlockPos pos() {
        return pos;
    }

    public List<GachaRollResult> results() {
        return results;
    }

    public int highestPityRarity() {
        return highestPityRarity;
    }

    public static void encode(GachaResultPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBlockPos(packet.pos);
        buffer.writeVarInt(packet.highestPityRarity);
        buffer.writeVarInt(packet.results.size());
        for (GachaRollResult result : packet.results) {
            buffer.writeVarInt(result.rarity());
            buffer.writeResourceLocation(result.itemId());
            buffer.writeVarInt(result.count());
        }
    }

    public static GachaResultPacket decode(FriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        int highestPityRarity = buffer.readVarInt();
        int count = buffer.readVarInt();
        List<GachaRollResult> results = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            results.add(new GachaRollResult(buffer.readVarInt(), buffer.readResourceLocation(), buffer.readVarInt()));
        }
        return new GachaResultPacket(pos, results, highestPityRarity);
    }

    public static void handle(GachaResultPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        if (context.getDirection().getReceptionSide().isClient()) {
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                    com.starfantasy.pigworld.pigbin.client.GachaClientPacketHandler.handle(packet)));
        }
        context.setPacketHandled(true);
    }
}
