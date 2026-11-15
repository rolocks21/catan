package catan.model;

import java.util.*;

public final class Board {
    private final Map<Hex, Tile> tiles;
    private final Map<Vertex, Set<Vertex>> vertexNeighbors = new HashMap<>();
    private final Map<Vertex, Set<Edge>> vertexEdges = new HashMap<>();
    private final Map<Vertex, List<Hex>> vertexHexes = new HashMap<>();
    private final Map<Edge, List<Vertex>> edgeEnds = new HashMap<>();

    public Board(Map<Hex, Tile> tiles) {
        this.tiles = Map.copyOf(tiles);
        for (Hex h : tiles.keySet()) {
            Vertex[] v = new Vertex[6];
            for (int i = 0; i < 6; i++) {
                v[i] = new Vertex(h, h.neighbor(i), h.neighbor(i + 1));
                vertexHexes.computeIfAbsent(v[i], k -> new ArrayList<>()).add(h);
            }
            for (int i = 0; i < 6; i++) {
                Vertex from = v[Math.floorMod(i - 1, 6)];
                Vertex to = v[i];
                Edge e = new Edge(h, h.neighbor(i));
                edgeEnds.putIfAbsent(e, List.of(from, to));
                vertexEdges.computeIfAbsent(from, k -> new HashSet<>()).add(e);
                vertexEdges.computeIfAbsent(to, k -> new HashSet<>()).add(e);
                vertexNeighbors.computeIfAbsent(from, k -> new HashSet<>()).add(to);
                vertexNeighbors.computeIfAbsent(to, k -> new HashSet<>()).add(from);
            }
        }
    }

    public Map<Hex, Tile> tiles() { return tiles; }
    public Set<Vertex> vertices() { return vertexNeighbors.keySet(); }
    public Set<Edge> edges() { return edgeEnds.keySet(); }
    public Set<Vertex> neighborsOf(Vertex v) { return vertexNeighbors.get(v); }
    public Set<Edge> edgesOf(Vertex v) { return vertexEdges.get(v); }
    public List<Hex> hexesOf(Vertex v) { return vertexHexes.get(v); }
    public List<Vertex> endsOf(Edge e) { return edgeEnds.get(e); }
}