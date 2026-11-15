package catan.model;

public record Edge(Hex a, Hex b) {
    public Edge {
        if (a.q() > b.q() || (a.q() == b.q() && a.r() > b.r())) {
            Hex t = a; a = b; b = t;
        }
    }
}