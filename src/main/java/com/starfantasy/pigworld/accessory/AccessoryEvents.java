package com.starfantasy.pigworld.accessory;

import com.starfantasy.pigworld.DivingCurios;
import net.minecraft.world.entity.LivingEntity;

public final class AccessoryEvents {
    public static boolean equipped(LivingEntity entity, AccessoryType type) {
        var item = AccessoryItems.get(type);
        if (AccessoryItems.CURIOS) return !DivingCurios.wornBy(entity, type.slot(), item).isEmpty();
        return entity.getItemBySlot(type.equipmentSlot()).is(item);
    }

    static boolean hasHarvestEffect(LivingEntity entity, AccessoryType component) {
        return equipped(entity, AccessoryType.HARVEST_HORN) || equipped(entity, component);
    }

    private AccessoryEvents() {}
}
