package com.starfantasy.pigworld;

import com.starfantasy.pigworld.table.GameTableEntity;
import com.starfantasy.pigworld.table.TableSessionMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.PushReaction;
import javax.annotation.Nullable;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class GameTableBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final BooleanProperty PLAYER_PLACED = BooleanProperty.create("player_placed");
    private static final VoxelShape FRAME = Shapes.or(
            box(0, 14, 0, 16, 16, 16),
            box(1, 0, 1, 4, 14, 4), box(12, 0, 1, 15, 14, 4),
            box(1, 0, 12, 4, 14, 15), box(12, 0, 12, 15, 14, 15),
            box(4, 11, 1, 12, 14, 3), box(4, 11, 13, 12, 14, 15),
            box(1, 11, 4, 3, 14, 12), box(13, 11, 4, 15, 14, 12));
    private static final VoxelShape NORTH_SOUTH = Shapes.or(FRAME,
            box(2.5, 16, 2.5, 4.5, 17, 4.5), box(11.5, 16, 11.5, 13.5, 17, 13.5));
    private static final VoxelShape EAST_WEST = Shapes.or(FRAME,
            box(11.5, 16, 2.5, 13.5, 17, 4.5), box(2.5, 16, 11.5, 4.5, 17, 13.5));

    public GameTableBlock() {
        super(BlockBehaviour.Properties.of().strength(2.0F, Blocks.BEDROCK.getExplosionResistance())
                .pushReaction(PushReaction.BLOCK).noOcclusion()
                .sound(SoundType.CHERRY_WOOD).mapColor(Blocks.CHERRY_PLANKS.defaultMapColor()));
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(PLAYER_PLACED, false));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GameTableEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isSpectator()) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof GameTableEntity table) {
            var game = table.openGame(level.random);
            player.openMenu(new SimpleMenuProvider((id, inventory, p) ->
                    new TableSessionMenu(game.menuType(), id, inventory, table), game.title()));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof GameTableEntity table) table.payDue(level, false);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof GameTableEntity table)
            table.payDue(server, true);
        super.onRemove(state, level, pos, next, moved);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()).setValue(PLAYER_PLACED, true);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        // BlockItem applies BlockStateTag after getStateForPlacement.
        if (!state.getValue(PLAYER_PLACED)) level.setBlock(pos, state.setValue(PLAYER_PLACED, true), Block.UPDATE_CLIENTS);
        if (level instanceof ServerLevel && placer instanceof Player player && level.getBlockEntity(pos) instanceof GameTableEntity table) {
            table.openGame(player.getRandom());
        }
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PLAYER_PLACED);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? NORTH_SOUTH : EAST_WEST;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return FRAME;
    }
}
