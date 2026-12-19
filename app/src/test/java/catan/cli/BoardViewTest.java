package catan.cli;

import catan.game.Engine;
import catan.model.*;
import org.junit.jupiter.api.Test;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class BoardViewTest {
    private final Board board = BoardFactory.create(new Random(42));
    private final BoardView view = new BoardView(board);

    @Test
    void everyCornerGetsAUniqueNumberFromOneTo54() {
        Set<Integer> ids = new HashSet<>();
        for (Vertex v : board.vertices()) ids.add(view.id(v));
        assertEquals(54, ids.size());
        assertTrue(ids.contains(1));
        assertTrue(ids.contains(54));
        assertNull(view.vertex(0));
        assertNull(view.vertex(55));
    }

    @Test
    void everyEdgeCanBeFoundFromItsTwoCorners() {
        for (Edge e : board.edges()) {
            Vertex a = board.endsOf(e).get(0);
            Vertex b = board.endsOf(e).get(1);
            assertEquals(e, view.edgeBetween(view.id(a), view.id(b)));
            assertEquals(e, view.edgeBetween(view.id(b), view.id(a)));
        }
        assertNull(view.edgeBetween(1, 54));
    }

    @Test
    void renderShowsEveryTileAndCorner() {
        Engine engine = new Engine(board, 2, new Random(1));
        String text = view.render(engine.state());
        for (int i = 1; i <= 19; i++) assertTrue(text.contains("#" + i + "\n") || text.contains("#" + i + " "));
        assertTrue(text.contains("54"));
        assertTrue(text.contains("R"));
    }
}