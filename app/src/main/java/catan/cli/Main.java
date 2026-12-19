package catan.cli;

import catan.game.*;
import catan.model.*;
import java.util.*;

public final class Main {
    private final Engine engine;
    private final BoardView view;

    private Main(int numPlayers, long seed) {
        Board board = BoardFactory.create(new Random(seed));
        this.engine = new Engine(board, numPlayers, new Random(seed + 1));
        this.view = new BoardView(board);
    }

    public static void main(String[] args) {
        int players = 4;
        long seed = System.currentTimeMillis();
        try {
            if (args.length > 0) players = Integer.parseInt(args[0]);
            if (args.length > 1) seed = Long.parseLong(args[1]);
        } catch (NumberFormatException ex) {
            System.out.println("Usage: Main [players 2-4] [seed]");
            return;
        }
        if (players < 2 || players > 4) {
            System.out.println("Players must be between 2 and 4.");
            return;
        }
        System.out.println("Catan | players: " + players + " | seed: " + seed);
        new Main(players, seed).run();
    }

    private void run() {
        printBoard();
        System.out.println("Type 'help' for commands. Quick start: 'autosetup', then 'roll'.");
        try (Scanner in = new Scanner(System.in)) {
            while (true) {
                GameState s = engine.state();
                System.out.print("P" + (s.current + 1) + " [" + s.phase + "]> ");
                if (!in.hasNextLine()) break;
                String line = in.nextLine().trim();
                if (line.isEmpty()) continue;
                if (!handle(line)) break;
            }
        }
    }

    private boolean handle(String line) {
        String[] t = line.split("\\s+");
        String cmd = t[0].toLowerCase(Locale.ROOT);
        switch (cmd) {
            case "help", "?" -> printHelp();
            case "board" -> printBoard();
            case "status" -> printStatus();
            case "autosetup" -> autoSetup();
            case "roll" -> doRoll();
            case "settle" -> doSettle(t);
            case "road" -> doRoad(t);
            case "city" -> doCity(t);
            case "discard" -> doDiscard(t);
            case "robber" -> doRobber(t);
            case "end" -> doEnd();
            case "give" -> doGive(t);
            case "quit", "exit" -> { return false; }
            default -> System.out.println("Unknown command. Type 'help'.");
        }
        return true;
    }

    // ----- commands -----

    private void doRoll() {
        GameState s = engine.state();
        int p = s.current;
        if (!act(p, new Action.RollDice())) return;
        System.out.println("P" + (p + 1) + " rolled " + s.lastRoll + ".");
        switch (s.phase) {
            case DISCARD -> {
                for (var e : new TreeMap<>(s.discardOwed).entrySet()) {
                    System.out.println("P" + (e.getKey() + 1) + " must discard " + e.getValue()
                            + " cards: discard " + (e.getKey() + 1) + " <resource> <count> ...");
                }
            }
            case MOVE_ROBBER -> System.out.println("Move the robber: robber <tile#> [victim player#]");
            default -> System.out.println("P" + (p + 1) + " now has: " + hand(s.players.get(p)));
        }
    }

    private void doSettle(String[] t) {
        Integer id = t.length == 2 ? parseInt(t[1]) : null;
        if (id == null) {
            System.out.println("Usage: settle <corner#>");
            return;
        }
        Vertex v = view.vertex(id);
        if (v == null) {
            System.out.println("There is no corner with that number (1-" + view.vertices().size() + ").");
            return;
        }
        GameState s = engine.state();
        boolean setup = s.phase == Phase.SETUP_SETTLEMENT || s.phase == Phase.SETUP_ROAD;
        Action a = setup ? new Action.PlaceSetupSettlement(v) : new Action.BuildSettlement(v);
        if (act(s.current, a)) printBoard();
    }

