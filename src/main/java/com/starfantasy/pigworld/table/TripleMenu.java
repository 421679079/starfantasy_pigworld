package com.starfantasy.pigworld.table;

import com.starfantasy.pigworld.VillagerMenus;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import java.util.Arrays;
import java.util.function.Consumer;

public final class TripleMenu extends GameTableMenu {
    public static final int CAPACITY = 7, ASSIST = 82;
    public static final int THREE_STAR_ASSISTS = 1, TWO_STAR_ASSISTS = 3;
    private static final TripleLayout[] LAYOUTS = TripleLayout.values();
    private TripleLayout layout = LAYOUTS[0];
    private int[] tiles = new int[TripleLayout.SIZE];
    private final int[] tray = new int[CAPACITY];
    public record Match(int icon, boolean automatic) {}
    private Consumer<Match> matchListener;
    private int assists;

    public TripleMenu(int id, Inventory inventory) {
        super(VillagerMenus.TRIPLE_TABLE.get(), id, inventory);
    }

    public TripleLayout layout() { return layout; }
    public int tile(int cell) { return tiles[cell]; }
    public int tray(int index) { return tray[index]; }
    public int assists() { return assists; }
    public void onMatch(Consumer<Match> listener) { matchListener = listener; }
    public boolean canAssist() { return phase() == PLAYING && tray(0) != 0; }
    public long occupied() {
        long mask = 0;
        for (int i = 0; i < TripleLayout.SIZE; i++) if (tile(i) != 0) mask |= 1L << i;
        return mask;
    }

    @Override public int attainableStars() {
        if (assists() <= THREE_STAR_ASSISTS) return 3;
        return assists() <= TWO_STAR_ASSISTS ? 2 : 1;
    }

    @Override protected void startRound(RandomSource random) {
        layout = LAYOUTS[random.nextInt(LAYOUTS.length)];
        tiles = layout.deal(random);
        Arrays.fill(tray, 0);
        assists = 0;
    }

    @Override protected boolean playCard(int cell) {
        if (cell == ASSIST) {
            if (!canAssist()) return false;
            assist(false);
        } else {
            if (cell < 0 || cell >= TripleLayout.SIZE || !layout().available(cell, occupied())) return false;
            int icon = tile(cell);
            tiles[cell] = 0;
            int slot = 0;
            while (tray(slot) != 0) slot++;
            tray[slot] = icon;
            if (trayCount(icon) == 3) clearTriple(icon, false);
            else if (slot == CAPACITY - 1) assist(true);
        }
        if (tray(0) == 0 && occupied() == 0) finishRound(attainableStars());
        return true;
    }

    private int trayCount(int icon) {
        int count = 0;
        for (int i = 0; i < CAPACITY; i++) if (tray(i) == icon) count++;
        return count;
    }

    private void assist(boolean automatic) {
        int icon = tray(0);
        for (int i = 0; i < CAPACITY && tray(i) != 0; i++) {
            if (trayCount(tray(i)) == 2) { icon = tray(i); break; }
        }
        // Every icon is dealt in triples. Take any missing copies from the top down, even if covered.
        int needed = 3 - trayCount(icon);
        for (int i = TripleLayout.SIZE - 1; i >= 0 && needed > 0; i--) {
            if (tile(i) == icon) {
                tiles[i] = 0;
                needed--;
            }
        }
        assists++;
        clearTriple(icon, automatic);
    }

    private void clearTriple(int icon, boolean automatic) {
        int dest = 0;
        for (int i = 0; i < CAPACITY; i++) {
            int other = tray(i);
            if (other != 0 && other != icon) tray[dest++] = other;
        }
        while (dest < CAPACITY) tray[dest++] = 0;
        if (matchListener != null) matchListener.accept(new Match(icon, automatic));
    }
}
