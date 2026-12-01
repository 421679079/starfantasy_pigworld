package com.starfantasy.pigworld.pigbin.shop;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/** A result retains its server catalog address even after filtering across tabs. */
public final class ShopSearch {
    public record Result(String tabId, String tabName, int entryIndex, ShopEntry entry) { }

    private ShopSearch() { }

    public static List<Result> find(List<ShopTab> tabs, String selectedTab, boolean global, String query) {
        return find(tabs, selectedTab, global, query, null);
    }

    public static List<Result> find(List<ShopTab> tabs, String selectedTab, boolean global, String query, Player player) {
        boolean searchAllTabs = global && !query.isBlank();
        String[] terms = query.strip().toLowerCase(Locale.ROOT).split("\\s+");
        List<Result> results = new ArrayList<>();
        for (ShopTab tab : tabs) {
            if (!searchAllTabs && !tab.id().equals(selectedTab)) continue;
            for (int i = 0; i < tab.entries().size(); i++) {
                ShopEntry entry = tab.entries().get(i);
                if (matches(entry, terms, player)) results.add(new Result(tab.id(), tab.label().getString(), i, entry));
            }
        }
        return List.copyOf(results);
    }

    private static boolean matches(ShopEntry entry, String[] terms, Player player) {
        String name = null;
        String nbt = null;
        for (String term : terms) {
            if (term.isEmpty()) continue;
            if (term.startsWith("@")) {
                if (!entry.itemId().getNamespace().toLowerCase(Locale.ROOT).contains(term.substring(1))) return false;
            } else if (term.startsWith("#")) {
                if (nbt == null) nbt = entry.searchableNbt().toLowerCase(Locale.ROOT);
                if (nbt.isEmpty() || !nbt.contains(term.substring(1))) return false;
            } else {
                if (name == null) name = searchableText(entry, player);
                if (!PinyinMatcher.contains(name, term)) return false;
            }
        }
        return true;
    }

    private static String searchableText(ShopEntry entry, Player player) {
        ItemStack stack = entry.createStack(1);
        StringBuilder text = new StringBuilder(entry.itemId().toString()).append('\n')
                .append(entry.displayStack().getHoverName().getString()).append('\n')
                .append(stack.getItem().getName(stack).getString()).append('\n')
                .append(Component.translatable(stack.getItem().getDescriptionId()).getString());
        EnchantmentHelper.getEnchantments(stack).forEach((enchantment, level) -> text.append('\n').append(enchantment.getFullname(level).getString()));
        try {
            for (Component line : stack.getTooltipLines(player, TooltipFlag.Default.NORMAL)) text.append('\n').append(line.getString());
        } catch (RuntimeException ignored) {
            // A failing item tooltip still leaves the name and enchantments searchable.
        }
        return text.toString();
    }
}
