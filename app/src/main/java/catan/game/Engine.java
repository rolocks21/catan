package catan.game;

import catan.model.*;
import java.util.EnumMap;
import java.util.Random;

public final class Engine {
    private final GameState s;
    private final Random rng;

    public Engine(Board board, int numPlayers, Random rng) {
        this.s = new GameState(board, numPlayers);
        this.rng = rng;
    }

    public GameState state() { return s; }

    public Board board() { return s.board; }

    public Result apply(int player, Action action) {
        if (s.phase == Phase.GAME_OVER) return Result.failure("The game is over");
        if (player != s.current) return Result.failure("It's not your turn");
        return switch (action) {
            case Action.PlaceSetupSettlement a -> placeSetupSettlement(player, a.vertex());
            case Action.PlaceSetupRoad a -> placeSetupRoad(player, a.edge());
            case Action.RollDice a -> rollDice();
            case Action.EndTurn a -> endTurn();
        };
    }

    private Result placeSetupSettlement(int player, Vertex v) {
        if (s.phase != Phase.SETUP_SETTLEMENT) return Result.failure("Place a road now");
        if (!s.board.vertices().contains(v)) return Result.failure("That's not a corner on this board");
        if (s.buildings.containsKey(v)) return Result.failure("That corner is already taken");
        for (Vertex n : s.board.neighborsOf(v)) {
            if (s.buildings.containsKey(n)) return Result.failure("Too close to another settlement");
        }

        s.buildings.put(v, new Building(player, Building.Type.SETTLEMENT));
        s.players.get(player).settlementsLeft--;
        s.lastSetupSettlement = v;

        boolean secondRound = s.setupIndex >= s.setupOrder.size() / 2;
        if (secondRound) {
            for (Hex h : s.board.hexesOf(v)) {
                Resource r = s.board.tiles().get(h).terrain().produces;
                if (r != null) give(player, r, 1);
            }
        }
        s.phase = Phase.SETUP_ROAD;
        return Result.success();
    }

    private Result placeSetupRoad(int player, Edge e) {
        if (s.phase != Phase.SETUP_ROAD) return Result.failure("Place a settlement first");
        if (!s.board.edges().contains(e)) return Result.failure("That's not a side on this board");
        if (s.roads.containsKey(e)) return Result.failure("That side already has a road");
        if (!s.board.endsOf(e).contains(s.lastSetupSettlement)) {
            return Result.failure("The road must touch the settlement you just placed");
        }

        s.roads.put(e, player);
        s.players.get(player).roadsLeft--;

        s.setupIndex++;
        if (s.setupIndex == s.setupOrder.size()) {
            s.phase = Phase.ROLL;
            s.current = 0;
        } else {
            s.current = s.setupOrder.get(s.setupIndex);
            s.phase = Phase.SETUP_SETTLEMENT;
        }
        return Result.success();
    }

    private Result rollDice() {
        if (s.phase != Phase.ROLL) return Result.failure("You can't roll right now");
        int total = rng.nextInt(6) + 1 + rng.nextInt(6) + 1;
        s.lastRoll = total;
        if (total != 7) distribute(total);
        s.phase = Phase.MAIN;
        return Result.success();
    }

    private Result endTurn() {
        if (s.phase != Phase.MAIN) return Result.failure("Roll the dice first");
        s.current = (s.current + 1) % s.players.size();
        s.phase = Phase.ROLL;
        return Result.success();
    }

    void distribute(int total) {
        int n = s.players.size();
        EnumMap<Resource, int[]> owed = new EnumMap<>(Resource.class);
        for (Resource r : Resource.values()) owed.put(r, new int[n]);

        for (var entry : s.board.tiles().entrySet()) {
            Hex h = entry.getKey();
            Tile t = entry.getValue();
            Resource r = t.terrain().produces;
            if (r == null || t.number() != total || h.equals(s.robber)) continue;
            for (int i = 0; i < 6; i++) {
                Vertex corner = new Vertex(h, h.neighbor(i), h.neighbor(i + 1));
                Building b = s.buildings.get(corner);
                if (b != null) {
                    owed.get(r)[b.owner()] += (b.type() == Building.Type.CITY) ? 2 : 1;
                }
            }
        }

        for (Resource r : Resource.values()) {
            int[] amounts = owed.get(r);
            int sum = 0;
            int payees = 0;
            int onlyPayee = -1;
            for (int p = 0; p < n; p++) {
                if (amounts[p] > 0) {
                    sum += amounts[p];
                    payees++;
                    onlyPayee = p;
                }
            }
            if (sum == 0) continue;

            int available = s.bank.get(r);
            if (sum <= available) {
                for (int p = 0; p < n; p++) give(p, r, amounts[p]);
            } else if (payees == 1) {
                give(onlyPayee, r, available);
            }
        }
    }

    private void give(int player, Resource r, int amount) {
        if (amount <= 0) return;
        s.players.get(player).add(r, amount);
        s.bank.merge(r, -amount, Integer::sum);
    }
}