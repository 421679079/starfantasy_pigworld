package com.starfantasy.pigworld;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import java.util.List;
import java.util.function.IntBinaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.decoration.GlowItemFrame;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
import net.minecraftforge.registries.*;

/** One rigid authored house with a saved terrace plan around its actual footprint. */
public final class WildernessCottageStructure extends Structure {
    public static final Codec<WildernessCottageStructure> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            settingsCodec(instance), ResourceLocation.CODEC.fieldOf("template").forGetter(s -> s.templateId)
    ).apply(instance, WildernessCottageStructure::new));
    public static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, PigWorldMod.ID);
    public static final RegistryObject<StructureType<WildernessCottageStructure>> TYPE = TYPES.register("wilderness_cottage", () -> () -> CODEC);
    public static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, PigWorldMod.ID);
    public static final RegistryObject<StructurePieceType> PIECE = PIECES.register("wilderness_cottage", () -> Piece::new);
    public static final RegistryObject<StructureType<LandscapeStructure>> LANDSCAPE = TYPES.register("landscape", () -> () -> LandscapeStructure.CODEC);
    public static final RegistryObject<StructurePieceType> LANDSCAPE_TILE = PIECES.register("landscape_tile", () -> LandscapeStructure.Tile::new);
    public static final RegistryObject<StructurePieceType> GARDEN_GROUND = PIECES.register("garden_ground", () -> LandscapeStructure.GardenGround::new);
    public static final RegistryObject<StructurePieceType> RIVERBANK = PIECES.register("riverbank", () -> LandscapeStructure.Riverbank::new);
    public static final RegistryObject<StructureType<OceanFloorStructure>> OCEAN_FLOOR = TYPES.register("ocean_floor", () -> () -> OceanFloorStructure.CODEC);
    public static final RegistryObject<StructureType<DriftBottleStructure>> DRIFT_BOTTLE = TYPES.register("drift_bottle", () -> () -> DriftBottleStructure.CODEC);
    public static final RegistryObject<StructurePieceType> BOTTLE_PIECE = PIECES.register("drift_bottle", () -> DriftBottleStructure.Piece::new);
    public static final RegistryObject<StructureType<GreatPigShipStructure>> GREAT_PIG_SHIP = TYPES.register("great_pig_ship", () -> () -> GreatPigShipStructure.CODEC);
    public static final RegistryObject<StructureType<SurfaceBoatStructure>> SURFACE_BOAT = TYPES.register("surface_boat", () -> () -> SurfaceBoatStructure.CODEC);
    public static final RegistryObject<StructurePieceType> SHIP_TILE = PIECES.register("great_pig_ship", () -> GreatPigShipStructure.Tile::new);
    private static final ResourceLocation CARROT_HOUSE = PigWorldMod.id("wilderness/cloud_vine_carrot_house");
    private final ResourceLocation templateId;

    public WildernessCottageStructure(StructureSettings settings, ResourceLocation templateId) {
        super(settings); this.templateId = templateId;
    }

    @Override public StructureType<?> type() { return TYPE.get(); }

    @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        var rotation = Rotation.getRandom(context.random());
        var template = context.structureTemplateManager().getOrCreate(templateId);
        var size = template.getSize();
        var center = context.chunkPos().getMiddleBlockPosition(0);
        var origin = center.subtract(new BlockPos(size.getX()/2, 0, size.getZ()/2).rotate(rotation));
        boolean gardenOnly = templateId.equals(CARROT_HOUSE);
        // Terrace sampling covers the rooted base and its approach. The suspended farm can overhang a bank.
        IntBinaryOperator ground = (x, z) -> {
            var at = origin.offset(new BlockPos(x, 0, z).rotate(rotation));
            int surface = context.chunkGenerator().getBaseHeight(at.getX(), at.getZ(), Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());
            if (gardenOnly && !biomes().contains(context.biomeSource().getNoiseBiome(
                    at.getX() >> 2, (surface - 1) >> 2, at.getZ() >> 2, context.randomState().sampler())))
                return Integer.MIN_VALUE;
            int floor = context.chunkGenerator().getBaseHeight(at.getX(), at.getZ(), Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
            return surface == floor ? surface - 1 : Integer.MIN_VALUE;
        };
        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
        // Sample the authored footprint, excluding roof overhangs and tree canopy.
        var data = template.save(new CompoundTag());
        int samples = 0;
        for (var tag : data.getList("blocks", Tag.TAG_COMPOUND)) {
            var block = (CompoundTag)tag;
            if (!block.getCompound("nbt").contains("pigworld:foundation")) continue;
            var pos = block.getList("pos", Tag.TAG_INT);
            if (pos.getInt(0)%4 != 0 || pos.getInt(2)%4 != 0) continue;
            int surface = ground.applyAsInt(pos.getInt(0), pos.getInt(2));
            if (surface == Integer.MIN_VALUE) return Optional.empty();
            low = Math.min(low,surface); high = Math.max(high,surface); samples++;
        }
        if (samples == 0 || high-low > 4) return Optional.empty();
        // The sparse pass above cheaply rejects unsuitable sites; the full plan also checks the approach.
        var terraces = CottageTerraces.plan(template, ground);
        return terraces.map(plan->new GenerationStub(center.atY(plan.originY()+2),builder->builder.addPiece(
                new Piece(context.structureTemplateManager(),templateId,origin.atY(plan.originY()),rotation,plan.columns()))));
    }

    public static final class Piece extends TemplateStructurePiece {
        private static final ResourceLocation ALCHEMIST_COTTAGE = PigWorldMod.id("wilderness/alchemist_cottage");
        private static final DeferredTemplateBlocks ALCHEMIST_BUTTONS =
                new DeferredTemplateBlocks(List.of(Blocks.CHERRY_BUTTON));
        private List<CottageTerraces.Column> terraces=List.of();
        public Piece(StructureTemplateManager manager, ResourceLocation id, BlockPos origin, Rotation rotation) {
            super(PIECE.get(), 0, manager, id, id.toString(), settings(id, rotation), origin);
        }
        public Piece(StructureTemplateManager manager, ResourceLocation id, BlockPos origin, Rotation rotation,List<CottageTerraces.Column> terraces) {
            this(manager,id,origin,rotation);this.terraces=List.copyOf(terraces);refreshBounds();
        }
        public Piece(StructurePieceSerializationContext context, CompoundTag tag) {
            super(PIECE.get(), tag, context.structureTemplateManager(), id -> settings(id, Rotation.valueOf(tag.getString("Rot"))));
            terraces=CottageTerraces.load(tag.getIntArray("Terraces"));refreshBounds();
        }
        private void refreshBounds(){
            boundingBox=template.getBoundingBox(placeSettings,templatePosition);
            for(var c:terraces){
                boundingBox.encapsulate(world(new BlockPos(c.x(),Math.min(c.oldY(),c.newY()),c.z())));
                boundingBox.encapsulate(world(new BlockPos(c.x(),Math.max(c.oldY(),c.newY())+2,c.z())));
            }
        }
        private static StructurePlaceSettings settings(ResourceLocation template, Rotation rotation) {
            var settings = new StructurePlaceSettings().setRotation(rotation).setIgnoreEntities(true)
                    .addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK).addProcessor(new VillageFoundationProcessor());
            if (ALCHEMIST_COTTAGE.equals(template)) settings.addProcessor(ALCHEMIST_BUTTONS);
            if (CARROT_HOUSE.equals(template)) settings.setKnownShape(true).setKeepLiquids(false);
            return settings;
        }
        @Override protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
            super.addAdditionalSaveData(context,tag); tag.putString("Rot",getRotation().name());
            tag.putIntArray("Terraces",CottageTerraces.save(terraces));
        }
        private BlockPos world(BlockPos local) { return StructureTemplate.calculateRelativePosition(placeSettings,local).offset(templatePosition); }
        private BlockPos parsePosition(String text) {
            var p=text.split(","); return world(new BlockPos(Integer.parseInt(p[0]),Integer.parseInt(p[1]),Integer.parseInt(p[2])));
        }
        @Override protected void handleDataMarker(String metadata, BlockPos pos, ServerLevelAccessor level, RandomSource random, BoundingBox box) {
            if (!box.isInside(pos) || !PigWorldConfig.SPAWN_RESIDENTS.get()) return;
            var fields=metadata.split("\\|");
            if (fields.length!=3) return;
            var job=VillagerProfession.parse(fields[0]);
            boolean strategist=job==VillagerProfession.STRATEGIST&&templateName.equals(PigWorldMod.id("wilderness/strategist_cottage").toString());
            boolean alchemistHouse=templateName.equals(ALCHEMIST_COTTAGE.toString());
            boolean carrotNitwit=job==VillagerProfession.NITWIT&&templateName.equals(CARROT_HOUSE.toString());
            if (job!=VillagerProfession.FARMER && job!=VillagerProfession.FISHERMAN && !strategist
                    && !carrotNitwit && !(alchemistHouse&&(job==VillagerProfession.ALCHEMIST||job==VillagerProfession.NITWIT))) return;
            var pig=PigWorldEntities.VILLAGER.get().create(level.getLevel());
            if (pig==null) return;
            if(strategist)pig.grantStrategistQualification();
            if(alchemistHouse&&job==VillagerProfession.ALCHEMIST)pig.grantAlchemistQualification();
            pig.initializeCottageResident(job,parsePosition(fields[1]),fields[2].equals("none")?null:parsePosition(fields[2]));
            pig.moveTo(pos.getX()+.5,pos.getY(),pos.getZ()+.5,0,0);
            pig.finalizeSpawn(level,level.getCurrentDifficultyAt(pos),MobSpawnType.STRUCTURE,null,null);
            level.addFreshEntityWithPassengers(pig);
        }
        @Override public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator, RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos reference) {
            CottageTerraces.place(level,templatePosition,getRotation(),box,terraces);
            if (CARROT_HOUSE.toString().equals(templateName)) {
                // Neighbour updates would break a bed whose other half is in a later chunk.
                var settings = placeSettings.copy().setBoundingBox(box);
                int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
                template.placeInWorld(level, templatePosition, reference, settings, random, flags);
                for (var marker : template.filterBlocks(templatePosition, settings, Blocks.STRUCTURE_BLOCK)) {
                    level.setBlock(marker.pos(), Blocks.AIR.defaultBlockState(), flags);
                    handleDataMarker(marker.nbt().getString("metadata"), marker.pos(), level, random, box);
                }
                return;
            }
            super.postProcess(level,manager,generator,random,box,chunk,reference);
            // TemplateStructurePiece replaces its box during placement; retain the terrain envelope.
            refreshBounds();
            if (ALCHEMIST_COTTAGE.toString().equals(templateName)) ALCHEMIST_BUTTONS.placeInChunk(this, level, box);
            if (templateName.equals(PigWorldMod.id("wilderness/farmer_cottage").toString())) {
                // Template neighbour updates run before skylight exists in a worldgen region.
                // Restore the authored crop after those updates; vanilla can validate it when the chunk is lit.
                for (var crop : template.filterBlocks(templatePosition, placeSettings.copy().setBoundingBox(box), Blocks.CARROTS)) {
                    var at = crop.pos();
                    if (level.isEmptyBlock(at) && level.getBlockState(at.below()).is(Blocks.FARMLAND)) {
                        level.setBlock(at, crop.state(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                        if (level instanceof net.minecraft.server.level.WorldGenRegion)
                            level.getChunk(at).markPosForPostprocessing(at);
                    }
                }
            }
            // Native template placement does not relocate ItemFrame TileX/Y/Z in 1.20.1.
            // Recreate frames from their typed NBT, rotating anchors and facing together.
            for (var value : template.save(new CompoundTag()).getList("entities",Tag.TAG_COMPOUND)) {
                var entry=(CompoundTag)value; var coords=entry.getList("blockPos",Tag.TAG_INT);
                var anchor=world(new BlockPos(coords.getInt(0),coords.getInt(1),coords.getInt(2)));
                if (!box.isInside(anchor)) continue;
                var nbt=entry.getCompound("nbt").copy();
                String id=nbt.getString("id");
                if (!id.equals("minecraft:item_frame") && !id.equals("minecraft:glow_item_frame")) continue;
                var direction=getRotation().rotate(Direction.from3DDataValue(nbt.getByte("Facing")));
                nbt.remove("UUID"); nbt.putInt("TileX",anchor.getX()); nbt.putInt("TileY",anchor.getY()); nbt.putInt("TileZ",anchor.getZ());
                nbt.putByte("Facing",(byte)direction.get3DDataValue());
                ItemFrame frame=id.equals("minecraft:glow_item_frame") ? new GlowItemFrame(level.getLevel(),anchor,direction) : new ItemFrame(level.getLevel(),anchor,direction);
                // load() reads Pos before Tile coordinates; supply a sane relocated position too.
                var position=new net.minecraft.nbt.ListTag();
                position.add(net.minecraft.nbt.DoubleTag.valueOf(anchor.getX()+.5));
                position.add(net.minecraft.nbt.DoubleTag.valueOf(anchor.getY()+.5));
                position.add(net.minecraft.nbt.DoubleTag.valueOf(anchor.getZ()+.5)); nbt.put("Pos",position);
                frame.load(nbt); level.addFreshEntity(frame);
            }
        }
    }
}
