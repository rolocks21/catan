package catan.model;

import java.util.*;

public final class BoardFactory {
    public static Board create(Random rng) {
        List<Hex> hexes = new ArrayList<>();
        for (int q = -2; q <= 2; q++) {
            for (int r = -2; r <= 2; r++) {
                Hex h = new Hex(q, r);
                if (h.ringDistance() <= 2) hexes.add(h);
            }
        }

        List<Terrain> terrains = new ArrayList<>();
        addCopies(terrains, Terrain.FOREST, 4);
        addCopies(terrains, Terrain.PASTURE, 4);
        addCopies(terrains, Terrain.FIELDS, 4);
        addCopies(terrains, Terrain.HILLS, 3);
        addCopies(terrains, Terrain.MOUNTAINS, 3);
        addCopies(terrains, Terrain.DESERT, 1);
        Collections.shuffle(terrains, rng);

        List<Integer> numbers = new ArrayList<>(
                List.of(2, 3, 3, 4, 4, 5, 5, 6, 6, 8, 8, 9, 9, 10, 10, 11, 11, 12));
        Collections.shuffle(numbers, rng);

        Map<Hex, Tile> tiles = new HashMap<>();
        int next = 0;
        for (int i = 0; i < hexes.size(); i++) {
            Terrain t = terrains.get(i);
            int number = (t == Terrain.DESERT) ? 0 : numbers.get(next++);
            tiles.put(hexes.get(i), new Tile(t, number));
        }
        return new Board(tiles);
    }

    private static void addCopies(List<Terrain> list, Terrain t, int n) {
        for (int i = 0; i < n; i++) list.add(t);
    }
}