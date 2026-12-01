package com.starfantasy.pigworld.table;

import java.util.function.IntConsumer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;

public abstract class GameTableMenu extends TableSessionMenu {
    public static final int START = 80, RESTART = 81;
    public static final int INTRO = 0, PLAYING = 1, WON = 2, LOST = 3;
    public static final int HIT_STARS_MS = 410;
    private final RandomSource random;
    private IntConsumer onWin = stars -> {};
    private int phase = INTRO, result;
    private long ticks;

    protected GameTableMenu(MenuType<?> type, int id, Inventory inventory) {
        super(type, id, inventory, null);
        random = inventory.player.getRandom();
    }

    public int phase() { return phase; }
    public int result() { return result; }
    public void onWin(IntConsumer listener) { onWin = listener; }
    protected long localTicks() { return ticks; }
    public abstract int attainableStars();

    protected abstract void startRound(RandomSource random);
    protected abstract boolean playCard(int cell);
    protected void updateRound() {}

    public final boolean localAction(int action) {
        if ((action == START && phase == INTRO) || (action == RESTART && phase == PLAYING)) {
            startRound(random);
            phase = PLAYING;
            return true;
        }
        return phase == PLAYING && playCard(action);
    }

    public final void localTick() {
        ticks++;
        if (phase == PLAYING) updateRound();
    }

    protected final void finishRound(int stars) {
        if (phase != PLAYING) return;
        result = stars;
        phase = stars == 0 ? LOST : WON;
        if (phase == WON) onWin.accept(stars);
    }
}
