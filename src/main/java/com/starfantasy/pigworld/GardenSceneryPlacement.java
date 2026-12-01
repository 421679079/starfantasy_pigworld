package com.starfantasy.pigworld;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import java.util.Optional;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

public final class GardenSceneryPlacement extends RandomSpreadStructurePlacement {
    @Nullable private final Holder<StructureSet> garden;
    // Caching just the bounds avoids keeping generated chunks alive.
    private final Cache<Long, Optional<BoundingBox>> footprints = CacheBuilder.newBuilder().maximumSize(1024).build();

    GardenSceneryPlacement(int spacing, int separation, @Nullable Holder<StructureSet> garden) {
        super(spacing, separation, RandomSpreadType.LINEAR, 61892017);
        this.garden = garden;
    }

    public static void checkStart(ChunkGenerator generator, RegistryAccess registries, ChunkGeneratorStructureState state,
                                  StructureManager manager, ChunkAccess chunk, StructureTemplateManager templates) {
        if (chunk.getAllStarts().isEmpty()) return;
        var scenery = registries.registryOrThrow(Registries.STRUCTURE).get(PigWorldMod.id(PigWorldConfig.SCENERY));
        var start = chunk.getStartForStructure(scenery);
        if (start == null || !start.isValid()) return;
        for (var set : state.possibleStructureSets()) {
            if (set.value().placement() instanceof GardenSceneryPlacement placement
                    && placement.overlapsGarden(start.getBoundingBox(), generator, registries, state, manager, chunk, templates)) {
                chunk.setStartForStructure(scenery, StructureStart.INVALID_START);
                return;
            }
        }
    }

    private boolean overlapsGarden(BoundingBox scenery, ChunkGenerator generator, RegistryAccess registries,
                                   ChunkGeneratorStructureState state, StructureManager manager, ChunkAccess chunk,
                                   StructureTemplateManager templates) {
        if (garden == null) return false;
        var grid = (SharedStructurePlacement)garden.value().placement();
        int radius = SharedStructurePlacement.MAX_RADIUS;
        int cellWidth = grid.spacing() * 16;
        for (int x = Math.floorDiv(scenery.minX() - radius, cellWidth); x <= Math.floorDiv(scenery.maxX() + radius, cellWidth); x++) {
            for (int z = Math.floorDiv(scenery.minZ() - radius, cellWidth); z <= Math.floorDiv(scenery.maxZ() + radius, cellWidth); z++) {
                var site = grid.getPotentialStructureChunk(state.getLevelSeed(), x * grid.spacing(), z * grid.spacing());
                int cx = site.getMiddleBlockX(), cz = site.getMiddleBlockZ();
                if (!scenery.intersects(cx - radius, cz - radius, cx + radius, cz + radius)
                        || !grid.isStructureChunk(state, site.x, site.z)) continue;

                Optional<BoundingBox> footprint = site.equals(chunk.getPos()) ? gardenFootprint(chunk)
                        : footprints.asMap().computeIfAbsent(site.toLong(), ignored -> {
                            // Run vanilla's weighted draw and terrain retries on an isolated, unsaved start chunk.
                            // Requesting an actual neighbour here would recursively wait for world generation.
                            var scratch = new ProtoChunk(site, UpgradeData.EMPTY, chunk, registries.registryOrThrow(Registries.BIOME), null);
                            var gardenOnly = ChunkGeneratorStructureState.createForFlat(state.randomState(), state.getLevelSeed(),
                                    generator.getBiomeSource(), Stream.of(garden));
                            generator.createStructures(registries, gardenOnly, manager, scratch, templates);
                            return gardenFootprint(scratch);
                        });
                if (footprint.isPresent() && footprint.get().intersects(scenery.minX(), scenery.minZ(), scenery.maxX(), scenery.maxZ()))
                    return true;
            }
        }
        return false;
    }

    private Optional<BoundingBox> gardenFootprint(ChunkAccess chunk) {
        for (var entry : garden.value().structures()) {
            var start = chunk.getStartForStructure(entry.structure().value());
            if (start != null && start.isValid()) return Optional.of(start.getBoundingBox());
        }
        return Optional.empty();
    }
}
