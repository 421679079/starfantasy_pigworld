package com.starfantasy.pigworld.pigbin.event;

import com.starfantasy.pigworld.PigWorldMod;
import com.starfantasy.pigworld.pigbin.gacha.GachaRollResult;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;

public final class PigBinActivityAdvancements {
    private PigBinActivityAdvancements() {}

    public static void purchased(ServerPlayer player) {
        award(player, "pig_bin_shop_purchase");
    }

    public static void rolled(ServerPlayer player, List<GachaRollResult> results, int highestPityRarity) {
        award(player, "pig_bin_gacha");

        if (results.size() == 10 && results.stream().allMatch(result -> result.rarity() == 1)) {
            award(player, "pig_bin_gacha_all_green");
        }
        if (results.stream().anyMatch(result -> result.rarity() == 3)) {
            award(player, "pig_bin_gacha_epic");
        }
        if (results.stream().anyMatch(result -> result.rarity() == 4)) {
            award(player, "pig_bin_gacha_legendary");
            if (highestPityRarity == 4) {
                award(player, "pig_bin_gacha_hard_pity");
            }
        }
    }

    private static void award(ServerPlayer player, String path) {
        var advancement = player.server.getAdvancements().getAdvancement(PigWorldMod.id(path));
        if (advancement != null) {
            player.getAdvancements().award(advancement, "completed");
        }
    }
}
