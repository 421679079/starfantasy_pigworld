package com.starfantasy.pigworld.accessory;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import java.util.UUID;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

public final class AccessoryCurio extends Item implements ICurioItem {
    private final AccessoryType type;
    public AccessoryCurio(AccessoryType type) {
        super(new Properties().stacksTo(1));
        this.type = type;
    }

    private boolean validSlot(SlotContext context) {
        return !context.cosmetic() && type.slot().equals(context.identifier());
    }

    private boolean upgrades(AccessoryType other) {
        return switch (type) {
            case BOUNDARY_BROOCH -> other == AccessoryType.TIDE_BROOCH || other == AccessoryType.MAGMA_BROOCH;
            case BOUNDLESS_GLOVES -> other == AccessoryType.TIDEWORKER_GLOVES || other == AccessoryType.SKYWORKER_GLOVES;
            default -> false;
        };
    }

    private boolean conflictsWith(ItemStack worn) {
        return worn.getItem() instanceof AccessoryCurio other
            && (type == other.type || upgrades(other.type) || other.upgrades(type));
    }

    @Override public boolean canEquip(SlotContext context, ItemStack stack) {
        if (!validSlot(context)) return false;
        if (context.entity() == null) return true;
        // Only the item being replaced in this exact slot can be ignored.
        return CuriosApi.getCuriosInventory(context.entity()).resolve().map(inventory ->
            inventory.findCurios(this::conflictsWith).stream().map(SlotResult::slotContext)
                .allMatch(worn -> worn.identifier().equals(context.identifier()) && worn.index() == context.index())
        ).orElse(true);
    }

    @Override public boolean canEquipFromUse(SlotContext context, ItemStack stack) { return canEquip(context, stack); }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(SlotContext context, UUID slotUuid, ItemStack stack) {
        Multimap<Attribute, AttributeModifier> result = HashMultimap.create();
        if (!validSlot(context)) return result;
        if (type == AccessoryType.BOUNDLESS_GLOVES || type == AccessoryType.BOUNDARY_BROOCH || type == AccessoryType.HARVEST_HORN)
            CuriosApi.addSlotModifier(result, type.slot(), slotUuid, 1, AttributeModifier.Operation.ADDITION);
        return result;
    }
}
