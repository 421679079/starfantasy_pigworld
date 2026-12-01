package com.starfantasy.pigworld;

import com.starfantasy.pigworld.accessory.AccessoryCurio;
import com.starfantasy.pigworld.accessory.AccessoryType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;

// Kept outside common equipment code so servers can start without Curios.
public final class DivingCurios {
    public static Item accessory(AccessoryType type) { return new AccessoryCurio(type); }

    static Item guardian() { return new BigPigLoveCurio(); }

    public static ItemStack wornBy(LivingEntity entity, String identifier, Item wanted) {
        var handler = CuriosApi.getCuriosInventory(entity).resolve().flatMap(inventory -> inventory.getStacksHandler(identifier));
        if (handler.isPresent()) {
            var stacks = handler.get().getStacks();
            for (int slot = 0; slot < stacks.getSlots(); slot++) {
                ItemStack item = stacks.getStackInSlot(slot);
                if (item.is(wanted)) return item;
            }
        }
        return ItemStack.EMPTY;
    }
    private DivingCurios() {}
}
