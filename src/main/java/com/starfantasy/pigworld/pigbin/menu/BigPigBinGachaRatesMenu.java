package com.starfantasy.pigworld.pigbin.menu;

import com.starfantasy.pigworld.pigbin.block.BigPigBinBlockEntity;
import com.starfantasy.pigworld.pigbin.config.PigBinConfig;
import com.starfantasy.pigworld.pigbin.registry.PigBinRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

public final class BigPigBinGachaRatesMenu extends AbstractContainerMenu {
    private static final int DATA_SIZE = 8;
    private static final int WEIGHT_DATA_START = 0;
    private static final int PITY_DATA_START = 4;
    private final BigPigBinBlockEntity blockEntity;
    private final BlockPos pos;
    private final ContainerData data;

    public BigPigBinGachaRatesMenu(int containerId, Inventory playerInventory, FriendlyByteBuf buffer) {
        this(containerId, playerInventory, blockEntityFromBuffer(playerInventory, buffer), new SimpleContainerData(DATA_SIZE));
    }

    public BigPigBinGachaRatesMenu(int containerId, Inventory playerInventory, BigPigBinBlockEntity blockEntity) {
        this(containerId, playerInventory, blockEntity, serverData());
    }

    private BigPigBinGachaRatesMenu(int containerId, Inventory playerInventory, @Nullable BigPigBinBlockEntity blockEntity, ContainerData data) {
        super(PigBinRegistry.BIG_PIG_BIN_GACHA_RATES_MENU.get(), containerId);
        this.blockEntity = blockEntity;
        this.pos = blockEntity == null ? BlockPos.ZERO : blockEntity.getBlockPos();
        this.data = data;
        addDataSlots(data);
    }

    public BlockPos pos() {
        return pos;
    }

    public int weight(int rarity) {
        if (rarity < 1 || rarity > 4) {
            return 0;
        }
        return Math.max(0, data.get(WEIGHT_DATA_START + rarity - 1));
    }

    public int pityTarget(int rarity) {
        if (rarity < 1 || rarity > 4) {
            return 0;
        }
        return Math.max(0, data.get(PITY_DATA_START + rarity - 1));
    }

    public int totalWeight() {
        int total = 0;
        for (int rarity = 1; rarity <= 4; rarity++) {
            total += weight(rarity);
        }
        return total;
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

    private static ContainerData serverData() {
        return new ContainerData() {
            @Override
            public int get(int index) {
                if (index >= WEIGHT_DATA_START && index < PITY_DATA_START) {
                    return PigBinConfig.gachaWeight(index - WEIGHT_DATA_START + 1);
                }
                if (index >= PITY_DATA_START && index < DATA_SIZE) {
                    return PigBinConfig.gachaPity(index - PITY_DATA_START + 1);
                }
                return 0;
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
}
