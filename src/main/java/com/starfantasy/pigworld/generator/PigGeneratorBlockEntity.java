package com.starfantasy.pigworld.generator;

import com.starfantasy.pigworld.PigWorldContent;
import com.starfantasy.pigworld.PigWorldMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.VanillaInventoryCodeHooks;
import net.minecraftforge.items.wrapper.SidedInvWrapper;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

public final class PigGeneratorBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    public static final DeferredRegister<BlockEntityType<?>> TYPES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, PigWorldMod.ID);
    public static final RegistryObject<BlockEntityType<PigGeneratorBlockEntity>> TYPE = TYPES.register(
            "pig_generator", () -> BlockEntityType.Builder.of(
                    PigGeneratorBlockEntity::new, PigWorldContent.PIG_GENERATOR.get()).build(null));
    static final int OUTPUT_SLOTS = 5;
    static final int FUEL_SLOT = OUTPUT_SLOTS;
    static final int SLOT_COUNT = OUTPUT_SLOTS + 1;
    static final String PROGRESS = "ProductionProgress";
    private static final String BURN_TIME = "BurnTime";
    private static final String BURN_TOTAL = "BurnTotal";
    private static final int DUST_TICKS = 12_000;
    private static final int BLOCK_TICKS = DUST_TICKS * 9;
    private static final int[] AUTOMATION_SLOTS = {0, 1, 2, 3, 4, FUEL_SLOT};

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private CompoundTag capturedEntity = new CompoundTag();
    private @Nullable ResourceLocation capturedType;
    private int burnTime;
    private int burnTotal;
    private int progress;

    private @Nullable EntityType<?> previewType;
    private float previewScale = PigGeneratorConfig.DEFAULT_SCALE;
    private boolean previewBaby;
    private boolean previewResolved;
    private @Nullable Entity previewEntity;

    private final ContainerData menuData = new ContainerData() {
        @Override
        public int get(int index) {
            PigGeneratorConfig.Entry entry = PigGeneratorConfig.get(capturedType);
            // Vanilla container data packets hold a short. Send ratios and seconds.
            return switch (index) {
                case 0 -> burnTotal == 0 ? 0 : burnTime * 1000 / burnTotal;
                case 1 -> entry == null ? 0 : (int) Math.min(1000, progress * 1000L / entry.ticks());
                case 2 -> (burnTime + 19) / 20;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {}

        @Override
        public int getCount() {
            return PigGeneratorMenu.DATA_COUNT;
        }
    };

    public PigGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(TYPE.get(), pos, state);
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, PigGeneratorBlockEntity generator) {
        if (((level.getGameTime() + pos.asLong()) & 7L) == 0) {
            generator.transferDown(level, pos.below());
        }
        PigGeneratorConfig.Entry entry = PigGeneratorConfig.get(generator.capturedType);
        if (entry == null) return;
        if (generator.burnTime == 0) {
            ItemStack fuel = generator.getItem(FUEL_SLOT);
            int duration = fuelTicks(fuel);
            if (duration == 0) return;
            generator.burnTime = generator.burnTotal = duration;
            generator.removeItem(FUEL_SLOT, 1);
        }
        generator.burnTime--;
        if (generator.progress >= entry.ticks() - 1) {
            generator.progress = 0;
            generator.storeProduction(entry.roll(level.random));
        } else {
            generator.progress++;
        }
        level.blockEntityChanged(pos);
    }

    private void transferDown(Level level, BlockPos below) {
        boolean hasOutput = false;
        for (int slot = 0; slot < OUTPUT_SLOTS; slot++) {
            if (!getItem(slot).isEmpty()) {
                hasOutput = true;
                break;
            }
        }
        if (!hasOutput) return;

        var target = VanillaInventoryCodeHooks.getItemHandler(
                level, below.getX() + 0.5, below.getY() + 0.5, below.getZ() + 0.5, Direction.UP);
        IItemHandler handler = target.isPresent() ? target.get().getLeft() : null;
        Container container = handler == null ? HopperBlockEntity.getContainerAt(level, below) : null;
        if (handler == null && container == null) return;
        for (int slot = 0; slot < OUTPUT_SLOTS; slot++) {
            ItemStack stack = getItem(slot);
            if (stack.isEmpty()) continue;
            ItemStack single = stack.copyWithCount(1);
            ItemStack remainder = handler == null
                    ? HopperBlockEntity.addItem(this, container, single, Direction.UP)
                    : ItemHandlerHelper.insertItemStacked(handler, single, false);
            if (remainder.isEmpty()) {
                removeItem(slot, 1);
                return;
            }
        }
    }

    void storeProduction(ItemStack reward) {
        if (reward.isEmpty()) return;
        int maxStack = Math.min(getMaxStackSize(), reward.getMaxStackSize());
        int capacity = 0;
        for (int slot = 0; slot < OUTPUT_SLOTS; slot++) {
            ItemStack current = getItem(slot);
            if (current.isEmpty()) capacity += maxStack;
            else if (ItemHandlerHelper.canItemStacksStack(reward, current)) {
                capacity += Math.max(0, maxStack - current.getCount());
            }
        }
        int remaining = reward.getCount();
        if (capacity < remaining) return;

        for (int slot = 0; slot < OUTPUT_SLOTS && remaining > 0; slot++) {
            ItemStack current = getItem(slot);
            if (current.isEmpty() || !ItemHandlerHelper.canItemStacksStack(reward, current)) continue;
            int count = Math.min(remaining, Math.max(0, maxStack - current.getCount()));
            current.grow(count);
            remaining -= count;
        }
        for (int slot = 0; slot < OUTPUT_SLOTS && remaining > 0; slot++) {
            if (!getItem(slot).isEmpty()) continue;
            int count = Math.min(remaining, maxStack);
            items.set(slot, reward.copyWithCount(count));
            remaining -= count;
        }
        setChanged();
    }

    static int fuelTicks(ItemStack stack) {
        if (stack.is(Items.REDSTONE)) return DUST_TICKS;
        return stack.is(Items.REDSTONE_BLOCK) ? BLOCK_TICKS : 0;
    }

    boolean hasStoredData() {
        return !capturedEntity.isEmpty() || !isEmpty() || burnTime > 0;
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        capturedEntity = tag.getCompound(PigGeneratorItem.CAPTURED_ENTITY).copy();
        capturedType = capturedEntity.isEmpty() ? null : ResourceLocation.tryParse(capturedEntity.getString("id"));
        burnTime = Math.min(BLOCK_TICKS, Math.max(0, tag.getInt(BURN_TIME)));
        burnTotal = Math.max(burnTime, Math.min(BLOCK_TICKS, tag.getInt(BURN_TOTAL)));
        progress = Math.max(0, tag.getInt(PROGRESS));
        items.clear();
        ContainerHelper.loadAllItems(tag, items);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!capturedEntity.isEmpty()) tag.put(PigGeneratorItem.CAPTURED_ENTITY, capturedEntity.copy());
        if (burnTime > 0) {
            tag.putInt(BURN_TIME, burnTime);
            tag.putInt(BURN_TOTAL, burnTotal);
        }
        if (progress > 0) tag.putInt(PROGRESS, progress);
        ContainerHelper.saveAllItems(tag, items, false);
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        if (capturedType != null) {
            PigGeneratorConfig.Entry entry = PigGeneratorConfig.get(capturedType);
            tag.putString("DisplayType", capturedType.toString());
            tag.putFloat("DisplayScale", entry == null ? PigGeneratorConfig.DEFAULT_SCALE : entry.scale());
            tag.putBoolean("DisplayBaby", capturedEntity.getInt("Age") < 0 || capturedEntity.getBoolean("IsBaby"));
        }
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        ResourceLocation id = tag.contains("DisplayType") ? ResourceLocation.tryParse(tag.getString("DisplayType")) : null;
        previewType = id == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
        previewScale = tag.contains("DisplayScale") ? tag.getFloat("DisplayScale") : PigGeneratorConfig.DEFAULT_SCALE;
        previewBaby = tag.getBoolean("DisplayBaby");
        previewEntity = null;
        previewResolved = false;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet) {
        CompoundTag tag = packet.getTag();
        handleUpdateTag(tag == null ? new CompoundTag() : tag);
    }

    public @Nullable Entity displayEntity() {
        if (level != null && level.isClientSide && previewType != null && !previewResolved) {
            previewResolved = true;
            previewEntity = previewType.create(level);
            if (previewEntity instanceof AgeableMob ageable && previewBaby) ageable.setBaby(true);
        }
        return previewEntity;
    }

    public float displayScale() {
        return previewScale;
    }

    public int productionPercent() {
        PigGeneratorConfig.Entry entry = PigGeneratorConfig.get(capturedType);
        if (entry == null) return 0;
        return (int) Math.min(100L, (progress * 100L + entry.ticks() - 1L) / entry.ticks());
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable(PigWorldContent.PIG_GENERATOR.get().getDescriptionId());
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory playerInventory) {
        return new PigGeneratorMenu(id, playerInventory, this, menuData);
    }

    @Override
    public int getContainerSize() {
        return SLOT_COUNT;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : items) if (!stack.isEmpty()) return false;
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack removed = ContainerHelper.removeItem(items, slot, count);
        if (!removed.isEmpty()) setChanged();
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        if (!stack.isEmpty()) {
            stack.setCount(Math.min(stack.getCount(), Math.min(getMaxStackSize(), stack.getMaxStackSize())));
        }
        setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        items.clear();
        setChanged();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == FUEL_SLOT && fuelTicks(stack) > 0;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return AUTOMATION_SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot < OUTPUT_SLOTS;
    }

    @Override
    protected IItemHandler createUnSidedHandler() {
        return new SidedInvWrapper(this, null);
    }
}
