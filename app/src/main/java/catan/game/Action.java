package catan.game;

import catan.model.Edge;
import catan.model.Vertex;

public sealed interface Action {
    record PlaceSetupSettlement(Vertex vertex) implements Action {}
    record PlaceSetupRoad(Edge edge) implements Action {}
    record RollDice() implements Action {}
    record EndTurn() implements Action {}
}