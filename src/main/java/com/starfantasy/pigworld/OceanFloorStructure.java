package com.starfantasy.pigworld;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** The anchor marks the first water block over the seabed in the authored template. */
public final class OceanFloorStructure extends Structure {
    public static final Codec<OceanFloorStructure> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            settingsCodec(instance),
            ResourceLocation.CODEC.fieldOf("template").forGetter(s -> s.template),
            BlockPos.CODEC.fieldOf("seabed_anchor").forGetter(s -> s.anchor),
            Codec.intRange(1, 128).fieldOf("minimum_depth").forGetter(s -> s.minimumDepth)
    ).apply(instance, OceanFloorStructure::new));

    private final ResourceLocation template;
    private final BlockPos anchor;
    private final int minimumDepth;

    private OceanFloorStructure(StructureSettings settings, ResourceLocation template, BlockPos anchor, int minimumDepth) {
        super(settings);
        this.template = template;
        this.anchor = anchor;
        this.minimumDepth = minimumDepth;
    }

    @Override public StructureType<?> type() { return WildernessCottageStructure.OCEAN_FLOOR.get(); }

    @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        var center = c.chunkPos().getMiddleBlockPosition(0);
        int sea = c.chunkGenerator().getSeaLevel();
        if (!biomes().contains(c.biomeSource().getNoiseBiome(center.getX() >> 2, sea >> 2,
                center.getZ() >> 2, c.randomState().sampler()))) return Optional.empty();

        var authored = c.structureTemplateManager().get(template);
        if (authored.isEmpty()) return Optional.empty();
        var size = authored.get().getSize();
        var rotation = Rotation.getRandom(c.random());
        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
        for (int x : new int[]{0, anchor.getX(), size.getX() - 1}) {
            for (int z : new int[]{0, anchor.getZ(), size.getZ() - 1}) {
                var site = center.offset(new BlockPos(x - anchor.getX(), 0, z - anchor.getZ()).rotate(rotation));
                int floor = c.chunkGenerator().getBaseHeight(site.getX(), site.getZ(), Heightmap.Types.OCEAN_FLOOR_WG,
                        c.heightAccessor(), c.randomState());
                low = Math.min(low, floor);
                high = Math.max(high, floor);
                if (sea - high < minimumDepth || high - low > 2) return Optional.empty();
            }
        }
        int radius = Math.max(Math.max(anchor.getX(), size.getX()-1-anchor.getX()),
                Math.max(anchor.getZ(), size.getZ()-1-anchor.getZ()));
        if (DriftBottleStructure.nearGardenSite(c, center, radius)) return Optional.empty();
        var seabed = center.atY(low);
        var origin = seabed.subtract(anchor.rotate(rotation));
        return Optional.of(new GenerationStub(seabed, pieces -> pieces.addPiece(
                new DriftBottleStructure.Piece(c.structureTemplateManager(), template, origin, rotation))));
    }
}
