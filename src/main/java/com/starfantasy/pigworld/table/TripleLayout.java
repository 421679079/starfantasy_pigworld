package com.starfantasy.pigworld.table;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.RandomSource;

public enum TripleLayout {
    PIG(".#....#. .##..##. .######. .######. .######. ..####..",
        ".#...#.. .#...#.. .##.##.. .##.##.. ..#.#...",
        ".#....#. ........ ........ ...##... ...##..."),
    CARROT("....#.#. ....#### ..###### .######. .####... ####.... ##......",
        "....#.#. ...###.. ..####.. .###.... .#...... .#......",
        "........ .....##. ...##... ..#..... ..#....."),
    HEART(".##..##. ######## .######. ..####.. ..####.. ...##...",
        ".#...#.. .#####.. ..####.. ..##.... ...#....",
        "........ ..#..#.. ..####..");

    public static final int SIZE = 48;
    public static final long FULL = (1L << SIZE) - 1;

    // Coordinates are in half-card steps. Successive layers are offset by half a card.
    public record Tile(int x, int y, int layer) {}
    private final List<Tile> tiles;
    private final long[] blockers = new long[SIZE];

    TripleLayout(String... layers) {
        var positions = new ArrayList<Tile>();
        for (int layer = 0; layer < layers.length; layer++) {
            String[] rows = layers[layer].split(" ");
            for (int y = 0; y < rows.length; y++) {
                for (int x = 0; x < rows[y].length(); x++) {
                    if (rows[y].charAt(x) == '#') positions.add(new Tile(2*x + layer%2, 2*y + layer%2, layer));
                }
            }
        }
        tiles = List.copyOf(positions);
        if (tiles.size() != SIZE) throw new IllegalStateException(name() + " must have 48 tiles");
        for (int i = 0; i < SIZE; i++) {
            Tile lower = tile(i);
            for (int j = i + 1; j < SIZE; j++) {
                Tile upper = tile(j);
                if (upper.layer > lower.layer && Math.abs(upper.x - lower.x) < 2 && Math.abs(upper.y - lower.y) < 2)
                    blockers[i] |= 1L << j;
            }
        }
    }

    public Tile tile(int i) { return tiles.get(i); }
    public boolean available(int i, long occupied) {
        return (occupied & (1L << i)) != 0 && (occupied & blockers[i]) == 0;
    }

    int[] removalOrder(RandomSource random) {
        long occupied = FULL;
        int[] order = new int[SIZE], choices = new int[SIZE];
        for (int i = 0; i < SIZE; i++) {
            int count = 0;
            for (int j = 0; j < SIZE; j++) if (available(j, occupied)) choices[count++] = j;
            int cell = choices[random.nextInt(count)];
            order[i] = cell;
            occupied &= ~(1L << cell);
        }
        return order;
    }

    int[] deal(RandomSource random) {
        int[] order = removalOrder(random);
        int[] icons = TableCards.shuffledIcons(random), triples = new int[SIZE / 3];
        for (int i = 0; i < triples.length; i++) triples[i] = icons[i / 2];
        TableCards.shuffle(triples, random);
        int[] faces = new int[SIZE];
        // Each six picks along this legal route clear two triples, so every deal has an unaided solution.
        for (int i = 0; i < SIZE; i += 6) {
            int a = triples[i / 3], b = triples[i / 3 + 1];
            int[] group = {a, a, a, b, b, b};
            TableCards.shuffle(group, random);
            for (int j = 0; j < group.length; j++) faces[order[i+j]] = group[j];
        }
        return faces;
    }
}
