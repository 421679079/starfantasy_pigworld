package com.starfantasy.pigworld.pigbin.menu;

import com.starfantasy.pigworld.pigbin.block.BigPigBinBlockEntity;
import com.starfantasy.pigworld.pigbin.config.PigBinConfig;
import com.starfantasy.pigworld.pigbin.data.PigBinData;
import com.starfantasy.pigworld.pigbin.data.ReceiptHistory;
import com.starfantasy.pigworld.pigbin.network.PigBinNetwork;
import com.starfantasy.pigworld.pigbin.registry.PigBinRegistry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.items.SlotItemHandler;
import org.jetbrains.annotations.Nullable;

public final class BigPigBinMenu extends AbstractContainerMenu {
    private static final int LONG_DATA_PARTS = 4;
    private static final int BALANCE_DATA_START = 0;
    private static final int TOTAL_EARNED_DATA_START = BALANCE_DATA_START + LONG_DATA_PARTS;
    private static final int UNLOCKED_SELL_SLOTS_DATA = TOTAL_EARNED_DATA_START + LONG_DATA_PARTS;
    private static final int RECEIPT_COUNT_DATA = UNLOCKED_SELL_SLOTS_DATA + 1;
    private static final int RECEIPT_DATA_START = RECEIPT_COUNT_DATA + 1;
    private static final int RECEIPT_DATA_WIDTH = LONG_DATA_PARTS * 3;
    private static final int DATA_SIZE = RECEIPT_DATA_START + ReceiptHistory.MAX_ENTRIES * RECEIPT_DATA_WIDTH;
    private static final int SLOT_X = 7;
    private static final int BIN_SLOT_Y = 39;
    private static final int INVENTORY_SLOT_Y = 125;
    private static final int HOTBAR_SLOT_Y = 183;
    private final BigPigBinBlockEntity blockEntity;
    private final BlockPos pos;
    private final ContainerData data;

    public BigPigBinMenu(int containerId, Inventory playerInventory, FriendlyByteBuf buffer) {
        this(containerId, playerInventory, blockEntityFromBuffer(playerInventory, buffer), new SimpleContainerData(DATA_SIZE));
    }

    public BigPigBinMenu(int containerId, Inventory playerInventory, BigPigBinBlockEntity blockEntity) {
        this(containerId, playerInventory, blockEntity, serverData(playerInventory));
        if (playerInventory.player instanceof ServerPlayer serverPlayer) {
            PigBinNetwork.syncInflationTo(serverPlayer, blockEntity.getBlockPos(), PigBinData.get(serverPlayer.server).inflationPercents(serverPlayer.getUUID()));
        }
    }

    private BigPigBinMenu(int containerId, Inventory playerInventory, @Nullable BigPigBinBlockEntity blockEntity, ContainerData data) {
        super(PigBinRegistry.BIG_PIG_BIN_MENU.get(), containerId);
        this.blockEntity = blockEntity;
        this.pos = blockEntity == null ? BlockPos.ZERO : blockEntity.getBlockPos();
        this.data = data;

        if (blockEntity != null) {
            for (int row = 0; row < 3; row++) {
                for (int col = 0; col < 9; col++) {
                    addSlot(new SlotItemHandler(blockEntity.inventory(), col + row * 9, SLOT_X + col * 18, BIN_SLOT_Y + row * 18));
                }
            }
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, SLOT_X + col * 18, INVENTORY_SLOT_Y + row * 18));
            }
        }

        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col, SLOT_X + col * 18, HOTBAR_SLOT_Y));
        }
        addDataSlots(data);
    }

    public BigPigBinBlockEntity blockEntity() {
        return blockEntity;
    }

    public BlockPos pos() {
        return pos;
    }

    public long balanceUnits() {
        return dataLong(BALANCE_DATA_START);
    }

    public long totalEarnedUnits() {
        return dataLong(TOTAL_EARNED_DATA_START);
    }

    public int unlockedSellSlots() {
        int value = data.get(UNLOCKED_SELL_SLOTS_DATA);
        if (value <= 0) {
            return PigBinConfig.initialSellSlots();
        }
        return Math.max(1, Math.min(BigPigBinBlockEntity.SLOT_COUNT, value));
    }

    public ReceiptHistory receiptHistory() {
        int count = Math.max(0, Math.min(ReceiptHistory.MAX_ENTRIES, data.get(RECEIPT_COUNT_DATA)));
        List<ReceiptHistory.Entry> entries = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            int index = RECEIPT_DATA_START + i * RECEIPT_DATA_WIDTH;
            long day = dataLong(index);
            long profit = dataLong(index + LONG_DATA_PARTS);
            long inflationLoss = dataLong(index + LONG_DATA_PARTS * 2);
            entries.add(new ReceiptHistory.Entry(day, profit, inflationLoss));
        }
        return new ReceiptHistory(entries);
    }

    @Override
    public boolean stillValid(Player player) {
        if (blockEntity == null || player.level().getBlockEntity(pos) != blockEntity) {
            return false;
        }
        return player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return result;
        }

        ItemStack stack = slot.getItem();
        result = stack.copy();
        if (index < BigPigBinBlockEntity.SLOT_COUNT) {
            if (!moveItemStackTo(stack, BigPigBinBlockEntity.SLOT_COUNT, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, 0, BigPigBinBlockEntity.SLOT_COUNT, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return result;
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
                PigBinData pigBinData = PigBinData.get(serverPlayer.server);
                if (index == UNLOCKED_SELL_SLOTS_DATA) {
                    return pigBinData.unlockedSellSlots(player.getUUID());
                }
                ReceiptHistory receiptHistory = pigBinData.receiptHistory(player.getUUID());
                if (index == RECEIPT_COUNT_DATA) {
                    return receiptHistory.entries().size();
                }
                if (index >= RECEIPT_DATA_START) {
                    int receiptIndex = (index - RECEIPT_DATA_START) / RECEIPT_DATA_WIDTH;
                    int part = (index - RECEIPT_DATA_START) % RECEIPT_DATA_WIDTH;
                    if (receiptIndex >= receiptHistory.entries().size()) {
                        return 0;
                    }
                    ReceiptHistory.Entry entry = receiptHistory.entries().get(receiptIndex);
                    long value;
                    if (part < LONG_DATA_PARTS) {
                        value = entry.day();
                    } else if (part < LONG_DATA_PARTS * 2) {
                        value = entry.profitUnits();
                    } else {
                        value = entry.inflationLossUnits();
                    }
                    return split(value, part % LONG_DATA_PARTS);
                }
                if (index >= TOTAL_EARNED_DATA_START) {
                    return split(pigBinData.totalEarned(player.getUUID()), index - TOTAL_EARNED_DATA_START);
                }
                return split(pigBinData.balance(player.getUUID()), index - BALANCE_DATA_START);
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

    private long dataLong(int start) {
        return combine(data.get(start), data.get(start + 1), data.get(start + 2), data.get(start + 3));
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
