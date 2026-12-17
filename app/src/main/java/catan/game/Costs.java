package catan.game;

import catan.model.Resource;
import java.util.Map;

public final class Costs {
    private Costs() {}

    public static final Map<Resource, Integer> ROAD =
            Map.of(Resource.BRICK, 1, Resource.LUMBER, 1);

    public static final Map<Resource, Integer> SETTLEMENT =
            Map.of(Resource.BRICK, 1, Resource.LUMBER, 1, Resource.WOOL, 1, Resource.GRAIN, 1);

    public static final Map<Resource, Integer> CITY =
            Map.of(Resource.GRAIN, 2, Resource.ORE, 3);
}