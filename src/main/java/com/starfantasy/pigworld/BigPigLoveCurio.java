package com.starfantasy.pigworld;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import java.util.UUID;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

final class BigPigLoveCurio extends BigPigLove implements ICurioItem {
    @Override
    public boolean canEquip(SlotContext slot, ItemStack stack) {
        return "charm".equals(slot.identifier()) && !slot.cosmetic();
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(SlotContext slot, UUID uuid, ItemStack stack) {
        Multimap<Attribute, AttributeModifier> modifiers = HashMultimap.create();
        if (canEquip(slot, stack))
            CuriosApi.addSlotModifier(modifiers, "charm", uuid, 1, AttributeModifier.Operation.ADDITION);
        return modifiers;
    }
}
