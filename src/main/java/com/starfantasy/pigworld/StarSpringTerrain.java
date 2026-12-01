package com.starfantasy.pigworld;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;

/** Keep the authored pond rigid; blend only its surroundings into the existing terrain. */
public final class StarSpringTerrain {
    public static final int FLAGS=Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE|Block.UPDATE_SUPPRESS_DROPS;
    private static final int MARGIN=8;
    private record Piece(int x,int y,int z,BlockState state){}
    public record Result(int baseY,int bottom){}
    private static long column(int x,int z){return BlockPos.asLong(x,0,z);}
    private static boolean groundMaterial(BlockState state){
        return state.is(PigWorldContent.ROSE_SOIL.get())||state.is(PigWorldContent.BLUSH_TURF.get());
    }
    private static boolean plant(BlockState state){return state.getBlock() instanceof BushBlock;}
    private static int ground(ServerLevel level,int x,int z){
        int y=level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z)-1;
        while(y>level.getMinBuildHeight()){
            var pos=new BlockPos(x,y,z);var state=level.getBlockState(pos);
            if(!state.is(BlockTags.LOGS)&&!state.is(BlockTags.LEAVES)&&level.getFluidState(pos).isEmpty()
                    &&state.isFaceSturdy(level,pos,net.minecraft.core.Direction.UP))return y;
            y--;
        }
        return y;
    }
    public static Result place(ServerLevel level,StructureTemplate template){
        var nbt=template.save(new CompoundTag());var palette=new ArrayList<BlockState>();
        for(var tag:nbt.getList("palette",Tag.TAG_COMPOUND))palette.add(NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(),(CompoundTag)tag));
        var ignored=new HashSet<Block>();var rigid=new HashSet<BlockPos>();var plants=new ArrayList<Piece>();
        for(var state:palette)if(state.isAir()||groundMaterial(state)||plant(state))ignored.add(state.getBlock());
        for(var tag:nbt.getList("blocks",Tag.TAG_COMPOUND)){
            var entry=(CompoundTag)tag;var xyz=entry.getList("pos",Tag.TAG_INT);var state=palette.get(entry.getInt("state"));
            int x=xyz.getInt(0)+StarSpringSite.MIN_X,y=xyz.getInt(1),z=xyz.getInt(2)+StarSpringSite.MIN_Z;
            if(plant(state))plants.add(new Piece(x,y,z,state));
            else if(!ignored.contains(state.getBlock())&&!state.is(BlockTags.LEAVES))rigid.add(new BlockPos(x,0,z));
        }
        if(rigid.isEmpty())throw new IllegalStateException("Spring has no authored footprint");
        int minX=StarSpringSite.MIN_X-MARGIN,maxX=StarSpringSite.MAX_X+MARGIN;
        int minZ=StarSpringSite.MIN_Z-MARGIN,maxZ=StarSpringSite.MAX_Z+MARGIN;
        var terrain=new HashMap<Long,Integer>();
        for(int x=minX;x<=maxX;x++)for(int z=minZ;z<=maxZ;z++)terrain.put(column(x,z),ground(level,x,z));
        // Local median avoids raising the whole garden to a distant hillside/tree's maximum.
        var samples=new ArrayList<Integer>();for(int x:new int[]{-3,0,3})for(int z:new int[]{-3,0,3})samples.add(terrain.get(column(x,z)));
        Collections.sort(samples);int top=Math.min(Math.max(level.getSeaLevel(),samples.get(4)),level.getMaxBuildHeight()-18);
        int base=top-2,bottom=base;
        var newGround=new HashMap<>(terrain);
        for(int x=minX;x<=maxX;x++)for(int z=minZ;z<=maxZ;z++){
            double distance=Double.POSITIVE_INFINITY;
            for(var q:rigid)distance=Math.min(distance,Math.hypot(x-q.getX(),z-q.getZ()));
            double reach=6.5+.7*Math.sin(x*.63+z*.31)+.4*Math.cos(z*.71-x*.27);
            if(distance>=reach)continue;
            boolean core=distance<=1.05;int old=terrain.get(column(x,z));
            double t=Math.max(0,Math.min(1,(distance-1.05)/(reach-1.05)));t=t*t*(3-2*t);
            int target=core?top:(int)Math.round(top+(old-top)*t);
            newGround.put(column(x,z),target);bottom=Math.min(bottom,Math.min(old,target));
            if(!core&&target==old)continue;
            // Clear complete plants before changing their support, without neighbor drops.
            for(int y=old+1;y<=old+2;y++){
                var pos=new BlockPos(x,y,z);if(plant(level.getBlockState(pos)))level.setBlock(pos,Blocks.AIR.defaultBlockState(),FLAGS);
            }
            if(core){
                int upper=Math.max(base+14,old+2);
                for(int y=target+1;y<=upper;y++)level.setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),FLAGS);
            }else if(target<old){
                for(int y=target+1;y<=old+2;y++)level.setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),FLAGS);
                // Lowering the ground can leave a tree suspended above the cut.
                for(int y=old+3;y<=Math.max(old+16,base+14);y++){
                    var pos=new BlockPos(x,y,z);var state=level.getBlockState(pos);
                    if(state.is(BlockTags.LOGS)||state.is(BlockTags.LEAVES)||plant(state))level.setBlock(pos,Blocks.AIR.defaultBlockState(),FLAGS);
                }
            }
            for(int y=old+1;y<target;y++)level.setBlock(new BlockPos(x,y,z),PigWorldContent.ROSE_SOIL.get().defaultBlockState(),FLAGS);
            var surface=new BlockPos(x,target,z);
            level.setBlock(surface,level.getFluidState(surface.above()).isEmpty()?PigWorldContent.BLUSH_TURF.get().defaultBlockState():PigWorldContent.ROSE_SOIL.get().defaultBlockState(),FLAGS);
            // Support the pool's two-block-deep floor if the original column was air/water.
            if(core)for(int y=target-1;y>=base;y--){
                var pos=new BlockPos(x,y,z);if(!level.getBlockState(pos).isFaceSturdy(level,pos,net.minecraft.core.Direction.UP)||!level.getFluidState(pos).isEmpty())
                    level.setBlock(pos,PigWorldContent.ROSE_SOIL.get().defaultBlockState(),FLAGS);
            }
        }
        var origin=new BlockPos(StarSpringSite.MIN_X,base,StarSpringSite.MIN_Z);
        var settings=new StructurePlaceSettings().setIgnoreEntities(true).setKnownShape(true).addProcessor(new BlockIgnoreProcessor(new ArrayList<>(ignored)));
        if(!template.placeInWorld(level,origin,origin,settings,level.random,FLAGS))throw new IllegalStateException("Cannot place spring");
        for(var p:plants){
            int y=newGround.get(column(p.x,p.z))+1;var pos=new BlockPos(p.x,y,p.z);
            if(level.getBlockState(pos).canBeReplaced()&&level.getFluidState(pos).isEmpty()&&p.state.canSurvive(level,pos))level.setBlock(pos,p.state,FLAGS);
        }
        // Natural generation can also leave orphaned tall plants just outside the template.
        for(long key:terrain.keySet()){
            var c=BlockPos.of(key);int low=Math.min(terrain.get(key),newGround.get(key));
            int high=Math.max(base+17,terrain.get(key)+3);
            for(int y=low;y<=high;y++){
                var pos=new BlockPos(c.getX(),y,c.getZ());var state=level.getBlockState(pos);
                if(plant(state)&&!state.canSurvive(level,pos))level.setBlock(pos,Blocks.AIR.defaultBlockState(),FLAGS);
            }
        }
        return new Result(base,bottom);
    }
    private StarSpringTerrain(){}
}
