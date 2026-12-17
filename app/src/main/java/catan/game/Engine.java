package catan.game;

import catan.model.*;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;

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
        if (player < 0 || player >= s.players.size()) return Result.failure("Unknown player");
        boolean isDiscard = action instanceof Action.Discard;
        if (!isDiscard && player != s.current) return Result.failure("It's not your turn");
        return switch (action) {
            case Action.PlaceSetupSettlement a -> placeSetupSettlement(player, a.vertex());
            case Action.PlaceSetupRoad a -> placeSetupRoad(player, a.edge());
            case Action.RollDice a -> rollDice();
            case Action.Discard a -> discard(player, a.cards());
            case Action.MoveRobber a -> moveRobber(player, a.hex(), a.victim());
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
        return resolveRoll(total);
    }

    Result resolveRoll(int total) {
        s.lastRoll = total;
        if (total != 7) {
            distribute(total);
            s.phase = Phase.MAIN;
            return Result.success();
        }
        s.discardOwed.clear();
        for (Player p : s.players) {
            if (p.totalCards() > 7) s.discardOwed.put(p.id, p.totalCards() / 2);
        }
        s.phase = s.discardOwed.isEmpty() ? Phase.MOVE_ROBBER : Phase.DISCARD;
        return Result.success();
    }

    private Result discard(int player, Map<Resource, Integer> cards) {
        if (s.phase != Phase.DISCARD) return Result.failure("Nobody has to discard right now");
        Integer owed = s.discardOwed.get(player);
        if (owed == null) return Result.failure("You don't have to discard");

        Player p = s.players.get(player);
        int total = 0;
        for (var entry : cards.entrySet()) {
            int n = entry.getValue();
            if (n < 0) return Result.failure("Invalid card count");
            if (n > p.count(entry.getKey())) return Result.failure("You don't have those cards");
            total += n;
        }
        if (total != owed) return Result.failure("You must discard exactly " + owed + " cards");

        for (var entry : cards.entrySet()) {
            p.add(entry.getKey(), -entry.getValue());
            s.bank.merge(entry.getKey(), entry.getValue(), Integer::sum);
        }
        s.discardOwed.remove(player);
        if (s.discardOwed.isEmpty()) s.phase = Phase.MOVE_ROBBER;
        return Result.success();
    }

    private Result moveRobber(int player, Hex hex, Integer victim) {
        if (s.phase != Phase.MOVE_ROBBER) return Result.failure("You can't move the robber right now");
        if (!s.board.tiles().containsKey(hex)) return Result.failure("That tile isn't on the board");
        if (hex.equals(s.robber)) return Result.failure("The robber must move to a different tile");

        Set<Integer> candidates = new TreeSet<>();
        for (int i = 0; i < 6; i++) {
            Building b = s.buildings.get(new Vertex(hex, hex.neighbor(i), hex.neighbor(i + 1)));
            if (b != null && b.owner() != player) candidates.add(b.owner());
        }
        if (!candidates.isEmpty() && victim == null) return Result.failure("Choose a player to steal from");
        if (victim != null && !candidates.contains(victim)) {
            return Result.failure("You can only steal from a player next to that tile");
        }

        s.robber = hex;
        if (victim != null) steal(player, victim);
        s.phase = Phase.MAIN;
        return Result.success();
    }

    private void steal(int thief, int victim) {
        Player v = s.players.get(victim);
        if (v.totalCards() == 0) return;
        List<Resource> pool = new ArrayList<>();
        for (Resource r : Resource.values()) {
            for (int i = 0; i < v.count(r); i++) pool.add(r);
        }
        Resource taken = pool.get(rng.nextInt(pool.size()));
        v.add(taken, -1);
        s.players.get(thief).add(taken, 1);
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