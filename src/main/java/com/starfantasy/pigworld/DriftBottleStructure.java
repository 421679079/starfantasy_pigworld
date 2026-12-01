package com.starfantasy.pigworld;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.decoration.Painting;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;

public final class DriftBottleStructure extends Structure {
    public static final Codec<DriftBottleStructure> CODEC = simpleCodec(DriftBottleStructure::new);
    private static final ResourceLocation TEMPLATE = PigWorldMod.id("landscapes/drift_bottle");
    // Template coordinate of the center of the wooden floor, above its sand foundation.
    private static final BlockPos FLOOR = new BlockPos(12, 3, 9);

    private DriftBottleStructure(StructureSettings settings) { super(settings); }

    @Override public StructureType<?> type() { return WildernessCottageStructure.DRIFT_BOTTLE.get(); }

    @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        var center = c.chunkPos().getMiddleBlockPosition(0);
        int sea = c.chunkGenerator().getSeaLevel();
        if (!biomes().contains(c.biomeSource().getNoiseBiome(center.getX() >> 2, sea >> 2,
                center.getZ() >> 2, c.randomState().sampler()))) return Optional.empty();
        var rotation = Rotation.getRandom(c.random());
        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
        // Include the cork entrance and the planted backdrop in the terrain check.
        for (int x = -12; x <= 12; x += 4) for (int z : new int[]{-9, -5, -1, 3, 5}) {
            var p = center.offset(new BlockPos(x, 0, z).rotate(rotation));
            int floor = c.chunkGenerator().getBaseHeight(p.getX(), p.getZ(), Heightmap.Types.OCEAN_FLOOR_WG,
                    c.heightAccessor(), c.randomState());
            if (sea - floor < 17) return Optional.empty();
            low = Math.min(low, floor);
            high = Math.max(high, floor);
            if (high - low > 2) return Optional.empty();
        }
        var entrance = center.offset(new BlockPos(11, 0, 0).rotate(rotation));
        int doorstep = c.chunkGenerator().getBaseHeight(entrance.getX(), entrance.getZ(),
                Heightmap.Types.OCEAN_FLOOR_WG, c.heightAccessor(), c.randomState());
        if (doorstep > low + 1 || nearGardenSite(c, center, 12)) return Optional.empty();
        var floor = center.atY(low);
        var origin = floor.subtract(FLOOR.rotate(rotation));
        return Optional.of(new GenerationStub(floor, pieces ->
                pieces.addPiece(new Piece(c.structureTemplateManager(), TEMPLATE, origin, rotation))));
    }

    // Independent grids can approach each other at a coastline. Reserve the garden's maximum
    // horizontal envelope only for nearby candidates that actually lie in the garden biome.
    static boolean nearGardenSite(GenerationContext c, BlockPos center, int radius) {
        int spacing = PigWorldConfig.spacing(PigWorldConfig.GARDEN);
        var garden = new SharedStructurePlacement(spacing, PigWorldConfig.separation(PigWorldConfig.GARDEN));
        int clearance = SharedStructurePlacement.MAX_RADIUS + radius;
        int cellWidth = spacing * 16;
        for (int gx = Math.floorDiv(center.getX()-clearance, cellWidth); gx <= Math.floorDiv(center.getX()+clearance, cellWidth); gx++)
            for (int gz = Math.floorDiv(center.getZ()-clearance, cellWidth); gz <= Math.floorDiv(center.getZ()+clearance, cellWidth); gz++) {
                var p = garden.getPotentialStructureChunk(c.seed(), gx*spacing, gz*spacing);
                int x = p.getMiddleBlockX(), z = p.getMiddleBlockZ();
                if (Math.abs(x-center.getX()) > clearance || Math.abs(z-center.getZ()) > clearance) continue;
                int top = c.chunkGenerator().getBaseHeight(x,z,Heightmap.Types.WORLD_SURFACE_WG,c.heightAccessor(),c.randomState());
                if (c.biomeSource().getNoiseBiome(x>>2,top>>2,z>>2,c.randomState().sampler()).is(
                        ResourceKey.create(Registries.BIOME, PigWorldMod.id("berry_garden")))) return true;
            }
        return false;
    }

    static final class Piece extends TemplateStructurePiece {
        private static final ResourceLocation SHELTER = PigWorldMod.id("landscapes/ocean_shelter");
        private static final DeferredTemplateBlocks SHELTER_FIXTURES =
                new DeferredTemplateBlocks(List.of(Blocks.RED_BED, Blocks.SPRUCE_WALL_SIGN));

        Piece(StructureTemplateManager manager, ResourceLocation template, BlockPos origin, Rotation rotation) {
            super(WildernessCottageStructure.BOTTLE_PIECE.get(), 0, manager, template, template.toString(), settings(template, rotation), origin);
        }
        Piece(StructurePieceSerializationContext c, CompoundTag tag) {
            super(WildernessCottageStructure.BOTTLE_PIECE.get(), tag, c.structureTemplateManager(),
                    id -> settings(id, Rotation.valueOf(tag.getString("Rotation"))));
        }
        private static StructurePlaceSettings settings(ResourceLocation template, Rotation rotation) {
            var settings = new StructurePlaceSettings().setRotation(rotation).setIgnoreEntities(true).setKeepLiquids(false);
            if (SHELTER.equals(template)) settings.addProcessor(SHELTER_FIXTURES);
            return settings;
        }
        @Override public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator,
                RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos reference) {
            super.postProcess(level, manager, generator, random, box, chunk, reference);
            if (SHELTER.toString().equals(templateName)) SHELTER_FIXTURES.placeInChunk(this, level, box);
        }
        @Override protected void addAdditionalSaveData(StructurePieceSerializationContext c, CompoundTag tag) {
            super.addAdditionalSaveData(c, tag);
            tag.putString("Rotation", getRotation().name());
        }
        @Override protected void handleDataMarker(String marker, BlockPos pos, ServerLevelAccessor level,
                RandomSource random, BoundingBox box) {
            placeDecoration(marker, pos, level, getRotation());
        }
    }

    static void placeDecoration(String marker, BlockPos pos, ServerLevelAccessor level, Rotation rotation) {
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        var fields = marker.split(" ");
        var id = new ResourceLocation(fields[1]);
        int facing = Integer.parseInt(fields[2]);
        if (fields[0].equals("frame")) {
            var frame = new ItemFrame(level.getLevel(), pos, rotation.rotate(Direction.from3DDataValue(facing)));
            // Vanilla NBT initialization skips comparator updates while this chunk is generating.
            var data = new CompoundTag();
            frame.addAdditionalSaveData(data);
            data.put("Item", new ItemStack(BuiltInRegistries.ITEM.get(id)).save(new CompoundTag()));
            data.putByte("ItemRotation", Byte.parseByte(fields[3]));
            frame.readAdditionalSaveData(data);
            level.addFreshEntity(frame);
        } else if (fields[0].equals("painting")) {
            var variant = level.registryAccess().registryOrThrow(Registries.PAINTING_VARIANT)
                    .getHolderOrThrow(ResourceKey.create(Registries.PAINTING_VARIANT, id));
            level.addFreshEntity(new Painting(level.getLevel(), pos,
                    rotation.rotate(Direction.from2DDataValue(facing)), variant));
        }
    }
}
