package com.starfantasy.pigworld.pigbin.block;

import com.starfantasy.pigworld.pigbin.PigBinModule;
import com.starfantasy.pigworld.pigbin.config.PigBinConfig;
import com.starfantasy.pigworld.pigbin.data.PigBinData;
import com.starfantasy.pigworld.pigbin.event.PigBinSaleAdvancements;
import com.starfantasy.pigworld.pigbin.menu.BigPigBinMenu;
import com.starfantasy.pigworld.pigbin.registry.PigBinRegistry;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

public final class BigPigBinBlockEntity extends BlockEntity implements MenuProvider {
    public static final int SLOT_COUNT = 27;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        protected void onContentsChanged(int slot) {
            setChangedAndSync();
        }
    };
    private final LazyOptional<IItemHandler> itemHandler = LazyOptional.of(() -> inventory);
    private UUID binId = UUID.randomUUID();
    private UUID ownerId;
    private String ownerName = "";
    private long lastSettlementDay = -1L;

    public BigPigBinBlockEntity(BlockPos pos, BlockState state) {
        super(PigBinRegistry.BIG_PIG_BIN_BLOCK_ENTITY.get(), pos, state);
    }

    public ItemStackHandler inventory() {
        return inventory;
    }

    public UUID binId() {
        return binId;
    }

    public UUID ownerId() {
        return ownerId;
    }

    public String ownerName() {
        return ownerName;
    }

    public long lastSettlementDay() {
        return lastSettlementDay;
    }

    public void setOwner(ServerPlayer player) {
        ownerId = player.getUUID();
        ownerName = player.getGameProfile().getName();
        setChangedAndSync();
    }

    public boolean isOwner(Player player) {
        return ownerId != null && ownerId.equals(player.getUUID());
    }

    public Set<ResourceLocation> previewSaleItemIds(PigBinData data) {
        return new LinkedHashSet<>(saleBaseTotals(data).keySet());
    }

    public boolean settle(ServerLevel level, long day, Map<ResourceLocation, Integer> inflationPercents) {
        if (ownerId == null || lastSettlementDay == day) {
            return false;
        }

        boolean[] soldSlots = new boolean[SLOT_COUNT];
        long profit = 0L;
        long inflationLoss = 0L;
        PigBinData data = PigBinData.get(level.getServer());
        Map<ResourceLocation, Long> baseTotals = saleBaseTotals(data);

        if (baseTotals.isEmpty()) {
            return false;
        }

        for (Map.Entry<ResourceLocation, Long> entry : baseTotals.entrySet()) {
            long baseTotal = entry.getValue();
            int percent = inflationPercents.getOrDefault(entry.getKey(), 100);
            long actualTotal = applyPercent(baseTotal, percent);
            profit = safeAdd(profit, actualTotal);
            inflationLoss = safeAdd(inflationLoss, Math.max(0L, baseTotal - actualTotal));
        }

        int sellSlots = Math.max(1, Math.min(SLOT_COUNT, data.unlockedSellSlots(ownerId)));
        for (int slot = 0; slot < sellSlots; slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack.isEmpty() || PigBinConfig.getSellPriceUnits(stack) <= 0L || ForgeRegistries.ITEMS.getKey(stack.getItem()) == null) {
                continue;
            }
            soldSlots[slot] = true;
        }

        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            if (soldSlots[slot]) {
                inventory.setStackInSlot(slot, ItemStack.EMPTY);
            }
        }

        long before = data.balance(ownerId);
        data.addBalance(ownerId, Math.min(profit, PigBinModule.MAX_MONEY), true);
        long acceptedProfit = data.balance(ownerId) - before;
        data.recordReceipt(ownerId, day, acceptedProfit, inflationLoss);
        data.recordCompletedSale(ownerId, acceptedProfit);
        lastSettlementDay = day;
        setChangedAndSync();

        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(ownerId);
        if (owner != null) {
            PigBinSaleAdvancements.awardEarned(owner, data);
            owner.sendSystemMessage(settlementMessage(acceptedProfit, inflationLoss));
            owner.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8F, 1.2F);
        }
        return true;
    }

    private Map<ResourceLocation, Long> saleBaseTotals(PigBinData data) {
        Map<ResourceLocation, Long> baseTotals = new LinkedHashMap<>();
        if (ownerId == null) {
            return baseTotals;
        }
        int sellSlots = Math.max(1, Math.min(SLOT_COUNT, data.unlockedSellSlots(ownerId)));
        for (int slot = 0; slot < sellSlots; slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            long unitPrice = PigBinConfig.getSellPriceUnits(stack);
            if (unitPrice <= 0L) {
                continue;
            }
            ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(stack.getItem());
            if (itemId == null) {
                continue;
            }
            int count = stack.getCount();
            long stackPrice = unitPrice > Long.MAX_VALUE / count ? Long.MAX_VALUE : unitPrice * count;
            baseTotals.merge(itemId, stackPrice, BigPigBinBlockEntity::safeAdd);
        }
        return baseTotals;
    }

    public void dropInventory(Level level) {
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                net.minecraft.world.level.block.Block.popResource(level, worldPosition, stack.copy());
                inventory.setStackInSlot(slot, ItemStack.EMPTY);
            }
        }
    }

    @Override
    public Component getDisplayName() {
        if (!ownerName.isBlank()) {
            return Component.translatable("container.starfantasy_pigworld.big_pig_bin.owned", ownerName);
        }
        return Component.translatable("block.starfantasy_pigworld.big_pig_bin");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new BigPigBinMenu(containerId, playerInventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Inventory", inventory.serializeNBT());
        tag.putUUID("BinId", binId);
        if (ownerId != null) {
            tag.putUUID("Owner", ownerId);
        }
        tag.putString("OwnerName", ownerName);
        tag.putLong("LastSettlementDay", lastSettlementDay);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        inventory.deserializeNBT(tag.getCompound("Inventory"));
        if (tag.hasUUID("BinId")) {
            binId = tag.getUUID("BinId");
        }
        ownerId = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        ownerName = tag.getString("OwnerName");
        lastSettlementDay = tag.getLong("LastSettlementDay");
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket packet) {
        CompoundTag tag = packet.getTag();
        if (tag != null) {
            load(tag);
        }
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        load(tag);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (capability == ForgeCapabilities.ITEM_HANDLER) {
            return itemHandler.cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        itemHandler.invalidate();
    }

    private void setChangedAndSync() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    private static long applyPercent(long value, int percent) {
        if (percent >= 100) {
            return value;
        }
        if (percent <= 0) {
            return 0L;
        }
        return (value / 100L) * percent + ((value % 100L) * percent + 99L) / 100L;
    }

    private static long safeAdd(long left, long right) {
        if (right > 0L && left > Long.MAX_VALUE - right) {
            return Long.MAX_VALUE;
        }
        return left + right;
    }

    private static Component settlementMessage(long acceptedProfit, long inflationLoss) {
        MutableComponent message = Component.empty()
                .append(Component.translatable("message.starfantasy_pigworld.big_pig_bin.prefix").withStyle(ChatFormatting.LIGHT_PURPLE))
                .append(Component.translatable("message.starfantasy_pigworld.big_pig_bin.settled_income").withStyle(ChatFormatting.WHITE))
                .append(Component.literal(PigBinConfig.formatMoney(acceptedProfit)).withStyle(ChatFormatting.GOLD))
                .append(Component.translatable("message.starfantasy_pigworld.big_pig_bin.settled_saved").withStyle(ChatFormatting.WHITE))
                .append(Component.translatable("message.starfantasy_pigworld.big_pig_bin.property").withStyle(ChatFormatting.AQUA));
        if (inflationLoss > 0L) {
            message.append(Component.literal("\n").withStyle(ChatFormatting.WHITE))
                    .append(Component.translatable("message.starfantasy_pigworld.big_pig_bin.inflation_warning_before").withStyle(ChatFormatting.WHITE))
                    .append(Component.literal(PigBinConfig.formatMoney(inflationLoss)).withStyle(ChatFormatting.RED))
                    .append(Component.translatable("message.starfantasy_pigworld.big_pig_bin.inflation_warning_after").withStyle(ChatFormatting.WHITE));
        }
        return message;
    }
}
