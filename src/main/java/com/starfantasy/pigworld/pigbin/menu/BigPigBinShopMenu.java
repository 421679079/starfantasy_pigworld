package com.starfantasy.pigworld.pigbin.menu;

import com.starfantasy.pigworld.pigbin.block.BigPigBinBlockEntity;
import com.starfantasy.pigworld.pigbin.data.PigBinData;
import com.starfantasy.pigworld.pigbin.registry.PigBinRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

public final class BigPigBinShopMenu extends AbstractContainerMenu {
    private static final int DATA_SIZE = 4;
    private final BigPigBinBlockEntity blockEntity;
    private final BlockPos pos;
    private final ContainerData data;

    public BigPigBinShopMenu(int containerId, Inventory playerInventory, FriendlyByteBuf buffer) {
        this(containerId, playerInventory, blockEntityFromBuffer(playerInventory, buffer), new SimpleContainerData(DATA_SIZE));
    }

    public BigPigBinShopMenu(int containerId, Inventory playerInventory, BigPigBinBlockEntity blockEntity) {
        this(containerId, playerInventory, blockEntity, serverData(playerInventory));
    }

    private BigPigBinShopMenu(int containerId, Inventory playerInventory, @Nullable BigPigBinBlockEntity blockEntity, ContainerData data) {
        super(PigBinRegistry.BIG_PIG_BIN_SHOP_MENU.get(), containerId);
        this.blockEntity = blockEntity;
        this.pos = blockEntity == null ? BlockPos.ZERO : blockEntity.getBlockPos();
        this.data = data;
        addDataSlots(data);
    }

    public BigPigBinBlockEntity blockEntity() {
        return blockEntity;
    }

    public BlockPos pos() {
        return pos;
    }

    public long balanceUnits() {
        return combine(data.get(0), data.get(1), data.get(2), data.get(3));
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

    private static BigPigBinBlockEntity blockEntityFromBuffer(Inventory inventory, FriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
        if (blockEntity instanceof BigPigBinBlockEntity bin) {
            return bin;
        }
        return null;
    }

    private static ContainerData serverData(Inventory inventory) {
        Player player = inventory.player;
        return new ContainerData() {
            @Override
            public int get(int index) {
                if (!(player instanceof ServerPlayer serverPlayer)) {
                    return 0;
                }
                return split(PigBinData.get(serverPlayer.server).balance(player.getUUID()), index);
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int getCount() {
                return DATA_SIZE;
            }
        };
    }

    private static int split(long value, int part) {
        return (int) ((value >>> (part * 16)) & 0xFFFFL);
    }

    private static long combine(int part0, int part1, int part2, int part3) {
        return part(part0) | (part(part1) << 16) | (part(part2) << 32) | (part(part3) << 48);
    }

    private static long part(int value) {
        return value & 0xFFFFL;
    }
}
