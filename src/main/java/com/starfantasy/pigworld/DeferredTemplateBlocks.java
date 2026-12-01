package com.starfantasy.pigworld;

import java.util.List;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;

/** Skip these blocks during template shape updates. Their support can belong to a later chunk. */
final class DeferredTemplateBlocks extends BlockIgnoreProcessor {
    private final List<Block> blocks;

    DeferredTemplateBlocks(List<Block> blocks) {
        super(blocks);
        this.blocks = List.copyOf(blocks);
    }

    void placeInChunk(TemplateStructurePiece piece, WorldGenLevel level, BoundingBox clip) {
        var settings = piece.placeSettings().copy().setBoundingBox(clip);
        for (var block : blocks) {
            for (var info : piece.template().filterBlocks(piece.templatePosition(), settings, block)) {
                level.setBlock(info.pos(), info.state(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                if (info.nbt() != null) {
                    var entity = level.getBlockEntity(info.pos());
                    if (entity != null) {
                        entity.load(info.nbt().copy());
                        entity.setChanged();
                    }
                }
            }
        }
    }
}
