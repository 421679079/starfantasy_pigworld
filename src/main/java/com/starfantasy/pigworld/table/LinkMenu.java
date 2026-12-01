package com.starfantasy.pigworld.table;

import com.starfantasy.pigworld.VillagerMenus;
import net.minecraft.util.RandomSource;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.Util;
import net.minecraft.world.entity.player.Inventory;

public final class LinkMenu extends GameTableMenu {
    public static final int LIMIT = 180, THREE_STAR_REMAINING_SECONDS = 90;
    private static final long HINT_DELAY_MS = 10_000;
    private int seconds, selected = -1;
    private LinkBoard.Move hint;
    public record Match(int first, int second, int icon, List<LinkBoard.Point> path) {}
    private Consumer<Match> matchListener;
    private LinkBoard board;
    private long started;
    private long lastMatchAt;

    public LinkMenu(int id, Inventory inventory) {
        super(VillagerMenus.GAME_TABLE.get(), id, inventory);
    }

    public int seconds() { return seconds; }
    public int selected() { return selected; }
    public int tile(int cell) { return board == null ? 0 : board.tile(cell); }
    public boolean isHinted(int cell) { return hint != null && (hint.first() == cell || hint.second() == cell); }

    public void onMatch(Consumer<Match> listener) { matchListener = listener; }

    @Override public int attainableStars() { return starsForRemainingSeconds(seconds()); }

    private static int starsForRemainingSeconds(int seconds) {
        if (seconds > THREE_STAR_REMAINING_SECONDS) return 3;
        return seconds > 0 ? 2 : 1;
    }

    private static int remainingSeconds(long elapsedMs) {
        return (int)((Math.max(0L, LIMIT * 1000L - elapsedMs) + 999) / 1000);
    }

    public static int starsFor(long elapsedMs) {
        return starsForRemainingSeconds(remainingSeconds(elapsedMs));
    }

    private void resetHint(long now) {
        lastMatchAt = now;
        hint = null;
    }

    @Override protected void startRound(RandomSource random) {
        board = new LinkBoard(random);
        started = Util.getMillis();
        resetHint(started);
        seconds = LIMIT;
        selected = -1;
    }

    @Override protected boolean playCard(int button) {
        if (button < 0 || button >= LinkBoard.SIZE || board.tile(button) == 0) return false;
        if (selected < 0) {
            selected = button;
            return true;
        }
        int first = selected;
        selected = -1;
        int icon = board.tile(first);
        var path = board.match(first, button);
        if (!path.isEmpty()) {
            resetHint(Util.getMillis());
            if (matchListener != null) matchListener.accept(new Match(first, button, icon, path));
            if (board.remaining() == 0) {
                updateRound();
                finishRound(attainableStars());
            }
        }
        return true;
    }

    @Override protected void updateRound() {
        long now = Util.getMillis();
        seconds = remainingSeconds(now - started);
        if (hint == null && now - lastMatchAt > HINT_DELAY_MS) hint = board.findMove();
    }
}
