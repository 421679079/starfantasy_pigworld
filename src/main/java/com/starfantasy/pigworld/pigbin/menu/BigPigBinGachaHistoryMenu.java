package com.starfantasy.pigworld.pigbin.menu;

import com.starfantasy.pigworld.pigbin.block.BigPigBinBlockEntity;
import com.starfantasy.pigworld.pigbin.config.PigBinConfig;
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

public final class BigPigBinGachaHistoryMenu extends AbstractContainerMenu {
    private static final int LONG_DATA_PARTS = 4;
    private static final int COUNT_DATA_START = 0;
    private static final int PITY_COUNTER_DATA_START = COUNT_DATA_START + LONG_DATA_PARTS * 4;
    private static final int PITY_TARGET_DATA_START = PITY_COUNTER_DATA_START + 4;
    private static final int TARGET_ACTIVE_DATA = PITY_TARGET_DATA_START + 4;
    private static final int TARGET_COUNTER_DATA = TARGET_ACTIVE_DATA + 1;
    private static final int TARGET_REQUIRED_DATA = TARGET_COUNTER_DATA + 1;
    private static final int DATA_SIZE = TARGET_REQUIRED_DATA + 1;
    private final BigPigBinBlockEntity blockEntity;
    private final BlockPos pos;
    private final ContainerData data;

    public BigPigBinGachaHistoryMenu(int containerId, Inventory playerInventory, FriendlyByteBuf buffer) {
        this(containerId, playerInventory, blockEntityFromBuffer(playerInventory, buffer), new SimpleContainerData(DATA_SIZE));
    }

    public BigPigBinGachaHistoryMenu(int containerId, Inventory playerInventory, BigPigBinBlockEntity blockEntity) {
        this(containerId, playerInventory, blockEntity, serverData(playerInventory));
    }

    private BigPigBinGachaHistoryMenu(int containerId, Inventory playerInventory, @Nullable BigPigBinBlockEntity blockEntity, ContainerData data) {
        super(PigBinRegistry.BIG_PIG_BIN_GACHA_HISTORY_MENU.get(), containerId);
        this.blockEntity = blockEntity;
        this.pos = blockEntity == null ? BlockPos.ZERO : blockEntity.getBlockPos();
        this.data = data;
        addDataSlots(data);
    }

    public BlockPos pos() {
        return pos;
    }

    public long count(int rarity) {
        if (rarity < 1 || rarity > 4) {
            return 0L;
        }
        int index = COUNT_DATA_START + (rarity - 1) * LONG_DATA_PARTS;
        return combine(data.get(index), data.get(index + 1), data.get(index + 2), data.get(index + 3));
    }

    public int pityCounter(int rarity) {
        if (rarity < 1 || rarity > 4) {
            return 0;
        }
        return data.get(PITY_COUNTER_DATA_START + rarity - 1);
    }

    public int pityTarget(int rarity) {
        if (rarity < 1 || rarity > 4) {
            return 0;
        }
        return data.get(PITY_TARGET_DATA_START + rarity - 1);
    }

    public boolean targetActive() {
        return data.get(TARGET_ACTIVE_DATA) > 0;
    }

    public int targetCounter() {
        return Math.max(0, data.get(TARGET_COUNTER_DATA));
    }

    public int targetRequiredHits() {
        return Math.max(1, data.get(TARGET_REQUIRED_DATA));
    }

    public long totalRolls() {
        long total = 0L;
        for (int rarity = 1; rarity <= 4; rarity++) {
            total += count(rarity);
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

    private static ContainerData serverData(Inventory inventory) {
        Player player = inventory.player;
        return new ContainerData() {
            @Override
            public int get(int index) {
                if (!(player instanceof ServerPlayer serverPlayer)) {
                    return 0;
                }
                PigBinData pigBinData = PigBinData.get(serverPlayer.server);
                if (index >= COUNT_DATA_START && index < PITY_COUNTER_DATA_START) {
                    int rarity = index / LONG_DATA_PARTS + 1;
                    return split(pigBinData.gachaCount(player.getUUID(), rarity), index % LONG_DATA_PARTS);
                }
                if (index >= PITY_COUNTER_DATA_START && index < PITY_TARGET_DATA_START) {
                    return pigBinData.gachaPityCounter(player.getUUID(), index - PITY_COUNTER_DATA_START + 1);
                }
                if (index >= PITY_TARGET_DATA_START && index < DATA_SIZE) {
                    if (index == TARGET_ACTIVE_DATA) {
                        return pigBinData.gachaTargetItem(player.getUUID()) == null ? 0 : 1;
                    }
                    if (index == TARGET_COUNTER_DATA) {
                        return pigBinData.gachaTargetCounter(player.getUUID());
                    }
                    if (index == TARGET_REQUIRED_DATA) {
                        return PigBinConfig.gachaTargetRequiredHits();
                    }
                }
                if (index >= PITY_TARGET_DATA_START && index < TARGET_ACTIVE_DATA) {
                    return PigBinConfig.gachaPity(index - PITY_TARGET_DATA_START + 1);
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
