package com.starfantasy.pigworld;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** A single authored ship with a fixed waterline in every rotation. */
public final class SurfaceBoatStructure extends Structure {
    static final Codec<SurfaceBoatStructure> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            settingsCodec(instance),
            ResourceLocation.CODEC.fieldOf("template").forGetter(s -> s.template),
            BlockPos.CODEC.fieldOf("waterline_anchor").forGetter(s -> s.anchor)
    ).apply(instance, SurfaceBoatStructure::new));

    private final ResourceLocation template;
    private final BlockPos anchor;

    private SurfaceBoatStructure(StructureSettings settings, ResourceLocation template, BlockPos anchor) {
        super(settings);
        this.template = template;
        this.anchor = anchor;
    }

    @Override public StructureType<?> type() { return WildernessCottageStructure.SURFACE_BOAT.get(); }

    @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        var authored = c.structureTemplateManager().get(template);
        if (authored.isEmpty()) return Optional.empty();
        var center = c.chunkPos().getMiddleBlockPosition(c.chunkGenerator().getSeaLevel());
        var rotation = Rotation.getRandom(c.random());
        var size = authored.get().getSize();
        int maxX = size.getX()-1-anchor.getX(), maxZ = size.getZ()-1-anchor.getZ();
        for (int x : new int[]{-anchor.getX(), 0, maxX}) {
            for (int z : new int[]{-anchor.getZ(), 0, maxZ}) {
                var sample = center.offset(new BlockPos(x, 0, z).rotate(rotation));
                if (!GreatPigShipStructure.isOpenWater(c, sample, biomes(), anchor.getY()+2)) return Optional.empty();
            }
        }
        int radius = Math.max(Math.max(anchor.getX(), maxX), Math.max(anchor.getZ(), maxZ));
        if (DriftBottleStructure.nearGardenSite(c, center, radius)) return Optional.empty();
        var origin = center.subtract(anchor.rotate(rotation));
        return Optional.of(new GenerationStub(center, pieces -> pieces.addPiece(
                new GreatPigShipStructure.Tile(c.structureTemplateManager(),template,origin,rotation))));
    }
}
