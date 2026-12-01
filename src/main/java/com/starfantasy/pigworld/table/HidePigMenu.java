package com.starfantasy.pigworld.table;

import com.starfantasy.pigworld.VillagerMenus;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;

public final class HidePigMenu extends GameTableMenu {
    public static final int BOXES = 5, ROUNDS = 3, SWAPS = 5;
    public static final int WATCH = 0, GUESS = 1, REVEAL = 2;
    public record Swap(int from, int to) {
        int destination(int slot) { return slot == from ? to : slot == to ? from : slot; }
        boolean sharesBox(Swap other) {
            return from == other.from || from == other.to || to == other.from || to == other.to;
        }
    }
    public record Exchange(Swap first, @Nullable Swap second) {
        public int destination(int slot) {
            int moved = first.destination(slot);
            return moved != slot || second == null ? moved : second.destination(slot);
        }
    }

    private static final int SINGLE_COUNT = BOXES * (BOXES - 1) / 2;
    static final List<Exchange> EXCHANGES = buildExchanges();
    private static List<Exchange> buildExchanges() {
        List<Swap> pairs = new ArrayList<>();
        List<Exchange> exchanges = new ArrayList<>();
        for (int a = 0; a < BOXES; a++) {
            for (int b = a + 1; b < BOXES; b++) {
                Swap pair = new Swap(a, b);
                pairs.add(pair);
                exchanges.add(new Exchange(pair, null));
            }
        }
        for (int i = 0; i < pairs.size(); i++) {
            Swap first = pairs.get(i);
            for (int j = i + 1; j < pairs.size(); j++) {
                Swap second = pairs.get(j);
                if (!first.sharesBox(second)) exchanges.add(new Exchange(first, second));
            }
        }
        return List.copyOf(exchanges);
    }

    static int drawExchangeId(RandomSource random, boolean parallel) {
        if (parallel) return SINGLE_COUNT + random.nextInt(EXCHANGES.size() - SINGLE_COUNT);
        return random.nextInt(SINGLE_COUNT);
    }

    private final Exchange[] moves = new Exchange[SWAPS];
    private RandomSource random;
    private long readyAt;
    private int round, found, stage, difficulty, deal, initial, hidden;
    private int picked, lastAnswer, lastPick;
    private boolean revealWatched;

    public HidePigMenu(int id, Inventory inventory) {
        super(VillagerMenus.HIDE_PIG_TABLE.get(), id, inventory);
    }

    public int round() { return round; }
    public int found() { return found; }
    public int stage() { return stage; }
    public int deal() { return deal; }
    public int initialBox() { return initial; }
    public int picked() { return picked; }
    public int answer() { return stage == REVEAL ? hidden : -1; }
    public int lastAnswer() { return lastAnswer; }
    public int lastPick() { return lastPick; }
    public Exchange exchange(int step) { return moves[step]; }
    public int swapTicks() { return 12 - 3 * difficulty; }
    public int introTicks() { return round == 1 ? 39 : 23; }
    public int watchTicks() { return introTicks() + SWAPS * swapTicks(); }

    @Override public int attainableStars() {
        return found + ROUNDS - round + (stage == REVEAL ? 0 : 1);
    }

    @Override protected void startRound(RandomSource random) {
        this.random = random;
        found = 0;
        prepareRound(1);
    }

    private void prepareRound(int nextRound) {
        lastAnswer = nextRound == 1 ? -1 : hidden;
        lastPick = nextRound == 1 ? -1 : picked;
        round = nextRound;
        deal++;
        stage = WATCH;
        difficulty = found;
        picked = -1;
        revealWatched = false;
        initial = random.nextInt(round == 1 ? BOXES : BOXES - 1);
        if (round > 1 && initial >= lastAnswer) initial++;
        hidden = initial;
        int singleSteps = SWAPS - 2 * difficulty;
        for (int step = 0; step < SWAPS; step++) {
            moves[step] = EXCHANGES.get(drawExchangeId(random, step >= singleSteps));
            hidden = moves[step].destination(hidden);
        }
        readyAt = localTicks() + watchTicks();
    }

    @Override protected boolean playCard(int box) {
        if (stage != GUESS || box < 0 || box >= BOXES) return false;
        picked = box;
        stage = REVEAL;
        if (picked == hidden) found++;
        readyAt = localTicks() + 58;
        return true;
    }

    public void finishRevealAnimation() {
        if (stage == REVEAL) revealWatched = true;
    }

    @Override protected void updateRound() {
        if (localTicks() < readyAt) return;
        if (stage == WATCH) stage = GUESS;
        else if (stage == REVEAL && revealWatched) {
            if (round == ROUNDS) finishRound(found);
            else prepareRound(round + 1);
        }
    }
}
