package com.starfantasy.pigworld.table;

import com.starfantasy.pigworld.VillagerMenus;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;

public final class MemoryMenu extends GameTableMenu {
    public static final int WIDTH = 6, HEIGHT = 3, SIZE = WIDTH * HEIGHT;
    public static final int THREE_STAR_MISTAKE_LIMIT = 24, TWO_STAR_MISTAKE_LIMIT = 48;
    private static final int MISMATCH_TICKS = 18;
    private final int[] visible = new int[SIZE];
    private int mistakes;
    private final int[] deck = new int[SIZE];
    private int first = -1, second = -1;
    private long hideAt;

    public MemoryMenu(int id, Inventory inventory) {
        super(VillagerMenus.MEMORY_TABLE.get(), id, inventory);
    }

    public int face(int cell) { return visible[cell]; }
    public int mistakes() { return mistakes; }

    public int matchedPairs() {
        int cards = 0;
        for (int i = 0; i < SIZE; i++) if (face(i) < 0) cards++;
        return cards / 2;
    }

    public boolean showingMismatch() { return second >= 0; }

    @Override public int attainableStars() { return starsFor(mistakes()); }

    public static int starsFor(int mistakes) {
        if (mistakes < THREE_STAR_MISTAKE_LIMIT) return 3;
        return mistakes < TWO_STAR_MISTAKE_LIMIT ? 2 : 1;
    }

    @Override protected void startRound(RandomSource random) {
        int[] icons = TableCards.shuffledIcons(random);
        for (int i = 0; i < SIZE; i++) {
            deck[i] = icons[i / 2];
            visible[i] = 0;
        }
        TableCards.shuffle(deck, random);
        mistakes = 0;
        first = second = -1;
    }

    @Override protected boolean playCard(int cell) {
        if (cell < 0 || cell >= SIZE || second >= 0 || face(cell) != 0) return false;
        visible[cell] = deck[cell];
        if (first < 0) {
            first = cell;
            return true;
        }

        if (deck[first] == deck[cell]) {
            visible[first] = -deck[first];
            visible[cell] = -deck[cell];
            first = -1;
            if (matchedPairs() == SIZE / 2) finishRound(attainableStars());
        } else {
            mistakes++;
            second = cell;
            hideAt = localTicks() + MISMATCH_TICKS;
        }
        return true;
    }

    @Override protected void updateRound() {
        if (second < 0 || localTicks() < hideAt) return;
        visible[first] = 0;
        visible[second] = 0;
        first = second = -1;
    }
}
