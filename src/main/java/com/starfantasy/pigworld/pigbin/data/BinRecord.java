package com.starfantasy.pigworld.pigbin.data;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

public final class BinRecord {
    private final UUID binId;
    private final UUID ownerId;
    private final String ownerName;
    private final ResourceLocation dimension;
    private final BlockPos pos;

    public BinRecord(UUID binId, UUID ownerId, String ownerName, ResourceLocation dimension, BlockPos pos) {
        this.binId = binId;
        this.ownerId = ownerId;
        this.ownerName = ownerName == null ? "" : ownerName;
        this.dimension = dimension;
        this.pos = pos.immutable();
    }

    public UUID binId() {
        return binId;
    }

    public UUID ownerId() {
        return ownerId;
    }

    public String ownerName() {
        return ownerName;
    }

    public ResourceLocation dimension() {
        return dimension;
    }

    public BlockPos pos() {
        return pos;
    }

    public int chunkX() {
        return pos.getX() >> 4;
    }

    public int chunkZ() {
        return pos.getZ() >> 4;
    }

    public boolean sameChunk(BinRecord other) {
        return other != null
                && dimension.equals(other.dimension)
                && chunkX() == other.chunkX()
                && chunkZ() == other.chunkZ();
    }
}
