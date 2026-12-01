package com.starfantasy.pigworld.pigbin.shop;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

public final class ShopEntry {
    private final ResourceLocation itemId;
    private final long priceUnits;
    private final int unitCount;
    private final CompoundTag tag;
    private final String displayName;
    private final Component label;

    public ShopEntry(ResourceLocation itemId, long priceUnits, int unitCount) {
        this(itemId, priceUnits, unitCount, null, null);
    }

    public ShopEntry(ResourceLocation itemId, long priceUnits, int unitCount, CompoundTag tag, String displayName) {
        this.itemId = itemId;
        this.priceUnits = priceUnits;
        this.unitCount = Math.max(1, unitCount);
        this.tag = tag == null ? null : tag.copy();
        this.displayName = displayName == null || displayName.isBlank() ? null : displayName;
        this.label = this.displayName == null ? null : ShopLabel.display(this.displayName);
    }

    public ShopEntry(ItemStack template, long priceUnits, int unitCount) {
        this(template, priceUnits, unitCount, null);
    }

    public ShopEntry(ItemStack template, long priceUnits, int unitCount, String displayName) {
        // The shop label is separate from the name and styling stored in item NBT.
        this(ForgeRegistries.ITEMS.getKey(template.getItem()), priceUnits, unitCount, template.getTag(), ShopLabel.literal(displayName));
    }

    public ResourceLocation itemId() {
        return itemId;
    }

    public long priceUnits() {
        return priceUnits;
    }

    public int unitCount() {
        return unitCount;
    }

    /** Full server-side template, including NBT that an item's share tag may omit. */
    public CompoundTag save() {
        CompoundTag result = new CompoundTag();
        result.putString("Item", itemId.toString());
        result.putLong("Price", priceUnits);
        result.putInt("Count", unitCount);
        if (tag != null) result.put("Nbt", tag.copy());
        if (displayName != null) result.putString("Name", displayName);
        return result;
    }

    public static ShopEntry load(CompoundTag saved) {
        ResourceLocation id = ResourceLocation.tryParse(saved.getString("Item"));
        long price = saved.getLong("Price");
        int count = saved.getInt("Count");
        if (id == null || price < 0 || count <= 0) {
            throw new IllegalArgumentException("Invalid saved shop entry");
        }
        return new ShopEntry(id, price, count, saved.contains("Nbt", 10) ? saved.getCompound("Nbt") : null, saved.getString("Name"));
    }

    public String searchableNbt() {
        return tag == null ? "" : tag.toString();
    }

    public ItemStack displayStack() {
        ItemStack stack = createStack(1);
        if (!stack.isEmpty()) {
            stack.setCount(Math.max(1, Math.min(unitCount, stack.getMaxStackSize())));
            if (label != null) {
                stack.setHoverName(label);
            }
        }
        return stack;
    }

    public ItemStack createStack(int bundles) {
        if (!ForgeRegistries.ITEMS.containsKey(itemId)) {
            return ItemStack.EMPTY;
        }
        int count = Math.max(1, bundles) * unitCount;
        Item item = ForgeRegistries.ITEMS.getValue(itemId);
        ItemStack stack = new ItemStack(item, count);
        if (tag != null) {
            stack.setTag(tag.copy());
        }
        return stack;
    }
}
