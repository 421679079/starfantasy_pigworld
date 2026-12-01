package com.starfantasy.pigworld;

import com.mojang.serialization.Codec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.decoration.Painting;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;

public final class GreatPigShipStructure extends Structure {
    static final Codec<GreatPigShipStructure> CODEC = simpleCodec(GreatPigShipStructure::new);
    public static final ResourceLocation MAST_LOOT = PigWorldMod.id("chests/great_pig_ship/mast");

    private GreatPigShipStructure(StructureSettings settings) { super(settings); }
    @Override public StructureType<?> type() { return WildernessCottageStructure.GREAT_PIG_SHIP.get(); }

    @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        var center = c.chunkPos().getMiddleBlockPosition(c.chunkGenerator().getSeaLevel());
        var rotation = Rotation.getRandom(c.random());
        var origin = center.offset(new BlockPos(-48,-9,-14).rotate(rotation));
        // Sample the keel, bowsprit and both sides of the hull.
        for (int x : new int[]{-48,-32,-16,0,16,32,52}) for (int z : new int[]{-14,0,16}) {
            var p = center.offset(new BlockPos(x,0,z).rotate(rotation));
            if (!isOpenWater(c, p, biomes(), 11)) return Optional.empty();
        }
        if (DriftBottleStructure.nearGardenSite(c,center,53)) return Optional.empty();
        return Optional.of(new GenerationStub(center,pieces -> {
            for (int i=0; i<4; i++) pieces.addPiece(new Tile(c.structureTemplateManager(),i,
                    origin.offset(new BlockPos(32*i,0,0).rotate(rotation)),rotation));
        }));
    }

    static boolean isOpenWater(GenerationContext c, BlockPos waterline, HolderSet<Biome> biomes, int depth) {
        return biomes.contains(c.biomeSource().getNoiseBiome(waterline.getX()>>2,waterline.getY()>>2,
                waterline.getZ()>>2,c.randomState().sampler()))
                && c.chunkGenerator().getBaseHeight(waterline.getX(),waterline.getZ(),Heightmap.Types.OCEAN_FLOOR_WG,
                        c.heightAccessor(),c.randomState()) <= waterline.getY()-depth;
    }

    static final class Tile extends TemplateStructurePiece {
        Tile(StructureTemplateManager manager,int i,BlockPos pos,Rotation rotation) {
            this(manager,PigWorldMod.id("great_pig_ship/"+i),pos,rotation);
        }
        Tile(StructureTemplateManager manager,ResourceLocation template,BlockPos pos,Rotation rotation) {
            super(WildernessCottageStructure.SHIP_TILE.get(),0,manager,template,template.toString(),settings(rotation),pos);
        }
        Tile(StructurePieceSerializationContext context,CompoundTag tag) {
            super(WildernessCottageStructure.SHIP_TILE.get(),tag,context.structureTemplateManager(),
                    id -> settings(Rotation.valueOf(tag.getString("Rotation"))));
        }
        private static StructurePlaceSettings settings(Rotation rotation) {
            return new StructurePlaceSettings().setRotation(rotation).setKeepLiquids(false).setIgnoreEntities(true)
                    .setKnownShape(true).addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK);
        }
        @Override protected void addAdditionalSaveData(StructurePieceSerializationContext c,CompoundTag tag) {
            super.addAdditionalSaveData(c,tag);
            tag.putString("Rotation",getRotation().name());
        }
        @Override public void postProcess(WorldGenLevel level,StructureManager structures,ChunkGenerator generator,
                RandomSource random,BoundingBox clip,ChunkPos chunk,BlockPos reference) {
            // The template stores final shapes. Neighbor updates can break a bed or door before its other half is placed.
            var settings=placeSettings.copy().setBoundingBox(clip);
            template.placeInWorld(level,templatePosition,reference,settings,random,Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            for (var marker : template.filterBlocks(templatePosition,settings,Blocks.STRUCTURE_BLOCK))
                placeMarker(level,marker.pos(),marker.nbt());
        }
        private BlockPos target(BlockPos marker,CompoundTag tag,String key) {
            var d=tag.getList(key,Tag.TAG_INT);
            return marker.offset(new BlockPos(d.getInt(0),d.getInt(1),d.getInt(2)).rotate(getRotation()));
        }
        private void placeMarker(ServerLevelAccessor level,BlockPos pos,CompoundTag data) {
            // The marker also stands in for dry air below the waterline.
            level.setBlock(pos,Blocks.AIR.defaultBlockState(),Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            switch (data.getString("metadata")) {
                case "crew" -> {
                    if (!PigWorldConfig.SPAWN_RESIDENTS.get()) return;
                    var pig=PigWorldEntities.VILLAGER.get().create(level.getLevel());
                    if (pig==null) return;
                    pig.initializeCottageResident(VillagerProfession.valueOf(data.getString("job")),
                            target(pos,data,"bed"),target(pos,data,"station"));
                    pig.moveTo(pos.getX()+.5,pos.getY()-1+.0625,pos.getZ()+.5,0,0);
                    level.addFreshEntity(pig);
                }
                case "minecraft:item_frame", "minecraft:glow_item_frame" -> {
                    var dir=getRotation().rotate(Direction.from3DDataValue(data.getByte("Facing")));
                    ItemFrame frame=data.getString("metadata").equals("minecraft:glow_item_frame")
                            ? new net.minecraft.world.entity.decoration.GlowItemFrame(level.getLevel(),pos,dir)
                            : new ItemFrame(level.getLevel(),pos,dir);
                    var nbt=new CompoundTag();
                    frame.addAdditionalSaveData(nbt);
                    for (var key : java.util.List.of("Item","ItemRotation","Invisible","Fixed"))
                        if (data.contains(key)) nbt.put(key,data.get(key).copy());
                    // Avoid comparator notifications in a WorldGenRegion.
                    frame.readAdditionalSaveData(nbt);
                    level.addFreshEntity(frame);
                }
                case "minecraft:painting" -> {
                    var dir=getRotation().rotate(Direction.from2DDataValue(data.getByte("facing")));
                    var variant=level.registryAccess().registryOrThrow(Registries.PAINTING_VARIANT).getHolderOrThrow(
                            ResourceKey.create(Registries.PAINTING_VARIANT,new ResourceLocation(data.getString("variant"))));
                    level.addFreshEntity(new Painting(level.getLevel(),pos,dir,variant));
                }
            }
        }
        @Override protected void handleDataMarker(String text,BlockPos pos,ServerLevelAccessor level,RandomSource random,BoundingBox box) {}
    }
}
