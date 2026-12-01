package com.starfantasy.pigworld;

import com.mojang.serialization.Codec;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/** Keep natural rocks and tree crowns off village buildings and crops. */
public final class VillageClearancePlacement extends PlacementModifier {
    public static final Codec<VillageClearancePlacement> CODEC = Codec.intRange(0,16).optionalFieldOf("clearance",4)
            .xmap(VillageClearancePlacement::new, placement -> placement.clearance).codec();
    public static final DeferredRegister<PlacementModifierType<?>> TYPES =
            DeferredRegister.create(Registries.PLACEMENT_MODIFIER_TYPE, PigWorldMod.ID);
    public static final RegistryObject<PlacementModifierType<VillageClearancePlacement>> TYPE =
            TYPES.register("village_clearance", () -> () -> CODEC);
    // Rocks use four blocks; vanilla cherry branches/crowns need eight.
    private final int clearance;
    private VillageClearancePlacement(int clearance) { this.clearance=clearance; }

    @Override
    public Stream<BlockPos> getPositions(PlacementContext context, RandomSource random, BlockPos pos) {
        var level = context.getLevel();
        var village = level.registryAccess().registryOrThrow(Registries.STRUCTURE)
                .get(PigWorldMod.id("pig_village"));
        // Structure references cover the actual pieces, not their clearance margin.
        for (int cx = (pos.getX() - clearance) >> 4; cx <= (pos.getX() + clearance) >> 4; cx++) {
            for (int cz = (pos.getZ() - clearance) >> 4; cz <= (pos.getZ() + clearance) >> 4; cz++) {
                var chunk = level.getChunk(cx, cz, ChunkStatus.STRUCTURE_REFERENCES, false);
                if (chunk == null) continue;
                for (var entry : chunk.getAllReferences().entrySet()) {
                    var structure = entry.getKey();
                    if (structure != village && !(structure instanceof WildernessCottageStructure)
                            && !(structure instanceof LandscapeStructure)) continue;
                    for (long origin : entry.getValue()) {
                        var startChunk = level.getChunk(ChunkPos.getX(origin), ChunkPos.getZ(origin),
                                ChunkStatus.STRUCTURE_STARTS, false);
                        if (startChunk != null && withinClearance(startChunk.getStartForStructure(structure), pos))
                            return Stream.empty();
                    }
                }
            }
        }
        return Stream.of(pos);
    }

    private boolean withinClearance(StructureStart start, BlockPos pos) {
        if (start == null || !start.isValid()) return false;
        for (var piece : start.getPieces()) {
            var box = piece.getBoundingBox();
            if (pos.getX() >= box.minX() - clearance && pos.getX() <= box.maxX() + clearance
                    && pos.getZ() >= box.minZ() - clearance && pos.getZ() <= box.maxZ() + clearance) return true;
        }
        return false;
    }

    @Override
    public PlacementModifierType<?> type() {
        return TYPE.get();
    }
}
