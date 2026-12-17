package catan.game;

import catan.model.*;
import java.util.*;

public final class GameState {
    public final Board board;
    public final List<Player> players = new ArrayList<>();
    public final Map<Vertex, Building> buildings = new HashMap<>();
    public final Map<Edge, Integer> roads = new HashMap<>();
    public final EnumMap<Resource, Integer> bank = new EnumMap<>(Resource.class);
    public final Map<Integer, Integer> discardOwed = new HashMap<>();   // player id -> cards still to discard
    public Hex robber;
    public int current = 0;
    public int lastRoll;
    public Phase phase = Phase.SETUP_SETTLEMENT;

    public final List<Integer> setupOrder = new ArrayList<>();
    public int setupIndex = 0;
    public Vertex lastSetupSettlement;

    public GameState(Board board, int numPlayers) {
        this.board = board;
        for (int i = 0; i < numPlayers; i++) players.add(new Player(i));
        for (int i = 0; i < numPlayers; i++) setupOrder.add(i);
        for (int i = numPlayers - 1; i >= 0; i--) setupOrder.add(i);
        current = setupOrder.get(0);

        for (Resource r : Resource.values()) bank.put(r, 19);

        robber = board.tiles().entrySet().stream()
                .filter(e -> e.getValue().terrain() == Terrain.DESERT)
                .map(Map.Entry::getKey)
                .findFirst()
                .orElseThrow();
    }
}