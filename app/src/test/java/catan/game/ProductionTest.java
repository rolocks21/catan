package catan.game;

import catan.model.*;
import org.junit.jupiter.api.Test;
import java.util.Map;
import java.util.Random;
import static org.junit.jupiter.api.Assertions.*;

class ProductionTest {
    private static final Hex FIELDS_HEX = new Hex(0, 0);

    // fields (number 8) at (0,0) and a desert at (1,0)
    private Engine tinyEngine() {
        Map<Hex, Tile> tiles = Map.of(
                FIELDS_HEX, new Tile(Terrain.FIELDS, 8),
                new Hex(1, 0), new Tile(Terrain.DESERT, 0));
        return new Engine(new Board(tiles), 2, new Random(1));
    }

    private Vertex cornerA() { return new Vertex(FIELDS_HEX, FIELDS_HEX.neighbor(0), FIELDS_HEX.neighbor(1)); }
    private Vertex cornerB() { return new Vertex(FIELDS_HEX, FIELDS_HEX.neighbor(1), FIELDS_HEX.neighbor(2)); }

    @Test
    void settlementGetsOneResource() {
        Engine e = tinyEngine();
        e.state().buildings.put(cornerA(), new Building(0, Building.Type.SETTLEMENT));
        e.distribute(8);
        assertEquals(1, e.state().players.get(0).count(Resource.GRAIN));
        assertEquals(18, e.state().bank.get(Resource.GRAIN));
    }

    @Test
    void cityGetsTwoResources() {
        Engine e = tinyEngine();
        e.state().buildings.put(cornerA(), new Building(0, Building.Type.CITY));
        e.distribute(8);
        assertEquals(2, e.state().players.get(0).count(Resource.GRAIN));
    }

    @Test
    void wrongNumberGivesNothing() {
        Engine e = tinyEngine();
        e.state().buildings.put(cornerA(), new Building(0, Building.Type.SETTLEMENT));
        e.distribute(6);
        assertEquals(0, e.state().players.get(0).totalCards());
    }

    @Test
    void robberBlocksProduction() {
        Engine e = tinyEngine();
        e.state().buildings.put(cornerA(), new Building(0, Building.Type.SETTLEMENT));
        e.state().robber = FIELDS_HEX;
        e.distribute(8);
        assertEquals(0, e.state().players.get(0).totalCards());
    }

    @Test
    void shortageWithTwoPayeesPaysNobody() {
        Engine e = tinyEngine();
        e.state().buildings.put(cornerA(), new Building(0, Building.Type.SETTLEMENT));
        e.state().buildings.put(cornerB(), new Building(1, Building.Type.SETTLEMENT));
        e.state().bank.put(Resource.GRAIN, 1);
        e.distribute(8);
        assertEquals(0, e.state().players.get(0).count(Resource.GRAIN));
        assertEquals(0, e.state().players.get(1).count(Resource.GRAIN));
    }

    @Test
    void shortageWithOnePayeeGivesWhatIsLeft() {
        Engine e = tinyEngine();
        e.state().buildings.put(cornerA(), new Building(0, Building.Type.CITY));
        e.state().bank.put(Resource.GRAIN, 1);
        e.distribute(8);
        assertEquals(1, e.state().players.get(0).count(Resource.GRAIN));
        assertEquals(0, e.state().bank.get(Resource.GRAIN));
    }

    @Test
    void turnFlowRollThenEndTurn() {
        Engine e = tinyEngine();
        e.state().phase = Phase.ROLL;
        assertFalse(e.apply(0, new Action.EndTurn()).ok());   // must roll first
        assertTrue(e.apply(0, new Action.RollDice()).ok());
        assertEquals(Phase.MAIN, e.state().phase);
        assertFalse(e.apply(0, new Action.RollDice()).ok());  // can't roll twice
        assertTrue(e.apply(0, new Action.EndTurn()).ok());
        assertEquals(1, e.state().current);
        assertEquals(Phase.ROLL, e.state().phase);
    }
}