    private void doRoad(String[] t) {
        Integer a = t.length == 3 ? parseInt(t[1]) : null;
        Integer b = t.length == 3 ? parseInt(t[2]) : null;
        if (a == null || b == null) {
            System.out.println("Usage: road <corner#> <corner#>   (two corners next to each other)");
            return;
        }
        Edge e = view.edgeBetween(a, b);
        if (e == null) {
            System.out.println("Those two corners aren't next to each other.");
            return;
        }
        GameState s = engine.state();
        boolean setup = s.phase == Phase.SETUP_SETTLEMENT || s.phase == Phase.SETUP_ROAD;
        Action act = setup ? new Action.PlaceSetupRoad(e) : new Action.BuildRoad(e);
        if (act(s.current, act)) printBoard();
        if (s.phase == Phase.ROLL && s.setupIndex == s.setupOrder.size()) {
            System.out.println("Setup finished. P" + (s.current + 1) + ", type 'roll'.");
        }
    }

    private void doCity(String[] t) {
        Integer id = t.length == 2 ? parseInt(t[1]) : null;
        Vertex v = id == null ? null : view.vertex(id);
        if (v == null) {
            System.out.println("Usage: city <corner#>");
            return;
        }
        if (act(engine.state().current, new Action.BuildCity(v))) printBoard();
    }

    private void doDiscard(String[] t) {
        GameState s = engine.state();
        Integer player = (t.length >= 4 && t.length % 2 == 0) ? parseInt(t[1]) : null;
        if (player == null || player < 1 || player > s.players.size()) {
            System.out.println("Usage: discard <player#> <resource> <count> [<resource> <count> ...]");
            return;
        }
        Map<Resource, Integer> cards = new EnumMap<>(Resource.class);
        for (int i = 2; i < t.length; i += 2) {
            Resource r = parseResource(t[i]);
            Integer n = parseInt(t[i + 1]);
            if (r == null || n == null) {
                System.out.println("Usage: discard <player#> <resource> <count> ...");
                return;
            }
            cards.merge(r, n, Integer::sum);
        }
        if (!act(player - 1, new Action.Discard(cards))) return;
        if (s.phase == Phase.MOVE_ROBBER) {
            System.out.println("Everyone has discarded. P" + (s.current + 1)
                    + ": robber <tile#> [victim player#]");
        } else {
            StringBuilder waiting = new StringBuilder();
            for (int id : new TreeSet<>(s.discardOwed.keySet())) waiting.append(" P").append(id + 1);
            System.out.println("Still waiting on:" + waiting);
        }
    }

    private void doRobber(String[] t) {
        Integer tile = (t.length == 2 || t.length == 3) ? parseInt(t[1]) : null;
        Hex h = tile == null ? null : view.hex(tile);
        if (h == null) {
            System.out.println("Usage: robber <tile#> [victim player#]");
            return;
        }
        Integer victim = null;
        if (t.length == 3) {
            Integer v = parseInt(t[2]);
            if (v == null) {
                System.out.println("Usage: robber <tile#> [victim player#]");
                return;
            }
            victim = v - 1;
        }
        if (act(engine.state().current, new Action.MoveRobber(h, victim))) printBoard();
    }

    private void doEnd() {
        GameState s = engine.state();
        if (act(s.current, new Action.EndTurn())) {
            System.out.println("It's P" + (s.current + 1) + "'s turn. Type 'roll'.");
        }
    }

    private void doGive(String[] t) {
        GameState s = engine.state();
        Integer player = t.length == 4 ? parseInt(t[1]) : null;
        Resource r = t.length == 4 ? parseResource(t[2]) : null;
        Integer n = t.length == 4 ? parseInt(t[3]) : null;
        if (player == null || r == null || n == null || player < 1 || player > s.players.size()) {
            System.out.println("Usage: give <player#> <resource> <count>   (debug cheat)");
            return;
        }
        s.players.get(player - 1).add(r, n);
        System.out.println("P" + player + " now has: " + hand(s.players.get(player - 1)));
    }

