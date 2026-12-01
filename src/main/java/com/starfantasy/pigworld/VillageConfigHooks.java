package com.starfantasy.pigworld;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

public final class VillageConfigHooks {
    public static List<Holder<StructureSet>> structureSets(List<Holder<StructureSet>> sets) {
        var result = new ArrayList<Holder<StructureSet>>(sets.size());
        Holder<StructureSet> garden = null;
        StructureSet scenery = null;
        for (var holder : sets) {
            var setId = holder.unwrapKey().map(key -> key.location()).orElse(null);
            String biome;
            if (PigWorldMod.id("pig_world").equals(setId)) biome = PigWorldConfig.GARDEN;
            else if (PigWorldMod.id("far_dream_ocean").equals(setId)) biome = PigWorldConfig.OCEAN;
            else if (PigWorldMod.id(PigWorldConfig.OCEAN_SURFACE).equals(setId)) biome = PigWorldConfig.OCEAN_SURFACE;
            else if (PigWorldMod.id(PigWorldConfig.SCENERY).equals(setId)) {
                scenery = holder.value();
                continue;
            }
            else {
                result.add(holder);continue;
            }
            var entries=new ArrayList<StructureSet.StructureSelectionEntry>();
            for(var entry:holder.value().structures()){
                var id=entry.structure().unwrapKey().orElseThrow().location();
                var options=PigWorldConfig.STRUCTURES.get(id.getPath());
                if(options==null)throw new IllegalStateException("Missing structure settings: "+id);
                if(options.enabled().get())entries.add(new StructureSet.StructureSelectionEntry(entry.structure(),options.weight().get()));
            }
            if (entries.isEmpty()) continue;
            int salt = switch (biome) {
                case PigWorldConfig.OCEAN -> 29482157;
                case PigWorldConfig.OCEAN_SURFACE -> 91463573;
                default -> 10387312;
            };
            var configured = Holder.direct(new StructureSet(entries, new SharedStructurePlacement(
                    PigWorldConfig.spacing(biome), PigWorldConfig.separation(biome), salt)));
            result.add(configured);
            if (biome.equals(PigWorldConfig.GARDEN)) garden = configured;
        }
        if (scenery != null && PigWorldConfig.SCENERY_ENABLED.get()) {
            int spacing = PigWorldConfig.SCENERY_SPACING.get();
            int separation = Math.min(PigWorldConfig.SCENERY_SEPARATION.get(), spacing - 1);
            result.add(Holder.direct(new StructureSet(scenery.structures(), new GardenSceneryPlacement(spacing, separation, garden))));
        }
        return List.copyOf(result);
    }

    public static StructureTemplate residents(ResourceLocation id, StructureTemplate template, HolderGetter<Block> blocks) {
        if (!id.getNamespace().equals(PigWorldMod.ID) || !id.getPath().startsWith("pig_village/")) return template;
        var configured = PigWorldConfig.RESIDENT_COUNTS.get(id.getPath().substring("pig_village/".length()));
        if (configured == null && PigWorldConfig.SPAWN_RESIDENTS.get()) return template;
        var data = template.save(new CompoundTag());
        var entities = data.getList("entities", Tag.TAG_COMPOUND);
        var authored = new ArrayList<CompoundTag>();
        var others = new ListTag();
        for (var tag : entities) {
            var entity = (CompoundTag) tag;
            if (entity.getCompound("nbt").getString("id").equals(PigWorldMod.ID + ":pig_villager")) authored.add(entity);
            else others.add(entity);
        }
        int count = PigWorldConfig.SPAWN_RESIDENTS.get() ? configured.get() : 0;
        if (count == authored.size()) return template;
        var positions = safePositions(data, blocks);
        for (int i = 0; i < count; i++) {
            CompoundTag entity;
            if (i < authored.size()) entity = authored.get(i).copy();
            else if (!positions.isEmpty()) {
                var pos = positions.get((i - authored.size()) % positions.size());
                entity = new CompoundTag();
                var location = new ListTag();
                location.add(DoubleTag.valueOf(pos.getX() + .5)); location.add(DoubleTag.valueOf(pos.getY())); location.add(DoubleTag.valueOf(pos.getZ() + .5));
                entity.put("pos", location);
                var blockPos = new ListTag();
                blockPos.add(IntTag.valueOf(pos.getX())); blockPos.add(IntTag.valueOf(pos.getY())); blockPos.add(IntTag.valueOf(pos.getZ()));
                entity.put("blockPos", blockPos);
                var nbt = new CompoundTag(); nbt.putString("id", PigWorldMod.ID + ":pig_villager"); nbt.putBoolean("PersistenceRequired", true);
                entity.put("nbt", nbt);
            } else if (!authored.isEmpty()) entity = authored.get(i % authored.size()).copy();
            else break; // A data pack may remove every safe floor from the template.
            entity.getCompound("nbt").remove("UUID");
            others.add(entity);
        }
        data.put("entities", others);
        var adjusted = new StructureTemplate();
        adjusted.load(blocks, data);
        return adjusted;
    }

    private static List<BlockPos> safePositions(CompoundTag data, HolderGetter<Block> lookup) {
        var palette = data.getList("palette", Tag.TAG_COMPOUND);
        if (palette.isEmpty()) palette = data.getList("palettes", Tag.TAG_LIST).getList(0);
        var states = new ArrayList<BlockState>();
        for (var tag : palette) states.add(NbtUtils.readBlockState(lookup, (CompoundTag) tag));
        var blocks = new HashMap<BlockPos, BlockState>();
        for (var tag : data.getList("blocks", Tag.TAG_COMPOUND)) {
            var block = (CompoundTag) tag; var pos = block.getList("pos", Tag.TAG_INT);
            blocks.put(new BlockPos(pos.getInt(0), pos.getInt(1), pos.getInt(2)), states.get(block.getInt("state")));
        }
        var size = data.getList("size", Tag.TAG_INT);
        var positions = new ArrayList<BlockPos>();
        blocks.forEach((pos, state) -> {
            if (pos.getY() + 2 < size.getInt(1) && state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, pos)
                    && blocks.getOrDefault(pos.above(), Blocks.STRUCTURE_VOID.defaultBlockState()).isAir()
                    && blocks.getOrDefault(pos.above(2), Blocks.STRUCTURE_VOID.defaultBlockState()).isAir()) positions.add(pos.above());
        });
        positions.sort(Comparator.<BlockPos>comparingInt(BlockPos::getY).thenComparingDouble(pos -> pos.distToCenterSqr(size.getInt(0) / 2.0, pos.getY(), size.getInt(2) / 2.0))
                .thenComparingInt(BlockPos::getX).thenComparingInt(BlockPos::getZ));
        return positions;
    }

    private VillageConfigHooks() { }
}
