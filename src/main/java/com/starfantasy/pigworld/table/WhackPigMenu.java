package com.starfantasy.pigworld.table;

import com.starfantasy.pigworld.VillagerMenus;
import java.util.function.LongSupplier;
import net.minecraft.Util;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;

public final class WhackPigMenu extends GameTableMenu {
    public static final int WIDTH = 5, CELLS = WIDTH * WIDTH, GOAL = 30, LIMIT = 60, THREE_STAR_SECONDS = 30;
    public static final int CLOSED = 0, PIG = 1, BOMB = 2, ROLL = 3, EXPLOSION = 4, HIT = 5;
    public static final int PEEK_MS = 1600, ROLL_MS = 2880, BLAST_MS = 650;
    private final int[] stages = new int[CELLS];
    private final int[] appearances = new int[CELLS];
    private int caught, seconds;
    private final long[] expires = new long[CELLS];
    private final LongSupplier clock;
    private RandomSource random;
    private long deadline, nextSpawn;
    private boolean allowBomb;

    public WhackPigMenu(int id, Inventory inventory) {
        this(id, inventory, Util::getMillis);
    }

    WhackPigMenu(int id, Inventory inventory, LongSupplier clock) {
        super(VillagerMenus.WHACK_PIG_TABLE.get(), id, inventory);
        this.clock = clock;
    }

    public int stage(int cell) { return stages[cell]; }
    public int action(int cell) { return appearances[cell] * CELLS + cell; }
    public int caught() { return caught; }
    public int seconds() { return seconds; }

    int spawnInterval() {
        if (caught() < 10) return 560;
        return caught() < 20 ? 410 : 280;
    }

    @Override public int attainableStars() {
        if (seconds() > THREE_STAR_SECONDS) return 3;
        return seconds() > 0 ? 2 : 1;
    }

    @Override protected void startRound(RandomSource random) {
        this.random = random;
        allowBomb = false;
        long now = clock.getAsLong();
        deadline = now + LIMIT * 1000L;
        nextSpawn = now + 250;
        for (int cell = 0; cell < CELLS; cell++) stages[cell] = CLOSED;
        caught = 0;
        seconds = LIMIT;
    }

    private void spawn(long now) {
        int free = 0, chosen = -1;
        for (int cell = 0; cell < CELLS; cell++)
            if (stage(cell) == CLOSED && random.nextInt(++free) == 0) chosen = cell;
        if (chosen < 0) return;
        boolean bomb = allowBomb && random.nextInt(4) == 0;
        allowBomb = !bomb;
        appearances[chosen] = (appearances[chosen] + 1) % 3;
        stages[chosen] = bomb ? BOMB : PIG;
        expires[chosen] = now + PEEK_MS;
    }

    private void syncTime(long now) {
        seconds = (int)((Math.max(0, deadline - now) + 999) / 1000);
    }

    @Override protected void updateRound() {
        long now = clock.getAsLong();
        syncTime(now);
        for (int cell = 0; cell < CELLS; cell++)
            if (stage(cell) != CLOSED && now >= expires[cell]) stages[cell] = CLOSED;
        if (now >= nextSpawn) {
            spawn(now);
            nextSpawn = now + spawnInterval();
        }
    }

    @Override protected boolean playCard(int button) {
        if (button < 0 || button >= 3 * CELLS) return false;
        int cell = button % CELLS;
        long now = clock.getAsLong();
        if (button != action(cell) || now >= expires[cell]) return false;
        if (stage(cell) == BOMB) {
            deadline -= 5000;
            stages[cell] = EXPLOSION;
            expires[cell] = now + BLAST_MS;
            syncTime(now);
        } else if (stage(cell) == PIG) {
            caught++;
            boolean lastCatch = caught() == GOAL;
            stages[cell] = lastCatch ? ROLL : HIT;
            expires[cell] = now + (lastCatch ? ROLL_MS : HIT_STARS_MS);
            nextSpawn = Math.min(nextSpawn, now + spawnInterval());
            syncTime(now);
            if (lastCatch) finishRound(attainableStars());
        } else return false;
        return true;
    }
}