    private void autoSetup() {
        GameState s = engine.state();
        if (s.phase != Phase.SETUP_SETTLEMENT && s.phase != Phase.SETUP_ROAD) {
            System.out.println("Setup is already finished.");
            return;
        }
        while (s.phase == Phase.SETUP_SETTLEMENT || s.phase == Phase.SETUP_ROAD) {
            int p = s.current;
            Vertex chosen = s.lastSetupSettlement;
            if (s.phase == Phase.SETUP_SETTLEMENT) {
                chosen = null;
                for (Vertex v : view.vertices()) {
                    if (engine.apply(p, new Action.PlaceSetupSettlement(v)).ok()) {
                        chosen = v;
                        break;
                    }
                }
                if (chosen == null) {
                    System.out.println("Couldn't find a legal settlement spot.");
                    return;
                }
            }
            boolean roadPlaced = false;
            for (Edge e : engine.board().edgesOf(chosen)) {
                if (engine.apply(p, new Action.PlaceSetupRoad(e)).ok()) {
                    roadPlaced = true;
                    break;
                }
            }
            if (!roadPlaced) {
                System.out.println("Couldn't find a legal road spot.");
                return;
            }
        }
        printBoard();
        System.out.println("Setup finished. P" + (s.current + 1) + ", type 'roll'.");
    }

    // ----- output -----

    private void printBoard() {
        System.out.println(view.render(engine.state()));
        System.out.println(BoardView.legend());
    }

    private void printStatus() {
        GameState s = engine.state();
        System.out.println("Phase: " + s.phase + " | Turn: P" + (s.current + 1)
                + " | Last roll: " + (s.lastRoll == 0 ? "-" : s.lastRoll));

        Map<Integer, List<String>> buildings = new TreeMap<>();
        for (Vertex v : view.vertices()) {
            Building b = s.buildings.get(v);
            if (b == null) continue;
            buildings.computeIfAbsent(b.owner(), k -> new ArrayList<>())
                    .add((b.type() == Building.Type.SETTLEMENT ? "S" : "C") + view.id(v));
        }
        Map<Integer, List<String>> roads = new TreeMap<>();
        for (var entry : s.roads.entrySet()) {
            List<Vertex> ends = engine.board().endsOf(entry.getKey());
            int a = view.id(ends.get(0));
            int b = view.id(ends.get(1));
            roads.computeIfAbsent(entry.getValue(), k -> new ArrayList<>())
                    .add(Math.min(a, b) + "-" + Math.max(a, b));
        }

        for (Player p : s.players) {
            System.out.println("P" + (p.id + 1) + (p.id == s.current ? " * " : "   ")
                    + hand(p) + " | VP " + points(s, p.id));
            System.out.println("      buildings: " + buildings.getOrDefault(p.id, List.of())
                    + "  roads: " + roads.getOrDefault(p.id, List.of()));
        }
        System.out.println("(VP counts buildings only for now.)");
    }

    private void printHelp() {
        System.out.println("""
            Commands:
              autosetup                      place all setup settlements and roads automatically
              settle <corner#>               setup settlement, or build one later
              road <corner#> <corner#>       setup road, or build one later
              city <corner#>                 upgrade your settlement
              roll                           roll the dice
              discard <player#> <res> <n>... discard cards after a 7 (repeat <res> <n> pairs)
              robber <tile#> [victim#]       move the robber and steal
              end                            end your turn
              status                         hands, buildings, roads
              board                          redraw the map
              give <player#> <res> <n>       debug: give yourself cards
              quit                           exit
            Resources: brick, lumber, wool, grain, ore""");
    }

    // ----- helpers -----

    private boolean act(int player, Action action) {
        Result r = engine.apply(player, action);
        if (!r.ok()) System.out.println("Error: " + r.error());
        return r.ok();
    }

    private static int points(GameState s, int player) {
        int pts = 0;
        for (Building b : s.buildings.values()) {
            if (b.owner() == player) pts += (b.type() == Building.Type.CITY) ? 2 : 1;
        }
        return pts;
    }

    private static String hand(Player p) {
        StringBuilder sb = new StringBuilder();
        for (Resource r : Resource.values()) {
            if (sb.length() > 0) sb.append(' ');
            sb.append(r.name().toLowerCase(Locale.ROOT)).append(':').append(p.count(r));
        }
        return sb.toString();
    }

    private static Integer parseInt(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static Resource parseResource(String text) {
        try {
            return Resource.valueOf(text.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}