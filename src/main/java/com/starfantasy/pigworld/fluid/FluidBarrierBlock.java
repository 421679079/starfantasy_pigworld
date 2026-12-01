package com.starfantasy.pigworld.fluid;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The complete restoration record lives in the saved block state, including flowing/falling levels. */
public final class FluidBarrierBlock extends Block implements LiquidBlockContainer {
    public static final BooleanProperty LAVA=BooleanProperty.create("lava");
    public static final IntegerProperty LEVEL=LiquidBlock.LEVEL;
    public FluidBarrierBlock(){
        super(Properties.of().mapColor(MapColor.NONE).noCollission().noOcclusion().noLootTable().replaceable()
            .strength(0,3600000).pushReaction(PushReaction.DESTROY).isSuffocating((s,l,p)->false).isViewBlocking((s,l,p)->false));
        registerDefaultState(stateDefinition.any().setValue(LAVA,false).setValue(LEVEL,0));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(LAVA,LEVEL);}
    public BlockState record(BlockState original){return defaultBlockState().setValue(LAVA,original.is(Blocks.LAVA)).setValue(LEVEL,original.getValue(LiquidBlock.LEVEL));}
    public static BlockState original(BlockState state){return (state.getValue(LAVA)?Blocks.LAVA:Blocks.WATER).defaultBlockState().setValue(LiquidBlock.LEVEL,state.getValue(LEVEL));}
    @Override public RenderShape getRenderShape(BlockState state){return RenderShape.INVISIBLE;}
    @Override public VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){return Shapes.empty();}
    @Override public boolean canPlaceLiquid(BlockGetter level,BlockPos pos,BlockState state,Fluid fluid){return false;}
    @Override public boolean placeLiquid(LevelAccessor level,BlockPos pos,BlockState state,FluidState fluid){return false;}
    @Override public void onPlace(BlockState state,Level level,BlockPos pos,BlockState previous,boolean moving){
        if(level instanceof ServerLevel server){FluidRepulsion.remember(server,pos);server.scheduleTick(pos,this,5);}
    }
    @Override public void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving){
        if(level instanceof ServerLevel server&&!next.is(this))FluidRepulsion.forget(server,pos);
        super.onRemove(state,level,pos,next,moving);
    }
    @Override public void tick(BlockState state,ServerLevel level,BlockPos pos,RandomSource random){
        FluidRepulsion.remember(level,pos);
        if(FluidRepulsion.protectedAt(level,pos,state.getValue(LAVA)))level.scheduleTick(pos,this,5);
        else FluidRepulsion.restore(level,pos);
    }
}
