package com.starfantasy.pigworld;

import java.util.function.Supplier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.fml.ModList;

enum DivingGear implements ArmorMaterial {
    BOOTS("ballast", ArmorItem.Type.BOOTS, "feet", () -> PigWorldContent.BALLAST_BOOTS.get()),
    GOGGLES("diving_goggles", ArmorItem.Type.HELMET, "head", () -> PigWorldContent.DIVING_GOGGLES.get());

    private static final boolean CURIOS = ModList.get().isLoaded("curios");
    private final String material;
    private final ArmorItem.Type type;
    private final String curioSlot;
    private final Supplier<Item> item;

    DivingGear(String material, ArmorItem.Type type, String curioSlot, Supplier<Item> item) {
        this.material = material;
        this.type = type;
        this.curioSlot = curioSlot;
        this.item = item;
    }

    Item createItem() {
        return CURIOS ? new Item(new Item.Properties().stacksTo(1))
            : new ArmorItem(this, type, new Item.Properties());
    }

    ItemStack wornBy(LivingEntity entity) {
        if (CURIOS) return DivingCurios.wornBy(entity, curioSlot, item.get());
        ItemStack stack = entity.getItemBySlot(type.getSlot());
        return stack.is(item.get()) ? stack : ItemStack.EMPTY;
    }

    public int getDurabilityForType(ArmorItem.Type type) { return 400; }
    public int getDefenseForType(ArmorItem.Type type) { return 3; }
    public float getToughness() { return 1.0F; }
    public float getKnockbackResistance() { return 0.0F; }
    public int getEnchantmentValue() { return ArmorMaterials.IRON.getEnchantmentValue(); }
    public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_IRON; }
    public Ingredient getRepairIngredient() { return ArmorMaterials.IRON.getRepairIngredient(); }
    public String getName() { return PigWorldMod.ID + ":" + material; }
}
