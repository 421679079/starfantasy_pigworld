package com.starfantasy.pigworld.table;

import com.starfantasy.pigworld.VillagerMenus;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.util.RandomSource;

public enum TableGame {
    LINK("link"), MEMORY("memory"), TRIPLE("triple"), HIDE_PIG("hide_pig"), WHACK_PIG("whack_pig"), MERGE_PIG("merge_pig");

    public final String id;
    TableGame(String id) { this.id = id; }

    public String titleKey() { return "game.starfantasy_pigworld." + id; }
    public Component title() { return Component.translatable(titleKey()); }

    public MenuType<?> menuType() {
        return switch (this) {
            case LINK -> VillagerMenus.GAME_TABLE.get();
            case MEMORY -> VillagerMenus.MEMORY_TABLE.get();
            case TRIPLE -> VillagerMenus.TRIPLE_TABLE.get();
            case HIDE_PIG -> VillagerMenus.HIDE_PIG_TABLE.get();
            case WHACK_PIG -> VillagerMenus.WHACK_PIG_TABLE.get();
            case MERGE_PIG -> VillagerMenus.MERGE_PIG_TABLE.get();
        };
    }

    static TableGame draw(RandomSource random) {
        TableGame[] games = values();
        return games[random.nextInt(games.length)];
    }
}
