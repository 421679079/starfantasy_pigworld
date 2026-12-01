package com.starfantasy.pigworld.pigbin.menu;

import com.starfantasy.pigworld.pigbin.block.BigPigBinBlockEntity;
import com.starfantasy.pigworld.pigbin.gacha.GachaReward;
import com.starfantasy.pigworld.pigbin.registry.PigBinRegistry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

public final class BigPigBinGachaPoolMenu extends AbstractContainerMenu {
    private final BigPigBinBlockEntity blockEntity;
    private final BlockPos pos;
    private final int rarity;
    private final List<GachaReward> rewards;
    private ResourceLocation targetItem;
    private int targetCounter;
    private int targetRequiredHits;

    public BigPigBinGachaPoolMenu(int containerId, Inventory playerInventory, FriendlyByteBuf buffer) {
        this(containerId, playerInventory, clientData(playerInventory, buffer));
    }

    public BigPigBinGachaPoolMenu(int containerId, Inventory playerInventory, BigPigBinBlockEntity blockEntity, int rarity, List<GachaReward> rewards, @Nullable ResourceLocation targetItem, int targetCounter, int targetRequiredHits) {
        this(containerId, playerInventory, blockEntity, blockEntity == null ? BlockPos.ZERO : blockEntity.getBlockPos(), rarity, rewards, targetItem, targetCounter, targetRequiredHits);
    }

    private BigPigBinGachaPoolMenu(int containerId, Inventory playerInventory, ClientData clientData) {
        this(containerId, playerInventory, clientData.blockEntity(), clientData.pos(), clientData.rarity(), clientData.rewards(), clientData.targetItem(), clientData.targetCounter(), clientData.targetRequiredHits());
    }

    private BigPigBinGachaPoolMenu(int containerId, Inventory playerInventory, @Nullable BigPigBinBlockEntity blockEntity, BlockPos pos, int rarity, List<GachaReward> rewards, @Nullable ResourceLocation targetItem, int targetCounter, int targetRequiredHits) {
        super(PigBinRegistry.BIG_PIG_BIN_GACHA_POOL_MENU.get(), containerId);
        this.blockEntity = blockEntity;
        this.pos = pos;
        this.rarity = Math.max(1, Math.min(4, rarity));
        this.rewards = List.copyOf(rewards);
        this.targetItem = targetItem;
        this.targetCounter = Math.max(0, targetCounter);
        this.targetRequiredHits = Math.max(1, targetRequiredHits);
    }

    public BlockPos pos() {
        return pos;
    }

    public int rarity() {
        return rarity;
    }

    public List<GachaReward> rewards() {
        return rewards;
    }

    @Nullable
    public ResourceLocation targetItem() {
        return targetItem;
    }

    public int targetCounter() {
        return targetCounter;
    }

    public int targetRequiredHits() {
        return targetRequiredHits;
    }

    public boolean isTargeted(ResourceLocation itemId) {
        return targetItem != null && targetItem.equals(itemId);
    }

    public void updateTarget(@Nullable ResourceLocation itemId, int counter, int requiredHits) {
        targetItem = itemId;
        targetCounter = Math.max(0, counter);
        targetRequiredHits = Math.max(1, requiredHits);
    }

    @Override
    public boolean stillValid(Player player) {
        if (blockEntity == null || player.level().getBlockEntity(pos) != blockEntity) {
            return false;
        }
        if (!player.level().isClientSide && !blockEntity.isOwner(player)) {
            return false;
        }
        return player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    private static ClientData clientData(Inventory inventory, FriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        int rarity = buffer.readVarInt();
        int count = buffer.readVarInt();
        List<GachaReward> rewards = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            ResourceLocation itemId = buffer.readResourceLocation();
            int itemCount = buffer.readVarInt();
            rewards.add(new GachaReward(itemId, itemCount));
        }
        ResourceLocation targetItem = buffer.readBoolean() ? buffer.readResourceLocation() : null;
        int targetCounter = buffer.readVarInt();
        int targetRequiredHits = buffer.readVarInt();
        BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
        BigPigBinBlockEntity bin = blockEntity instanceof BigPigBinBlockEntity foundBin ? foundBin : null;
        return new ClientData(bin, pos, rarity, rewards, targetItem, targetCounter, targetRequiredHits);
    }

    private record ClientData(@Nullable BigPigBinBlockEntity blockEntity, BlockPos pos, int rarity, List<GachaReward> rewards, @Nullable ResourceLocation targetItem, int targetCounter, int targetRequiredHits) {
    }
}
