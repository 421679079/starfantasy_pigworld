package com.starfantasy.pigworld;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.fluids.FluidUtil;

public final class SeawaterFilterBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public SeawaterFilterBlock() {
        super(Properties.of().mapColor(MapColor.GOLD).strength(2.5F, 6).sound(SoundType.METAL).noOcclusion());
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) { return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()); }
    @Override public BlockState rotate(BlockState state, Rotation rotation) { return state.setValue(FACING, rotation.rotate(state.getValue(FACING))); }
    @Override public BlockState mirror(BlockState state, Mirror mirror) { return state.rotate(mirror.getRotation(state.getValue(FACING))); }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new SeawaterFilterBlockEntity(pos, state); }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        ItemStack filled;
        if (held.is(Items.GLASS_BOTTLE)) {
            if (level.isClientSide) return InteractionResult.SUCCESS;
            filled = PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.WATER);
            level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1, 1);
        } else {
            if (held.isEmpty()) return InteractionResult.PASS;
            var outlet = FluidUtil.getFluidHandler(level, pos, hit.getDirection()).resolve();
            if (outlet.isEmpty()) return InteractionResult.PASS;
            var result = FluidUtil.tryFillContainer(held, outlet.get(), Integer.MAX_VALUE,
                    level.isClientSide ? null : player, !level.isClientSide);
            if (!result.isSuccess()) return InteractionResult.PASS;
            if (level.isClientSide) return InteractionResult.SUCCESS;
            filled = result.getResult();
        }
        player.awardStat(Stats.ITEM_USED.get(held.getItem()));
        player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, filled));
        level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
        return InteractionResult.CONSUME;
    }
}
