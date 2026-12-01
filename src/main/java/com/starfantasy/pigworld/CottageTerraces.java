package com.starfantasy.pigworld;

import java.util.*;
import java.util.function.IntBinaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/** A saved, chunk-order-independent earthwork plan around the actual ground footprint. */
public final class CottageTerraces {
    public static final int MARGIN=8;
    private static final int MAX_RELIEF=4;
    private static final int FLAGS=Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE|Block.UPDATE_SUPPRESS_DROPS;
    private record Cell(int x,int z){}
    private record Step(Cell cell,int height){}
    public record Column(int x,int z,int oldY,int newY){}
    public record Plan(int originY,List<Column> columns){}
    private CottageTerraces(){}

    /** Heights are solid surface block Y, or MIN_VALUE for water/invalid terrain. */
    public static Optional<Plan> plan(StructureTemplate template,IntBinaryOperator height){
        var core=new HashSet<Cell>();
        for(var tag:template.save(new CompoundTag()).getList("blocks",Tag.TAG_COMPOUND)){
            var b=(CompoundTag)tag;
            if(!b.getCompound("nbt").contains("pigworld:foundation"))continue;
            var p=b.getList("pos",Tag.TAG_INT);core.add(new Cell(p.getInt(0),p.getInt(2)));
        }
        if(core.isEmpty())return Optional.empty();
        var natural=new HashMap<Cell,Integer>();int low=Integer.MAX_VALUE,top=Integer.MIN_VALUE;
        for(var c:core){
            int y=height.applyAsInt(c.x,c.z);if(y==Integer.MIN_VALUE)return Optional.empty();
            natural.put(c,y);low=Math.min(low,y);top=Math.max(top,y);
            if(top-low>MAX_RELIEF)return Optional.empty();
        }
        var distance=new HashMap<Cell,Integer>();
        for(var c:core)for(int dx=-MARGIN;dx<=MARGIN;dx++)for(int dz=-MARGIN;dz<=MARGIN;dz++)
            distance.merge(new Cell(c.x+dx,c.z+dz),Math.max(Math.abs(dx),Math.abs(dz)),Math::min);
        for(var c:distance.keySet()){
            int y=natural.computeIfAbsent(c,p->height.applyAsInt(p.x,p.z));
            if(y==Integer.MIN_VALUE||Math.abs((long)y-top)>MAX_RELIEF)return Optional.empty();
        }
        // Fix the house at one height and leave the outer edge at its original height.
        var anchors=new HashMap<Cell,Integer>();
        for(var c:distance.keySet())if(core.contains(c)||distance.get(c)==MARGIN)
            anchors.put(c,core.contains(c)?top:natural.get(c));
        var upper=spread(distance.keySet(),anchors);
        var negative=new HashMap<Cell,Integer>();anchors.forEach((c,y)->negative.put(c,-y));
        var lower=spread(distance.keySet(),negative);
        var desired=new HashMap<Cell,Integer>();
        for(var c:distance.keySet()){
            int min=-lower.get(c),max=upper.get(c);
            if(min>max)return Optional.empty(); // A cliff cannot meet the fixed boundary safely.
            int reach=Math.max(0,(distance.get(c)-1)/2);
            int terrace=Math.max(top-reach,Math.min(top+reach,natural.get(c)));
            desired.put(c,Math.max(min,Math.min(max,terrace)));
        }
        // Enforce at most one block between all neighbouring columns, including diagonals.
        var finished=spread(distance.keySet(),desired);int base=top-1;
        var columns=distance.keySet().stream().sorted(Comparator.comparingInt(Cell::x).thenComparingInt(Cell::z))
                .map(c->new Column(c.x,c.z,natural.get(c)-base,finished.get(c)-base)).toList();
        return Optional.of(new Plan(base,columns));
    }
    private static Map<Cell,Integer> spread(Set<Cell> cells,Map<Cell,Integer> seeds){
        var values=new HashMap<Cell,Integer>(seeds);
        var queue=new PriorityQueue<Step>(Comparator.comparingInt(Step::height));
        seeds.forEach((c,y)->queue.add(new Step(c,y)));
        while(!queue.isEmpty()){
            var step=queue.remove();if(step.height!=values.get(step.cell))continue;
            for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++){
                if(dx==0&&dz==0)continue;
                var next=new Cell(step.cell.x+dx,step.cell.z+dz);int y=step.height+1;
                if(cells.contains(next)&&y<values.getOrDefault(next,Integer.MAX_VALUE)){
                    values.put(next,y);queue.add(new Step(next,y));
                }
            }
        }
        return values;
    }
    public static int[] save(List<Column> columns){
        int[] data=new int[columns.size()*4];int i=0;
        for(var c:columns){data[i++]=c.x;data[i++]=c.z;data[i++]=c.oldY;data[i++]=c.newY;}return data;
    }
    public static List<Column> load(int[] data){
        if(data.length%4!=0)throw new IllegalArgumentException("Invalid cottage terrace plan");
        var result=new ArrayList<Column>();
        for(int i=0;i<data.length;i+=4)result.add(new Column(data[i],data[i+1],data[i+2],data[i+3]));return List.copyOf(result);
    }
    public static void place(WorldGenLevel level,BlockPos origin,Rotation rotation,BoundingBox clip,List<Column> columns){
        for(var c:columns){
            if(c.oldY==c.newY)continue;
            var ground=origin.offset(new BlockPos(c.x,c.newY,c.z).rotate(rotation));
            placeColumn(level, ground, origin.getY() + c.oldY, clip, PigWorldContent.BLUSH_TURF.get().defaultBlockState());
        }
    }

    static void placeColumn(WorldGenLevel level, BlockPos ground, int old, BoundingBox clip, BlockState top) {
        if (!clip.isInside(ground)) return;
        int target = ground.getY();
        // Remove plants on changed terrain before lifting/lowering their support.
        for (int y = old + 1; y <= old + 2; y++) {
            var p = ground.atY(y);
            if (clip.isInside(p) && level.getBlockState(p).getBlock() instanceof BushBlock)
                level.setBlock(p, Blocks.AIR.defaultBlockState(), FLAGS);
        }
        for (int y = target + 1; y <= old; y++) {
            var p = ground.atY(y);
            if (clip.isInside(p)) level.setBlock(p, Blocks.AIR.defaultBlockState(), FLAGS);
        }
        // Replace the former grass surface too, so exposed sides remain soil.
        for (int y = Math.min(old, target); y < target; y++) {
            var p = ground.atY(y);
            if (clip.isInside(p)) level.setBlock(p, PigWorldContent.ROSE_SOIL.get().defaultBlockState(), FLAGS);
        }
        level.setBlock(ground, top, FLAGS);
    }
}
