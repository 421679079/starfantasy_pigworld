package com.starfantasy.pigworld;

import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.placement.*;

/** Native random-spread lattice with a reserved origin and bounded structure footprints. */
public final class SharedStructurePlacement extends RandomSpreadStructurePlacement {
    public static final int MAX_RADIUS=112;
    public static final int MIN_SEPARATION=16;
    public static final int SPRING_MARGIN=8;
    public SharedStructurePlacement(int spacing,int separation){
        this(spacing, separation, 10387312);
    }
    public SharedStructurePlacement(int spacing, int separation, int salt) {
        super(spacing,separation,RandomSpreadType.LINEAR,salt);
        if(separation<0||spacing<=separation)throw new IllegalArgumentException("Invalid structure spacing");
    }
    public static boolean touchesSpring(int minX,int minZ,int maxX,int maxZ){
        return maxX>=StarSpringSite.MIN_X-SPRING_MARGIN&&minX<=StarSpringSite.MAX_X+SPRING_MARGIN
                &&maxZ>=StarSpringSite.MIN_Z-SPRING_MARGIN&&minZ<=StarSpringSite.MAX_Z+SPRING_MARGIN;
    }
    public static boolean safeBounds(ChunkPos chunk,BoundingBox box){
        int x=chunk.getMiddleBlockX(),z=chunk.getMiddleBlockZ();
        return box.minX()>=x-MAX_RADIUS&&box.maxX()<=x+MAX_RADIUS
                &&box.minZ()>=z-MAX_RADIUS&&box.maxZ()<=z+MAX_RADIUS
                &&!touchesSpring(box.minX(),box.minZ(),box.maxX(),box.maxZ());
    }
    @Override protected boolean isPlacementChunk(ChunkGeneratorStructureState state,int x,int z){
        var center=new ChunkPos(x,z);
        return !touchesSpring(center.getMiddleBlockX()-MAX_RADIUS,center.getMiddleBlockZ()-MAX_RADIUS,
                center.getMiddleBlockX()+MAX_RADIUS,center.getMiddleBlockZ()+MAX_RADIUS)
                &&super.isPlacementChunk(state,x,z);
    }
}
