package catan.game;

public record Result(boolean ok, String error) {
    public static Result success() { return new Result(true, null); }
    public static Result failure(String reason) { return new Result(false, reason); }
}