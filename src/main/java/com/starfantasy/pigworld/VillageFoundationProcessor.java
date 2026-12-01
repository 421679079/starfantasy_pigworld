package com.starfantasy.pigworld;

import com.mojang.serialization.Codec;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
import net.minecraftforge.registries.*;

/** Extend authored ground columns down to nearby terrain, without moving the house. */
public final class VillageFoundationProcessor extends StructureProcessor {
    public static final Codec<VillageFoundationProcessor> CODEC=Codec.unit(new VillageFoundationProcessor());
    public static final DeferredRegister<StructureProcessorType<?>> TYPES=DeferredRegister.create(Registries.STRUCTURE_PROCESSOR,PigWorldMod.ID);
    public static final RegistryObject<StructureProcessorType<VillageFoundationProcessor>> TYPE=TYPES.register("village_foundation",()->()->CODEC);
    @Override protected StructureProcessorType<?> getType(){return TYPE.get();}
    @Override public StructureTemplate.StructureBlockInfo processBlock(LevelReader level,BlockPos origin,BlockPos reference,StructureTemplate.StructureBlockInfo original,StructureTemplate.StructureBlockInfo info,StructurePlaceSettings settings){
        if(info.nbt()==null)return info;
        String pool=info.nbt().getString("pigworld:workstation_pool");
        Block[] choices;
        if(pool.equals("utility")&&info.state().is(Blocks.GOLD_BLOCK))choices=new Block[]{Blocks.BREWING_STAND,Blocks.GRINDSTONE,Blocks.ANVIL,Blocks.STONECUTTER,Blocks.LANTERN,Blocks.BELL,Blocks.END_ROD};
        else if(pool.equals("craft")&&info.state().is(Blocks.NETHERITE_BLOCK))choices=new Block[]{Blocks.LOOM,Blocks.SMITHING_TABLE,Blocks.CAULDRON,Blocks.FURNACE,Blocks.JUKEBOX,Blocks.NOTE_BLOCK,Blocks.BOOKSHELF};
        else return info;
        long seed=level instanceof ServerLevelAccessor server?server.getLevel().getSeed():0;
        // Position + world seed remain stable across chunk order, reloads and repeated placement.
        var random=RandomSource.create(seed^Mth.getSeed(info.pos())^0x6A09E667F3BCC909L);
        var state=choices[random.nextInt(choices.length)].defaultBlockState();
        var direction=Direction.byName(info.nbt().getString("pigworld:workstation_facing"));
        if(direction==null||!direction.getAxis().isHorizontal())direction=Direction.NORTH;
        if(state.hasProperty(BlockStateProperties.HORIZONTAL_FACING))state=state.setValue(BlockStateProperties.HORIZONTAL_FACING,direction);
        if(state.is(Blocks.GRINDSTONE))state=state.setValue(BlockStateProperties.ATTACH_FACE,AttachFace.FLOOR);
        if(state.is(Blocks.BELL))state=state.setValue(BellBlock.ATTACHMENT,BellAttachType.FLOOR);
        if(state.is(Blocks.LANTERN))state=state.setValue(BlockStateProperties.HANGING,false);
        if(state.is(Blocks.END_ROD))state=state.setValue(BlockStateProperties.FACING,Direction.UP);
        // Native placement applies mirror/rotation after processors, exactly once.
        return new StructureTemplate.StructureBlockInfo(info.pos(),state,null);
    }
    @Override public List<StructureTemplate.StructureBlockInfo> finalizeProcessing(ServerLevelAccessor level,BlockPos origin,BlockPos reference,List<StructureTemplate.StructureBlockInfo> original,List<StructureTemplate.StructureBlockInfo> processed,StructurePlaceSettings settings){
        var result=new ArrayList<StructureTemplate.StructureBlockInfo>(processed.size());
        for(var info:processed){
            int foundation=info.nbt()!=null?info.nbt().getInt("pigworld:foundation"):0;
            if(foundation==0){result.add(info);continue;}
            var clip=settings.getBoundingBox();
            if(clip!=null&&!clip.intersects(info.pos().getX(),info.pos().getZ(),info.pos().getX(),info.pos().getZ()))continue;
            result.add(new StructureTemplate.StructureBlockInfo(info.pos(),info.state(),null));
            var material=foundation>=2?PigWorldContent.ROSE_SOIL.get().defaultBlockState():Blocks.CALCITE.defaultBlockState();
            // Landscape foundations can extend to the world floor.
            int maxDepth=foundation==3?Math.max(0,info.pos().getY()-level.getMinBuildHeight()):12;
            for(int depth=1;depth<=maxDepth;depth++){
                BlockPos pos=info.pos().below(depth);if(level.isOutsideBuildHeight(pos))break;
                var existing=level.getBlockState(pos);
                if(!existing.isAir()&&existing.getFluidState().isEmpty()&&!existing.canBeReplaced())break;
                result.add(new StructureTemplate.StructureBlockInfo(pos,material,null));
            }
        }
        return result;
    }
}
