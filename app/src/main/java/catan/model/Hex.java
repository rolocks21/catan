package catan.model;

public record Hex(int q, int r) {
    private static final int[][] DIRS = {{1,0},{1,-1},{0,-1},{-1,0},{-1,1},{0,1}};

    public Hex neighbor(int dir) {
        int[] d = DIRS[Math.floorMod(dir, 6)];
        return new Hex(q + d[0], r + d[1]);
    }

    public int ringDistance() {
        return Math.max(Math.abs(q), Math.max(Math.abs(r), Math.abs(q + r)));
    }
}