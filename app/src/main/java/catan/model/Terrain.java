package catan.model;

public enum Terrain {
    HILLS(Resource.BRICK), FOREST(Resource.LUMBER), PASTURE(Resource.WOOL),
    FIELDS(Resource.GRAIN), MOUNTAINS(Resource.ORE), DESERT(null);

    public final Resource produces;
    Terrain(Resource produces) { this.produces = produces; }
}