package com.starfantasy.pigworld.table;

import com.starfantasy.pigworld.VillagerMenus;
import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;

public final class MergePigMenu extends GameTableMenu {
    public static final int LAST_AIM = 79, SETTLE = 82, PAUSE = 83, RESUME = 84, BLAST_TICKS = 17;

    public record Frame(int roundId, int current, int blastTicks, boolean ready,
                        List<MergePigRound.Piece> pieces, List<MergePigRound.Merge> merges) {}

    private MergePigRound round;
    private RandomSource random;
    private int roundId, blastTicks;
    private boolean paused;
    private Frame frame;

    public MergePigMenu(int id, Inventory inventory) {
        super(VillagerMenus.MERGE_PIG_TABLE.get(), id, inventory);
    }

    @Override public int attainableStars() { return round == null ? 0 : round.stars(); }
    public Frame frame() { return frame; }

    @Override protected void startRound(RandomSource random) {
        this.random = random;
        round = new MergePigRound(random);
        roundId++;
        blastTicks = 0;
        paused = false;
        captureFrame();
    }

    @Override protected boolean playCard(int action) {
        if (action == PAUSE || action == RESUME) {
            paused = action == PAUSE;
            return true;
        }
        if (action == SETTLE) {
            if (!paused || attainableStars() == 0 || round.crossed()) return false;
            finishRound(attainableStars());
            return true;
        }
        if (paused || action < 0 || action > LAST_AIM) return false;
        float x = MergePigRound.LEFT + (MergePigRound.RIGHT - MergePigRound.LEFT) * action / (float)LAST_AIM;
        if (!round.drop(x)) return false;
        captureFrame();
        return true;
    }

    @Override protected void updateRound() {
        if (paused) return;
        if (blastTicks > 0) {
            if (--blastTicks == 0) {
                startRound(random);
                return;
            }
        } else {
            for (int i = 0; i < 6 && !round.crossed(); i++) round.step();
            if (round.crossed()) {
                if (round.stars() > 0) finishRound(round.stars());
                else blastTicks = BLAST_TICKS;
            }
        }
        captureFrame();
    }

    private void captureFrame() {
        frame = new Frame(roundId, round.current(), blastTicks, round.ready(), round.pieces(), round.takeMerges());
    }
}
