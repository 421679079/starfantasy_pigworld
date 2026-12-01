package com.starfantasy.pigworld;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;

/** Edited landscapes on the shared settlement lattice. Heights below refer to the editor world. */
public final class LandscapeStructure extends Structure {
    private record Plot(ResourceLocation template, BlockPos anchor) {
        private static final Codec<Plot> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("template").forGetter(Plot::template),
                BlockPos.CODEC.fieldOf("ground_anchor").forGetter(Plot::anchor)
        ).apply(i, Plot::new));
    }

    public static final Codec<LandscapeStructure> CODEC = RecordCodecBuilder.create(i -> i.group(
            settingsCodec(i), Codec.BOOL.fieldOf("grove").forGetter(s -> s.grove),
            ResourceLocation.CODEC.optionalFieldOf("template", PigWorldMod.id("landscapes/heart_pond")).forGetter(s -> s.template),
            BlockPos.CODEC.optionalFieldOf("ground_anchor", new BlockPos(9, 2, 7)).forGetter(s -> s.groundAnchor),
            Plot.CODEC.listOf().optionalFieldOf("variants", List.of()).forGetter(s -> s.variants),
            Codec.BOOL.optionalFieldOf("allow_wet_edges", false).forGetter(s -> s.allowWetEdges)
    ).apply(i, LandscapeStructure::new));
    private final boolean grove;

    private final ResourceLocation template;
    private final BlockPos groundAnchor;

    private final List<Plot> variants;
    private final boolean allowWetEdges;

    private LandscapeStructure(StructureSettings settings, boolean grove, ResourceLocation template, BlockPos groundAnchor,
                               List<Plot> variants, boolean allowWetEdges) {
        super(settings);
        this.variants = variants;
        this.allowWetEdges = allowWetEdges;
        this.grove = grove;
        this.template = template;
        this.groundAnchor = groundAnchor;
    }

    @Override public StructureType<?> type() { return WildernessCottageStructure.LANDSCAPE.get(); }

    private static int height(GenerationContext c, int x, int z, Heightmap.Types type) {
        return c.chunkGenerator().getBaseHeight(x, z, type, c.heightAccessor(), c.randomState());
    }

    @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        BlockPos center = c.chunkPos().getMiddleBlockPosition(0);
        int x = center.getX(), z = center.getZ();
        int top = height(c, x, z, Heightmap.Types.WORLD_SURFACE_WG);
        var biome = c.biomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(top),
                QuartPos.fromBlock(z), c.randomState().sampler());
        if (!biomes().contains(biome)) return Optional.empty();

        Plot plot = variants.isEmpty() ? new Plot(template, groundAnchor) : variants.get(c.random().nextInt(variants.size()));
        int step = grove ? 24 : Math.max(1, plot.anchor().getX() / 2);
        int[] heights = new int[25];
        int index = 0;
        for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) {
            int sx = x + i * step, sz = z + j * step;
            int surface = height(c, sx, sz, Heightmap.Types.WORLD_SURFACE_WG);
            int floor = height(c, sx, sz, Heightmap.Types.OCEAN_FLOOR_WG);
            if (surface != floor && (!allowWetEdges || i == 0 && j == 0)) return Optional.empty();
            heights[index++] = surface - 1;
        }
        Arrays.sort(heights);
        if (heights[24] - heights[0] > (grove ? 24 : 2)) return Optional.empty();
        // The pool rim sits at the low point. Scenery has above-ground furniture and a graded floor.
        boolean scenery = !variants.isEmpty();
        int surfaceY = grove || allowWetEdges || scenery ? heights[12] : heights[0];
        return Optional.of(new GenerationStub(center.atY(top), pieces -> {
            var templates = c.structureTemplateManager();
            if (grove) {
                pieces.addPiece(new Riverbank(center.atY(surfaceY), c.heightAccessor().getMinBuildHeight(),
                        c.heightAccessor().getMaxBuildHeight()-1));
                for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) {
                    pieces.addPiece(new Tile(templates, PigWorldMod.id("landscapes/giant_cherry/" + i + "_" + j),
                            new BlockPos(x-64+32*i, surfaceY-7, z-64+32*j)));
                }
            } else {
                var tile = new Tile(templates, plot.template(), center.atY(surfaceY).subtract(plot.anchor()));
                if (scenery) pieces.addPiece(new GardenGround(tile.getBoundingBox(), surfaceY));
                pieces.addPiece(tile);
            }
        }));
    }

    public static final class Tile extends TemplateStructurePiece {
        Tile(StructureTemplateManager manager, ResourceLocation id, BlockPos pos) {
            super(WildernessCottageStructure.LANDSCAPE_TILE.get(), 0, manager, id, id.toString(), settings(), pos);
        }
        Tile(StructurePieceSerializationContext c, CompoundTag tag) {
            super(WildernessCottageStructure.LANDSCAPE_TILE.get(), tag, c.structureTemplateManager(), id -> settings());
        }
        private static StructurePlaceSettings settings() {
            return new StructurePlaceSettings().setIgnoreEntities(true).setKeepLiquids(false);
        }
        @Override protected void handleDataMarker(String marker, BlockPos pos, ServerLevelAccessor level,
                RandomSource random, BoundingBox box) {
            if (marker.startsWith("frame ")) DriftBottleStructure.placeDecoration(marker, pos, level, net.minecraft.world.level.block.Rotation.NONE);
        }
    }

    /** Level dry ground before the furniture is placed, including one block of walk-up space. */
    public static final class GardenGround extends StructurePiece {
        private static final int MAX_CUT_OR_FILL = 4;

        GardenGround(BoundingBox tile, int groundY) {
            super(WildernessCottageStructure.GARDEN_GROUND.get(), 0, new BoundingBox(
                    tile.minX() - 1, groundY - MAX_CUT_OR_FILL, tile.minZ() - 1,
                    tile.maxX() + 1, groundY + MAX_CUT_OR_FILL + 2, tile.maxZ() + 1));
        }

        GardenGround(StructurePieceSerializationContext context, CompoundTag tag) {
            super(WildernessCottageStructure.GARDEN_GROUND.get(), tag);
        }

        @Override protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {}

        @Override public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator,
                RandomSource random, BoundingBox clip, ChunkPos chunk, BlockPos reference) {
            int target = boundingBox.minY() + MAX_CUT_OR_FILL;
            for (int x = Math.max(clip.minX(), boundingBox.minX()); x <= Math.min(clip.maxX(), boundingBox.maxX()); x++) {
                for (int z = Math.max(clip.minZ(), boundingBox.minZ()); z <= Math.min(clip.maxZ(), boundingBox.maxZ()); z++) {
                    int surface = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1;
                    if (surface == target || Math.abs(surface - target) > MAX_CUT_OR_FILL) continue;
                    var at = new BlockPos(x, surface, z);
                    var top = level.getBlockState(at);
                    if ((!top.is(BlockTags.DIRT) && !top.is(BlockTags.SAND) && !top.is(Blocks.CALCITE))
                            || !level.getFluidState(at.above()).isEmpty()) continue;
                    CottageTerraces.placeColumn(level, at.atY(target), surface, clip, top);
                }
            }
        }
    }

    /** Grade the native terrain before placing the authored river, tapering back to the hillside. */
    public static final class Riverbank extends StructurePiece {
        private static final int RADIUS = 72;
        private final BlockPos center;
        Riverbank(BlockPos center, int minY, int maxY) {
            super(WildernessCottageStructure.RIVERBANK.get(), 0, new BoundingBox(center.getX()-RADIUS,
                    Math.max(minY,center.getY()-32), center.getZ()-RADIUS, center.getX()+RADIUS,
                    Math.min(maxY,center.getY()+40), center.getZ()+RADIUS));
            this.center = center;
        }
        Riverbank(StructurePieceSerializationContext c, CompoundTag tag) {
            super(WildernessCottageStructure.RIVERBANK.get(), tag);
            center = BlockPos.of(tag.getLong("Center"));
        }
        @Override protected void addAdditionalSaveData(StructurePieceSerializationContext c, CompoundTag tag) {
            tag.putLong("Center", center.asLong());
        }
        @Override public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator,
                RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos reference) {
            var pos = new BlockPos.MutableBlockPos();
            for (int x = box.minX(); x <= box.maxX(); x++) for (int z = box.minZ(); z <= box.maxZ(); z++) {
                double radius = Math.hypot(x-center.getX(), z-center.getZ());
                if (radius >= RADIUS) continue;
                int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z)-1;
                double blend = Math.min(1.0, (RADIUS-radius)/16.0);
                int target = (int)Math.round(surface + (center.getY()-surface)*blend);
                if (target == surface) continue;
                for (int y = surface; y > target; y--)
                    level.setBlock(pos.set(x,y,z), Blocks.AIR.defaultBlockState(), 2);
                for (int y = surface+1; y < target; y++)
                    level.setBlock(pos.set(x,y,z), PigWorldContent.ROSE_SOIL.get().defaultBlockState(), 2);
                level.setBlock(pos.set(x,target,z), PigWorldContent.BLUSH_TURF.get().defaultBlockState(), 2);
            }
        }
    }
}

