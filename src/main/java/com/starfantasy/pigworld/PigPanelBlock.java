package com.starfantasy.pigworld;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.shapes.*;

public final class PigPanelBlock extends HorizontalDirectionalBlock {
    public PigPanelBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        for (Direction direction : context.getNearestLookingDirections()) {
            if (!direction.getAxis().isHorizontal()) continue;
            var state=defaultBlockState().setValue(FACING,direction.getOpposite());
            if(state.canSurvive(context.getLevel(),context.getClickedPos()))return state;
        }
        return null;
    }
    @Override public boolean canSurvive(BlockState state,LevelReader level,BlockPos pos) {
        Direction facing=state.getValue(FACING);
        BlockPos support=pos.relative(facing.getOpposite());
        return level.getBlockState(support).isFaceSturdy(level,support,facing);
    }
    @Override public BlockState updateShape(BlockState state,Direction side,BlockState neighbor,LevelAccessor level,BlockPos pos,BlockPos other) {
        return side==state.getValue(FACING).getOpposite()&&!state.canSurvive(level,pos)?Blocks.AIR.defaultBlockState():super.updateShape(state,side,neighbor,level,pos,other);
    }
    @Override public VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context) {
        return switch(state.getValue(FACING)) {
            case NORTH -> Block.box(0,0,14,16,16,16);
            case SOUTH -> Block.box(0,0,0,16,16,2);
            case WEST -> Block.box(14,0,0,16,16,16);
            default -> Block.box(0,0,0,2,16,16);
        };
    }
    @Override public BlockState rotate(BlockState state,Rotation rotation){return state.setValue(FACING,rotation.rotate(state.getValue(FACING)));}
    @Override public BlockState mirror(BlockState state,Mirror mirror){return rotate(state,mirror.getRotation(state.getValue(FACING)));}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING);}
}
