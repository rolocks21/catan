package catan.game;

import catan.model.Edge;
import catan.model.Hex;
import catan.model.Resource;
import catan.model.Vertex;
import java.util.Map;

public sealed interface Action {
    record PlaceSetupSettlement(Vertex vertex) implements Action {}
    record PlaceSetupRoad(Edge edge) implements Action {}
    record RollDice() implements Action {}
    record Discard(Map<Resource, Integer> cards) implements Action {}
    record MoveRobber(Hex hex, Integer victim) implements Action {}
    record BuildRoad(Edge edge) implements Action {}
    record BuildSettlement(Vertex vertex) implements Action {}
    record BuildCity(Vertex vertex) implements Action {}
    record EndTurn() implements Action {}
}