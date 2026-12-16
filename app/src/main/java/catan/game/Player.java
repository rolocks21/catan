package catan.game;

import catan.model.Resource;
import java.util.EnumMap;

public final class Player {
    public final int id;
    public final EnumMap<Resource, Integer> hand = new EnumMap<>(Resource.class);
    public int settlementsLeft = 5, citiesLeft = 4, roadsLeft = 15;

    public Player(int id) {
        this.id = id;
        for (Resource r : Resource.values()) hand.put(r, 0);
    }

    public void add(Resource r, int n) { hand.merge(r, n, Integer::sum); }
    public int count(Resource r) { return hand.get(r); }
    public int totalCards() { return hand.values().stream().mapToInt(Integer::intValue).sum(); }
}