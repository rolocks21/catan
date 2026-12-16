package catan.game;

import catan.model.*;
import org.junit.jupiter.api.Test;
import java.util.Random;
import static org.junit.jupiter.api.Assertions.*;

class EngineSetupTest {
    private Engine newEngine() {
        return new Engine(BoardFactory.create(new Random(42)), 4, new Random(7));
    }

    @Test
    void rejectsWrongPlayer() {
        Engine e = newEngine();
        Vertex v = e.board().vertices().iterator().next();
        assertFalse(e.apply(1, new Action.PlaceSetupSettlement(v)).ok());
    }

    @Test
    void enforcesDistanceRule() {
        Engine e = newEngine();
        Vertex v = e.board().vertices().iterator().next();
        assertTrue(e.apply(0, new Action.PlaceSetupSettlement(v)).ok());
        Edge edge = e.board().edgesOf(v).iterator().next();
        assertTrue(e.apply(0, new Action.PlaceSetupRoad(edge)).ok());

        Vertex adjacent = e.board().neighborsOf(v).iterator().next();
        Result r = e.apply(1, new Action.PlaceSetupSettlement(adjacent));
        assertFalse(r.ok());
        assertEquals("Too close to another settlement", r.error());
    }

    @Test
    void fullSetupEndsInRollPhase() {
        Engine e = newEngine();
        for (int i = 0; i < 8; i++) {
            int p = e.state().current;
            Vertex placed = null;
            for (Vertex v : e.board().vertices()) {
                if (e.apply(p, new Action.PlaceSetupSettlement(v)).ok()) { placed = v; break; }
            }
            assertNotNull(placed);
            Edge edge = e.board().edgesOf(placed).iterator().next();
            assertTrue(e.apply(p, new Action.PlaceSetupRoad(edge)).ok());
        }
        assertEquals(Phase.ROLL, e.state().phase);
        assertEquals(0, e.state().current);
        assertEquals(8, e.state().buildings.size());
        assertEquals(8, e.state().roads.size());
    }
}