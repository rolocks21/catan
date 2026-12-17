package catan.game;

import catan.model.*;
import org.junit.jupiter.api.Test;
import java.util.Map;
import java.util.Random;
import static org.junit.jupiter.api.Assertions.*;

class SevenTest {
    private static final Hex FIELDS_HEX = new Hex(0, 0);
    private static final Hex DESERT_HEX = new Hex(1, 0);

    private Engine tinyEngine() {
        Map<Hex, Tile> tiles = Map.of(
                FIELDS_HEX, new Tile(Terrain.FIELDS, 8),
                DESERT_HEX, new Tile(Terrain.DESERT, 0));
        Engine e = new Engine(new Board(tiles), 2, new Random(1));
        e.state().phase = Phase.ROLL;
        return e;
    }

    private Vertex cornerA() {
        return new Vertex(FIELDS_HEX, FIELDS_HEX.neighbor(0), FIELDS_HEX.neighbor(1));
    }

    @Test
    void sevenWithNoBigHandsGoesStraightToRobber() {
        Engine e = tinyEngine();
        e.resolveRoll(7);
        assertEquals(Phase.MOVE_ROBBER, e.state().phase);
    }

    @Test
    void sevenMakesBigHandsDiscardHalfRoundedDown() {
        Engine e = tinyEngine();
        e.state().players.get(1).add(Resource.WOOL, 9);
        e.resolveRoll(7);
        assertEquals(Phase.DISCARD, e.state().phase);
        assertEquals(4, e.state().discardOwed.get(1));
        assertNull(e.state().discardOwed.get(0));
    }

    @Test
    void playerCanDiscardOutOfTurn() {
        Engine e = tinyEngine();
        e.state().players.get(1).add(Resource.WOOL, 9);
        e.resolveRoll(7);

        Result wrong = e.apply(1, new Action.Discard(Map.of(Resource.WOOL, 3)));
        assertFalse(wrong.ok());

        Result ok = e.apply(1, new Action.Discard(Map.of(Resource.WOOL, 4)));
        assertTrue(ok.ok());
        assertEquals(5, e.state().players.get(1).count(Resource.WOOL));
        assertEquals(23, e.state().bank.get(Resource.WOOL));
        assertEquals(Phase.MOVE_ROBBER, e.state().phase);
    }

    @Test
    void cannotDiscardCardsYouDoNotHave() {
        Engine e = tinyEngine();
        e.state().players.get(1).add(Resource.WOOL, 8);
        e.resolveRoll(7);
        assertFalse(e.apply(1, new Action.Discard(Map.of(Resource.ORE, 4))).ok());
    }

    @Test
    void robberMustMoveToDifferentTile() {
        Engine e = tinyEngine();
        e.resolveRoll(7);
        assertEquals(DESERT_HEX, e.state().robber);
        assertFalse(e.apply(0, new Action.MoveRobber(DESERT_HEX, null)).ok());
        assertFalse(e.apply(0, new Action.MoveRobber(new Hex(5, 5), null)).ok());
    }

    @Test
    void movingRobberWithNoVictimsWorks() {
        Engine e = tinyEngine();
        e.resolveRoll(7);
        assertTrue(e.apply(0, new Action.MoveRobber(FIELDS_HEX, null)).ok());
        assertEquals(FIELDS_HEX, e.state().robber);
        assertEquals(Phase.MAIN, e.state().phase);
    }

    @Test
    void mustPickVictimWhenSomeoneIsAdjacent() {
        Engine e = tinyEngine();
        e.state().buildings.put(cornerA(), new Building(1, Building.Type.SETTLEMENT));
        e.resolveRoll(7);
        assertFalse(e.apply(0, new Action.MoveRobber(FIELDS_HEX, null)).ok());
        assertFalse(e.apply(0, new Action.MoveRobber(FIELDS_HEX, 0)).ok());
    }

    @Test
    void stealingMovesOneCardToTheThief() {
        Engine e = tinyEngine();
        e.state().buildings.put(cornerA(), new Building(1, Building.Type.SETTLEMENT));
        e.state().players.get(1).add(Resource.LUMBER, 1);
        e.resolveRoll(7);

        assertTrue(e.apply(0, new Action.MoveRobber(FIELDS_HEX, 1)).ok());
        assertEquals(1, e.state().players.get(0).count(Resource.LUMBER));
        assertEquals(0, e.state().players.get(1).totalCards());
        assertEquals(Phase.MAIN, e.state().phase);
    }

    @Test
    void stealingFromEmptyHandTakesNothing() {
        Engine e = tinyEngine();
        e.state().buildings.put(cornerA(), new Building(1, Building.Type.SETTLEMENT));
        e.resolveRoll(7);
        assertTrue(e.apply(0, new Action.MoveRobber(FIELDS_HEX, 1)).ok());
        assertEquals(0, e.state().players.get(0).totalCards());
    }
}