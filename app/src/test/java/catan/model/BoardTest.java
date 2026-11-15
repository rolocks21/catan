package catan.model;

import org.junit.jupiter.api.Test;
import java.util.Random;
import static org.junit.jupiter.api.Assertions.*;

class BoardTest {
    @Test
    void standardBoardHasCorrectCounts() {
        Board b = BoardFactory.create(new Random(42));
        assertEquals(19, b.tiles().size());
        assertEquals(54, b.vertices().size());
        assertEquals(72, b.edges().size());
    }

    @Test
    void everyVertexHasTwoOrThreeNeighbors() {
        Board b = BoardFactory.create(new Random(42));
        for (Vertex v : b.vertices()) {
            int n = b.neighborsOf(v).size();
            assertTrue(n == 2 || n == 3, "bad neighbor count: " + n);
        }
    }
}