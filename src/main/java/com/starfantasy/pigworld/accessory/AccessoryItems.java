package com.starfantasy.pigworld.accessory;

import com.starfantasy.pigworld.PigWorldContent;
import java.util.EnumMap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.RegistryObject;

public final class AccessoryItems {
    public static final boolean CURIOS = ModList.get().isLoaded("curios");
    private static final EnumMap<AccessoryType, RegistryObject<Item>> ITEMS = new EnumMap<>(AccessoryType.class);

    public static void register() {
        for (var type : AccessoryType.values()) {
            ITEMS.put(type, PigWorldContent.ITEMS.register(type.id(), () -> create(type)));
        }
    }

    private static Item create(AccessoryType type) {
        if (CURIOS) return com.starfantasy.pigworld.DivingCurios.accessory(type);
        var properties = new Item.Properties().stacksTo(1);
        if (type.equipmentSlot() == EquipmentSlot.OFFHAND) return new Item(properties);
        return new ArmorItem(type, type.equipmentSlot() == EquipmentSlot.HEAD
            ? ArmorItem.Type.HELMET : ArmorItem.Type.CHESTPLATE, properties);
    }

    public static Item get(AccessoryType type) { return ITEMS.get(type).get(); }

    private AccessoryItems() {}
}
