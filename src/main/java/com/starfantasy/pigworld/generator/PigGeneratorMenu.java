package com.starfantasy.pigworld.generator;

import com.starfantasy.pigworld.VillagerMenus;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class PigGeneratorMenu extends AbstractContainerMenu {
    public static final int MACHINE_SLOTS = PigGeneratorBlockEntity.SLOT_COUNT;
    static final int DATA_COUNT = 3;
    private final Container generator;
    private final ContainerData data;

    public PigGeneratorMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(PigGeneratorBlockEntity.SLOT_COUNT), new SimpleContainerData(DATA_COUNT));
    }

    PigGeneratorMenu(int id, Inventory inventory, Container generator, ContainerData data) {
        super(VillagerMenus.PIG_GENERATOR.get(), id);
        this.generator = generator;
        this.data = data;
        checkContainerSize(generator, PigGeneratorBlockEntity.SLOT_COUNT);
        checkContainerDataCount(data, DATA_COUNT);
        for (int i = 0; i < PigGeneratorBlockEntity.OUTPUT_SLOTS; i++) {
            addSlot(new Slot(generator, i, 77 + i * 18, 32) {
                @Override public boolean mayPlace(ItemStack stack) { return false; }
            });
        }
        addSlot(new Slot(generator, PigGeneratorBlockEntity.FUEL_SLOT, 18, 32) {
            @Override public boolean mayPlace(ItemStack stack) { return PigGeneratorBlockEntity.fuelTicks(stack) > 0; }
        });
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, 9 + row * 9 + column, 8 + column * 18, 68 + row * 18));
            }
        }
        for (int i = 0; i < 9; i++) addSlot(new Slot(inventory, i, 8 + i * 18, 126));
        addDataSlots(data);
    }

    @Override
    public boolean stillValid(Player player) {
        return generator.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int playerStart = PigGeneratorBlockEntity.SLOT_COUNT;
        int hotbarStart = playerStart + 27;
        if (index < playerStart) {
            if (!moveItemStackTo(stack, playerStart, slots.size(), true)) return ItemStack.EMPTY;
        } else if (PigGeneratorBlockEntity.fuelTicks(stack) > 0) {
            if (!moveItemStackTo(stack, PigGeneratorBlockEntity.FUEL_SLOT, playerStart, false)) return ItemStack.EMPTY;
        } else if (index < hotbarStart) {
            if (!moveItemStackTo(stack, hotbarStart, slots.size(), false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, playerStart, hotbarStart, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return original;
    }

    public int fuelRatio() { return data.get(0); }
    public int productionRatio() { return data.get(1); }
    public int fuelSeconds() { return data.get(2); }
}
