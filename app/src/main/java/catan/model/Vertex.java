package catan.model;

import java.util.Arrays;
import java.util.Comparator;

public record Vertex(Hex a, Hex b, Hex c) {
    public Vertex {   // sort so the same corner always compares equal
        Hex[] hs = {a, b, c};
        Arrays.sort(hs, Comparator.comparingInt(Hex::q).thenComparingInt(Hex::r));
        a = hs[0]; b = hs[1]; c = hs[2];
    }
}