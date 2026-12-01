package com.starfantasy.pigworld.accessory;

import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import com.starfantasy.pigworld.PigWorldMod;

public enum AccessoryType implements ArmorMaterial {
    TIDE_BROOCH("body", EquipmentSlot.CHEST),
    MAGMA_BROOCH("body", EquipmentSlot.CHEST),
    BOUNDARY_BROOCH("body", EquipmentSlot.CHEST),
    TIDEWORKER_GLOVES("hands", EquipmentSlot.OFFHAND),
    SKYWORKER_GLOVES("hands", EquipmentSlot.OFFHAND),
    BOUNDLESS_GLOVES("hands", EquipmentSlot.OFFHAND),
    FURNACE_MANTLE("back", EquipmentSlot.CHEST),
    HARVEST_GLOVES("hands", EquipmentSlot.OFFHAND),
    TILLING_RING("hands", EquipmentSlot.OFFHAND),
    SPROUTING_STRAW_HAT("head", EquipmentSlot.HEAD),
    HARVEST_HORN("charm", EquipmentSlot.OFFHAND);

    private final String curioSlot;
    private final EquipmentSlot equipmentSlot;

    AccessoryType(String curioSlot, EquipmentSlot equipmentSlot) {
        this.curioSlot = curioSlot;
        this.equipmentSlot = equipmentSlot;
    }
    public String id() { return name().toLowerCase(Locale.ROOT); }
    public String slot() { return curioSlot; }
    public EquipmentSlot equipmentSlot() { return equipmentSlot; }

    public List<MutableComponent> descriptionLines() {
        var first = effectDescription();
        if (!AccessoryItems.CURIOS && equipmentSlot == EquipmentSlot.OFFHAND) {
            first = Component.translatable("tooltip.starfantasy_pigworld.offhand_accessory", first);
        }
        if (this == HARVEST_HORN) {
            return List.of(first, TILLING_RING.effectDescription(), SPROUTING_STRAW_HAT.effectDescription(), FURNACE_MANTLE.effectDescription());
        }
        return List.of(first);
    }

    private MutableComponent effectDescription() {
        return Component.translatable("tooltip.starfantasy_pigworld." + id());
    }

    public boolean isBrooch() { return equipmentSlot == EquipmentSlot.CHEST && this != FURNACE_MANTLE; }
    public int getDurabilityForType(ArmorItem.Type type) { return this == SPROUTING_STRAW_HAT ? 200 : 400; }
    public int getDefenseForType(ArmorItem.Type type) { return this == SPROUTING_STRAW_HAT ? 2 : 6; }
    public float getToughness() { return this == SPROUTING_STRAW_HAT ? 0 : 2; }
    public float getKnockbackResistance() { return 0; }
    public int getEnchantmentValue() { return ArmorMaterials.IRON.getEnchantmentValue(); }
    public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_LEATHER; }
    public Ingredient getRepairIngredient() { return Ingredient.EMPTY; }
    public String getName() { return PigWorldMod.ID + ":" + id(); }
}
