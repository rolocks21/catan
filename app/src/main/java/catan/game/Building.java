package catan.game;

public record Building(int owner, Type type) {
    public enum Type { SETTLEMENT, CITY }
}