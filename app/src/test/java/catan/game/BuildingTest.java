package catan.game;

import catan.model.*;
import org.junit.jupiter.api.Test;
import java.util.Random;
import static org.junit.jupiter.api.Assertions.*;

class BuildingTest {
    private static final Hex C = new Hex(0, 0);

    private Engine engine() {
        Engine e = new Engine(BoardFactory.create(new Random(42)), 2, new Random(1));
        e.state().phase = Phase.MAIN;
        e.state().current = 0;
        return e;
    }

    private Vertex corner(int i) { return new Vertex(C, C.neighbor(i), C.neighbor(i + 1)); }

    private Edge side(int i) { return new Edge(C, C.neighbor(i)); }

    private void give(Engine e, int player, Resource r, int n) {
        e.state().players.get(player).add(r, n);
    }

    private void giveRoadCost(Engine e, int player) {
        give(e, player, Resource.BRICK, 1);
        give(e, player, Resource.LUMBER, 1);
    }

    private void giveSettlementCost(Engine e, int player) {
        giveRoadCost(e, player);
        give(e, player, Resource.WOOL, 1);
        give(e, player, Resource.GRAIN, 1);
    }

    private void settle(Engine e, int player, Vertex v) {
        e.state().buildings.put(v, new Building(player, Building.Type.SETTLEMENT));
        e.state().players.get(player).settlementsLeft--;
    }

    private void road(Engine e, int player, Edge edge) {
        e.state().roads.put(edge, player);
        e.state().players.get(player).roadsLeft--;
    }

    // ----- roads -----

    @Test
    void roadConnectsToOwnSettlementAndCostsBrickAndLumber() {
        Engine e = engine();
        settle(e, 0, corner(0));
        giveRoadCost(e, 0);
        assertTrue(e.apply(0, new Action.BuildRoad(side(1))).ok());
        assertEquals(0, e.state().roads.get(side(1)));
        assertEquals(0, e.state().players.get(0).count(Resource.BRICK));
        assertEquals(0, e.state().players.get(0).count(Resource.LUMBER));
        assertEquals(14, e.state().players.get(0).roadsLeft);
    }

    @Test
    void roadExtendsFromOwnRoad() {
        Engine e = engine();
        settle(e, 0, corner(0));
        road(e, 0, side(1));
        giveRoadCost(e, 0);
        assertTrue(e.apply(0, new Action.BuildRoad(side(2))).ok());
    }

    @Test
    void roadMustConnectToYourNetwork() {
        Engine e = engine();
        settle(e, 0, corner(0));
        giveRoadCost(e, 0);
        Result r = e.apply(0, new Action.BuildRoad(side(3)));
        assertFalse(r.ok());
        assertEquals("A road must connect to your roads or buildings", r.error());
    }

    @Test
    void opponentSettlementBlocksRoadNetwork() {
        Engine e = engine();
        settle(e, 0, corner(0));
        road(e, 0, side(1));
        road(e, 0, side(2));
        settle(e, 1, corner(2));
        giveRoadCost(e, 0);
        assertFalse(e.apply(0, new Action.BuildRoad(side(3))).ok());
    }

    @Test
    void roadPassesThroughCornerWithoutOpponent() {
        Engine e = engine();
        settle(e, 0, corner(0));
        road(e, 0, side(1));
        road(e, 0, side(2));
        giveRoadCost(e, 0);
        assertTrue(e.apply(0, new Action.BuildRoad(side(3))).ok());
    }

    @Test
    void cannotBuildRoadOnOccupiedSide() {
        Engine e = engine();
        settle(e, 0, corner(0));
        road(e, 0, side(1));
        giveRoadCost(e, 0);
        Result r = e.apply(0, new Action.BuildRoad(side(1)));
        assertFalse(r.ok());
        assertEquals("That side already has a road", r.error());
    }

    @Test
    void cannotAffordRoadLeavesStateUnchanged() {
        Engine e = engine();
        settle(e, 0, corner(0));
        give(e, 0, Resource.BRICK, 1);
        Result r = e.apply(0, new Action.BuildRoad(side(1)));
        assertFalse(r.ok());
        assertEquals("You can't afford a road", r.error());
        assertTrue(e.state().roads.isEmpty());
        assertEquals(1, e.state().players.get(0).count(Resource.BRICK));
    }

    @Test
    void cannotBuildOutsideMainPhase() {
        Engine e = engine();
        e.state().phase = Phase.ROLL;
        settle(e, 0, corner(0));
        giveRoadCost(e, 0);
        assertFalse(e.apply(0, new Action.BuildRoad(side(1))).ok());
    }

    @Test
    void cannotBuildWithNoRoadsLeft() {
        Engine e = engine();
        settle(e, 0, corner(0));
        e.state().players.get(0).roadsLeft = 0;
        giveRoadCost(e, 0);
        assertFalse(e.apply(0, new Action.BuildRoad(side(1))).ok());
    }

    // ----- settlements -----

    @Test
    void settlementNeedsOwnRoad() {
        Engine e = engine();
        giveSettlementCost(e, 0);
        Result r = e.apply(0, new Action.BuildSettlement(corner(1)));
        assertFalse(r.ok());
        assertEquals("A settlement must connect to one of your roads", r.error());
    }

    @Test
    void settlementConnectedToRoadWorksAndCosts() {
        Engine e = engine();
        road(e, 0, side(1));
        giveSettlementCost(e, 0);
        assertTrue(e.apply(0, new Action.BuildSettlement(corner(1))).ok());
        assertEquals(Building.Type.SETTLEMENT, e.state().buildings.get(corner(1)).type());
        assertEquals(0, e.state().players.get(0).totalCards());
        assertEquals(4, e.state().players.get(0).settlementsLeft);
    }

    @Test
    void settlementObeysDistanceRule() {
        Engine e = engine();
        settle(e, 0, corner(0));
        road(e, 0, side(1));
        road(e, 0, side(2));
        giveSettlementCost(e, 0);
        Result tooClose = e.apply(0, new Action.BuildSettlement(corner(1)));
        assertFalse(tooClose.ok());
        assertEquals("Too close to another settlement", tooClose.error());
        assertTrue(e.apply(0, new Action.BuildSettlement(corner(2))).ok());
    }

    // ----- cities -----

    @Test
    void cityUpgradesOwnSettlement() {
        Engine e = engine();
        settle(e, 0, corner(0));
        give(e, 0, Resource.GRAIN, 2);
        give(e, 0, Resource.ORE, 3);
        assertTrue(e.apply(0, new Action.BuildCity(corner(0))).ok());
        assertEquals(Building.Type.CITY, e.state().buildings.get(corner(0)).type());
        assertEquals(3, e.state().players.get(0).citiesLeft);
        assertEquals(5, e.state().players.get(0).settlementsLeft);
        assertEquals(0, e.state().players.get(0).totalCards());
    }

    @Test
    void cannotUpgradeOpponentsSettlement() {
        Engine e = engine();
        settle(e, 1, corner(0));
        give(e, 0, Resource.GRAIN, 2);
        give(e, 0, Resource.ORE, 3);
        assertFalse(e.apply(0, new Action.BuildCity(corner(0))).ok());
    }

    @Test
    void cannotUpgradeExistingCity() {
        Engine e = engine();
        e.state().buildings.put(corner(0), new Building(0, Building.Type.CITY));
        give(e, 0, Resource.GRAIN, 2);
        give(e, 0, Resource.ORE, 3);
        Result r = e.apply(0, new Action.BuildCity(corner(0)));
        assertFalse(r.ok());
        assertEquals("That's already a city", r.error());
    }
}