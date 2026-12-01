package com.starfantasy.pigworld.table;

import java.util.Arrays;
import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;

/** Index zero is empty. The one-cell border around the board is a legal route. */
public final class LinkBoard {
    public static final int WIDTH = 10, HEIGHT = 8, SIZE = WIDTH * HEIGHT;
    private static final String[][] LAYOUTS = {
            // Blossoms
            {".###..###.", "##########", "##########", ".###..###.",
             ".###..###.", "##########", "##########", ".###..###."},
            // Heart
            {".###..###.", "##########", "##########", "##########",
             ".########.", "..######..", "...####...", "....##...."},
            // Butterfly
            {"##......##", "####..####", "##########", "..######..",
             "..######..", "##########", ".###..###.", "..##..##.."},
            // Diamond
            {"....##....", "...####...", "..######..", ".########.",
             ".########.", "..######..", "...####...", "....##...."},
            // Cat
            {"##......##", "###....###", "####..####", "##########",
             "##########", "##########", ".########.", "..######.."},
            // Flower
            {"...####...", "..######..", ".##.##.##.", "##########",
             "##########", ".##.##.##.", "..######..", "...####..."},
            // Hourglass
            {"##########", ".########.", "..######..", "...####...",
             "...####...", "..######..", ".########.", "##########"},
            // Fish
            {"..####....", ".######..#", "########.#", "##########",
             "##########", "########.#", ".######..#", "..####...."},
            // Crown
            {"#...##...#", "##..##..##", "###.##.###", ".########.",
             ".########.", ".########.", "..######..", ".########."},
            // Sailboat
            {"....##....", "...##.#...", "..###.##..", ".####.###.",
             "#####.####", "....##....", "##########", ".########."},
    };
    private final int[] tiles;
    private final RandomSource random;

    public record Point(int x, int y) {}
    record Move(int first, int second) {}

    public LinkBoard(RandomSource random) {
        this.random = random;
        tiles = new int[SIZE];
        int[] icons = TableCards.shuffledIcons(random);
        String[] layout = LAYOUTS[random.nextInt(LAYOUTS.length)];
        int count = 0;
        for (int i = 0; i < SIZE; i++) {
            if (layout[i / WIDTH].charAt(i % WIDTH) == '.') continue;
            tiles[i] = icons[count++ / 4];
        }
        shuffleOccupied();
        ensureMove();
    }

    public static Item icon(int tile) { return TableCards.icon(tile); }
    public int tile(int i) { return tiles[i]; }

    public static Point point(int i) { return new Point(i % WIDTH, i / WIDTH); }

    private static boolean clear(int[] board, Point a, Point b) {
        if (a.x != b.x && a.y != b.y) return false;
        int dx = Integer.compare(b.x, a.x), dy = Integer.compare(b.y, a.y);
        for (int x = a.x + dx, y = a.y + dy; x != b.x || y != b.y; x += dx, y += dy) {
            if (!empty(board, new Point(x, y))) return false;
        }
        return true;
    }

    private static boolean empty(int[] board, Point p) {
        return p.x < 0 || p.x >= WIDTH || p.y < 0 || p.y >= HEIGHT || board[p.y * WIDTH + p.x] == 0;
    }

    public static List<Point> path(int[] board, int first, int second) {
        if (first < 0 || second < 0 || first >= SIZE || second >= SIZE || first == second
                || board[first] == 0 || board[first] != board[second]) return List.of();
        return route(board, point(first), point(second));
    }

    private static List<Point> route(int[] board, Point a, Point b) {
        if (clear(board, a, b)) return List.of(a, b);
        for (Point bend : List.of(new Point(a.x, b.y), new Point(b.x, a.y))) {
            if (empty(board, bend) && clear(board, a, bend) && clear(board, bend, b)) return List.of(a, bend, b);
        }
        for (int x = -1; x <= WIDTH; x++) {
            Point c = new Point(x, a.y), d = new Point(x, b.y);
            if (via(board, a, c, d, b)) return List.of(a, c, d, b);
        }
        for (int y = -1; y <= HEIGHT; y++) {
            Point c = new Point(a.x, y), d = new Point(b.x, y);
            if (via(board, a, c, d, b)) return List.of(a, c, d, b);
        }
        return List.of();
    }

    private static boolean via(int[] board, Point a, Point c, Point d, Point b) {
        return empty(board, c) && empty(board, d) && clear(board, a, c) && clear(board, c, d) && clear(board, d, b);
    }

    public List<Point> match(int a, int b) {
        var path = path(tiles, a, b);
        if (path.isEmpty()) return path;
        tiles[a] = tiles[b] = 0;
        ensureMove();
        return path;
    }

    public int remaining() {
        int count = 0;
        for (int tile : tiles) if (tile != 0) count++;
        return count;
    }

    private void shuffleOccupied() {
        int[] values = Arrays.stream(tiles).filter(v -> v != 0).toArray();
        TableCards.shuffle(values, random);
        int next = 0;
        for (int i = 0; i < SIZE; i++) if (tiles[i] != 0) tiles[i] = values[next++];
    }

    Move findMove() {
        for (int a = 0; a < SIZE; a++) {
            if (tiles[a] == 0) continue;
            for (int b = a + 1; b < SIZE; b++) if (!path(tiles, a, b).isEmpty()) return new Move(a, b);
        }
        return null;
    }

    private void ensureMove() {
        if (remaining() == 0 || findMove() != null) return;
        shuffleOccupied();
        if (findMove() != null) return;
        // Put a matching pair on two connected positions. Every occupied layout
        // has such positions, e.g. two outermost tiles reached along the border.
        for (int a = 0; a < SIZE; a++) {
            if (tiles[a] == 0) continue;
            for (int b = a + 1; b < SIZE; b++) {
                if (tiles[b] == 0 || route(tiles, point(a), point(b)).isEmpty()) continue;
                for (int twin = 0; twin < SIZE; twin++) {
                    if (twin == a || tiles[twin] != tiles[a]) continue;
                    tiles[twin] = tiles[b]; tiles[b] = tiles[a];
                    return;
                }
            }
        }
        throw new IllegalStateException("Unpaired link board");
    }
}
