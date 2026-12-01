package com.starfantasy.pigworld.pigbin.block;

import com.starfantasy.pigworld.pigbin.data.BinRecord;
import com.starfantasy.pigworld.pigbin.data.BinRelocation;
import com.starfantasy.pigworld.pigbin.data.PigBinData;
import com.starfantasy.pigworld.pigbin.registry.PigBinRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;

public final class BigPigBinBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public BigPigBinBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BigPigBinBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide || !(placer instanceof ServerPlayer player)) {
            return;
        }
        if (level.getBlockEntity(pos) instanceof BigPigBinBlockEntity bin) {
            PigBinData data = PigBinData.get(player.server);
            boolean relocating = BinRelocation.isPreparing(player, pos);
            if (!relocating && !data.canPlaceBin(player.getUUID())) {
                player.sendSystemMessage(Component.translatable("message.starfantasy_pigworld.big_pig_bin.over_limit_recovered").withStyle(ChatFormatting.RED));
                level.removeBlock(pos, false);
                if (!player.getAbilities().instabuild) {
                    Block.popResource(level, pos, new ItemStack(PigBinRegistry.BIG_PIG_BIN_ITEM.get()));
                }
                return;
            }

            bin.setOwner(player);
            data.unlockedSellSlots(player.getUUID());
            if (!relocating) {
                data.registerBin(player.server, new BinRecord(bin.binId(), player.getUUID(), player.getGameProfile().getName(), PigBinData.dimensionId(level), pos));
            }
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer serverPlayer) || !(level.getBlockEntity(pos) instanceof BigPigBinBlockEntity bin)) {
            return InteractionResult.CONSUME;
        }
        if (!bin.isOwner(player)) {
            Component owner = bin.ownerName().isBlank() ? Component.translatable("message.starfantasy_pigworld.big_pig_bin.unknown_owner") : Component.literal(bin.ownerName());
            serverPlayer.displayClientMessage(Component.translatable("message.starfantasy_pigworld.big_pig_bin.other_owner", owner), true);
            return InteractionResult.CONSUME;
        }
        NetworkHooks.openScreen(serverPlayer, bin, pos);
        return InteractionResult.CONSUME;
    }

    @Override
    public void attack(BlockState state, Level level, BlockPos pos, Player player) {
        if (!level.isClientSide && player.isShiftKeyDown() && player instanceof ServerPlayer serverPlayer) {
            collect(level, pos, serverPlayer);
        }
        super.attack(state, level, pos, player);
    }

    @Override
    public void onRemove(BlockState oldState, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!level.isClientSide && !oldState.is(newState.getBlock()) && level.getServer() != null && level.getBlockEntity(pos) instanceof BigPigBinBlockEntity bin) {
            PigBinData.get(level.getServer()).unregisterBin(level.getServer(), bin.binId());
        }
        super.onRemove(oldState, level, pos, newState, moving);
    }

    @Override
    public float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return 0.0F;
    }

    public static boolean collect(Level level, BlockPos pos, ServerPlayer player) {
        if (!(level.getBlockEntity(pos) instanceof BigPigBinBlockEntity bin)) {
            return false;
        }
        if (!bin.isOwner(player)) {
            player.displayClientMessage(Component.translatable("message.starfantasy_pigworld.big_pig_bin.collect_owner_only"), true);
            return false;
        }

        bin.dropInventory(level);
        Block.popResource(level, pos, new ItemStack(PigBinRegistry.BIG_PIG_BIN_ITEM.get()));
        PigBinData.get(player.server).unregisterBin(player.server, bin.binId());
        level.removeBlock(pos, false);
        player.displayClientMessage(Component.translatable("message.starfantasy_pigworld.big_pig_bin.collected"), true);
        return true;
    }
}
