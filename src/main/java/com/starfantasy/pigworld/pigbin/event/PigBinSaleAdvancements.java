package com.starfantasy.pigworld.pigbin.event;

import com.starfantasy.pigworld.PigWorldMod;
import com.starfantasy.pigworld.pigbin.data.PigBinData;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public final class PigBinSaleAdvancements {
    static final ResourceLocation START = PigWorldMod.id("pig_bin_start");

    private record Milestone(ResourceLocation id, long minimumEarnings) {
        Milestone(String path, long minimumEarnings) {
            this(PigWorldMod.id(path), minimumEarnings);
        }
    }

    private static final List<Milestone> MILESTONES = List.of(
            new Milestone("pig_bin_first_sale", 0L),
            new Milestone("pig_bin_10k", 10_001L),
            new Milestone("pig_bin_100k", 100_000L),
            new Milestone("pig_bin_1m", 1_000_000L),
            new Milestone("pig_bin_10m", 10_000_000L),
            new Milestone("pig_bin_100m", PigBinData.SALE_MILESTONE_CAP));

    private PigBinSaleAdvancements() {}

    public static void awardEarned(ServerPlayer player, PigBinData data) {
        if (!data.hasCompletedSale(player.getUUID())) {
            return;
        }

        var advancements = player.server.getAdvancements();
        var progress = player.getAdvancements();
        var start = advancements.getAdvancement(START);
        if (start == null || !progress.getOrStartProgress(start).isDone()) {
            return;
        }

        long earned = data.saleMilestoneEarnings(player.getUUID());
        for (Milestone milestone : MILESTONES) {
            if (earned < milestone.minimumEarnings()) {
                break;
            }
            var advancement = advancements.getAdvancement(milestone.id());
            if (advancement == null) {
                break;
            }
            progress.award(advancement, "completed");
            if (!progress.getOrStartProgress(advancement).isDone()) {
                break;
            }
        }
    }
}
