package catan.cli;

import catan.game.Building;
import catan.game.GameState;
import catan.model.*;
import java.util.*;

public final class BoardView {
    private static final int COL_W = 6;
    private static final int MARGIN = 3;

    private final Board board;
    private final List<Vertex> vertices = new ArrayList<>();
    private final Map<Vertex, Integer> vertexIds = new HashMap<>();
    private final List<Hex> hexes = new ArrayList<>();
    private final Map<Hex, Integer> hexIds = new HashMap<>();
    private final int minX;
    private final int maxX;
    private final int minY;
    private final int maxY;

    public BoardView(Board board) {
        this.board = board;

        vertices.addAll(board.vertices());
        vertices.sort(Comparator.comparingInt(BoardView::vy).thenComparingInt(BoardView::vx));
        for (int i = 0; i < vertices.size(); i++) vertexIds.put(vertices.get(i), i + 1);

        hexes.addAll(board.tiles().keySet());
        hexes.sort(Comparator.comparingInt(Hex::r).thenComparingInt(Hex::q));
        for (int i = 0; i < hexes.size(); i++) hexIds.put(hexes.get(i), i + 1);

        int x0 = Integer.MAX_VALUE;
        int x1 = Integer.MIN_VALUE;
        int y0 = Integer.MAX_VALUE;
        int y1 = Integer.MIN_VALUE;
        for (Vertex v : vertices) {
            x0 = Math.min(x0, vx(v));
            x1 = Math.max(x1, vx(v));
            y0 = Math.min(y0, vy(v));
            y1 = Math.max(y1, vy(v));
        }
        this.minX = x0;
        this.maxX = x1;
        this.minY = y0;
        this.maxY = y1;
    }

    // ----- lookups -----

    public List<Vertex> vertices() { return Collections.unmodifiableList(vertices); }

    public int id(Vertex v) { return vertexIds.get(v); }

    public Vertex vertex(int id) {
        return (id >= 1 && id <= vertices.size()) ? vertices.get(id - 1) : null;
    }

    public int id(Hex h) { return hexIds.get(h); }

    public Hex hex(int id) {
        return (id >= 1 && id <= hexes.size()) ? hexes.get(id - 1) : null;
    }

    public Edge edgeBetween(int idA, int idB) {
        Vertex a = vertex(idA);
        Vertex b = vertex(idB);
        if (a == null || b == null) return null;
        for (Edge e : board.edgesOf(a)) {
            if (board.endsOf(e).contains(b)) return e;
        }
        return null;
    }

    // ----- drawing -----

    public String render(GameState s) {
        int rows = maxY - minY + 1;
        int width = (maxX - minX) * COL_W + 2 * MARGIN + 6;
        char[][] g = new char[rows][width];
        for (char[] row : g) Arrays.fill(row, ' ');

        for (Hex h : hexes) {
            Tile t = board.tiles().get(h);
            int c = col(2 * h.q() + h.r());
            int r = row(3 * h.r());
            put(g, r - 1, c, name(t.terrain()));
            String mid = t.number() == 0 ? "" : "[" + t.number() + "]";
            if (h.equals(s.robber)) mid = mid.isEmpty() ? "R" : mid + " R";
            put(g, r, c, mid);
            put(g, r + 1, c, "#" + hexIds.get(h));
        }

        for (Vertex v : vertices) {
            int id = vertexIds.get(v);
            Building b = s.buildings.get(v);
            String label = (b == null)
                    ? String.valueOf(id)
                    : id + ":" + (b.type() == Building.Type.SETTLEMENT ? "S" : "C") + (b.owner() + 1);
            put(g, row(vy(v)), col(vx(v)), label);
        }

        StringBuilder sb = new StringBuilder();
        for (char[] line : g) sb.append(new String(line).stripTrailing()).append('\n');
        return sb.toString();
    }

    public static String legend() {
        return "[8] = dice number, R = robber, #7 = tile number, 12 = empty corner,\n"
                + "12:S1 = settlement of P1, 12:C2 = city of P2\n"
                + "Hills=brick  Forest=lumber  Pasture=wool  Fields=grain  Mtns=ore";
    }

    private int col(int x) { return (x - minX) * COL_W + MARGIN; }

    private int row(int y) { return y - minY; }

    private static int hx(Hex h) { return 2 * h.q() + h.r(); }

    private static int vx(Vertex v) { return (hx(v.a()) + hx(v.b()) + hx(v.c())) / 3; }

    private static int vy(Vertex v) { return v.a().r() + v.b().r() + v.c().r(); }

    private static String name(Terrain t) {
        return switch (t) {
            case HILLS -> "Hills";
            case FOREST -> "Forest";
            case PASTURE -> "Pasture";
            case FIELDS -> "Fields";
            case MOUNTAINS -> "Mtns";
            case DESERT -> "Desert";
        };
    }

    private static void put(char[][] g, int row, int center, String text) {
        if (row < 0 || row >= g.length) return;
        int start = center - text.length() / 2;
        for (int i = 0; i < text.length(); i++) {
            int c = start + i;
            if (c >= 0 && c < g[row].length) g[row][c] = text.charAt(i);
        }
    }
}