package catan.gui;

import catan.game.Building;
import catan.game.GameState;
import catan.model.*;
import javafx.geometry.VPos;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import java.util.List;

public final class BoardPane extends Pane {
    public interface Listener {
        void vertexClicked(Vertex v);
        void edgeClicked(Edge e);
        void hexClicked(Hex h);
    }

    private static final double S = 50;
    private static final double R3 = Math.sqrt(3);
    private static final double CX = 340;
    private static final double CY = 310;
    private static final Color[] PLAYER_COLORS = {
            Color.web("#D32F2F"), Color.web("#1976D2"), Color.web("#F57C00"), Color.web("#7B1FA2")
    };

    private final Listener listener;

    public BoardPane(Listener listener) {
        this.listener = listener;
        setPrefSize(680, 620);
        setMinSize(680, 620);
        setStyle("-fx-background-color: #5BA8D6;");
    }

    public static Color playerColor(int id) {
        return PLAYER_COLORS[id % PLAYER_COLORS.length];
    }

    public void render(GameState s) {
        getChildren().clear();
        Board board = s.board;
        for (var entry : board.tiles().entrySet()) {
            drawTile(entry.getKey(), entry.getValue(), s.robber);
        }
        for (Edge e : board.edges()) drawEdge(board, e, s);
        for (Vertex v : board.vertices()) drawVertex(v, s);
    }

    // ----- geometry -----

    private static double[] center(Hex h) {
        return new double[] {CX + S * R3 * (h.q() + h.r() / 2.0), CY + S * 1.5 * h.r()};
    }

    private static double[] point(Vertex v) {
        double[] a = center(v.a());
        double[] b = center(v.b());
        double[] c = center(v.c());
        return new double[] {(a[0] + b[0] + c[0]) / 3, (a[1] + b[1] + c[1]) / 3};
    }

    // ----- drawing -----

    private void drawTile(Hex h, Tile t, Hex robber) {
        Polygon poly = new Polygon();
        for (int i = 0; i < 6; i++) {
            double[] p = point(new Vertex(h, h.neighbor(i), h.neighbor(i + 1)));
            poly.getPoints().addAll(p[0], p[1]);
        }
        poly.setFill(terrainColor(t.terrain()));
        poly.setStroke(Color.web("#37474F"));
        poly.setStrokeWidth(2);
        poly.setOnMouseClicked(ev -> listener.hexClicked(h));
        getChildren().add(poly);

        double[] c = center(h);
        centeredText(terrainName(t.terrain()), c[0], c[1] - 30, 11, FontWeight.NORMAL, Color.web("#263238"));

        if (t.number() != 0) {
            Circle token = new Circle(c[0], c[1], 16, Color.web("#F5F0DC"));
            token.setStroke(Color.web("#37474F"));
            token.setMouseTransparent(true);
            getChildren().add(token);
            boolean hot = t.number() == 6 || t.number() == 8;
            centeredText(String.valueOf(t.number()), c[0], c[1], 15, FontWeight.BOLD,
                    hot ? Color.web("#C62828") : Color.web("#263238"));
        }

        if (h.equals(robber)) {
            Circle r = new Circle(c[0], c[1] + 29, 11, Color.web("#212121"));
            r.setStroke(Color.WHITE);
            r.setMouseTransparent(true);
            getChildren().add(r);
        }
    }

    private void drawEdge(Board board, Edge e, GameState s) {
        List<Vertex> ends = board.endsOf(e);
        double[] a = point(ends.get(0));
        double[] b = point(ends.get(1));
        Integer owner = s.roads.get(e);

        if (owner != null) {
            Line outline = line(a, b, Color.web("#212121"), 11);
            outline.setMouseTransparent(true);
            Line road = line(a, b, playerColor(owner), 7);
            road.setOnMouseClicked(ev -> listener.edgeClicked(e));
            getChildren().addAll(outline, road);
            return;
        }

        Line hit = line(a, b, Color.TRANSPARENT, 14);
        hit.setOnMouseEntered(ev -> hit.setStroke(Color.web("#FFFFFF", 0.7)));
        hit.setOnMouseExited(ev -> hit.setStroke(Color.TRANSPARENT));
        hit.setOnMouseClicked(ev -> listener.edgeClicked(e));
        getChildren().add(hit);
    }

    private void drawVertex(Vertex v, GameState s) {
        double[] p = point(v);
        Building b = s.buildings.get(v);

        if (b == null) {
            Circle spot = new Circle(p[0], p[1], 9, Color.TRANSPARENT);
            spot.setOnMouseEntered(ev -> spot.setFill(Color.web("#FFFFFF", 0.8)));
            spot.setOnMouseExited(ev -> spot.setFill(Color.TRANSPARENT));
            spot.setOnMouseClicked(ev -> listener.vertexClicked(v));
            getChildren().add(spot);
            return;
        }

        double k = b.type() == Building.Type.CITY ? 1.45 : 1.0;
        Polygon house = new Polygon(
                p[0] - 9 * k, p[1] + 8 * k,
                p[0] - 9 * k, p[1] - 3 * k,
                p[0], p[1] - 12 * k,
                p[0] + 9 * k, p[1] - 3 * k,
                p[0] + 9 * k, p[1] + 8 * k);
        house.setFill(playerColor(b.owner()));
        house.setStroke(Color.web("#212121"));
        house.setStrokeWidth(2);
        house.setOnMouseClicked(ev -> listener.vertexClicked(v));
        getChildren().add(house);
    }

    private static Line line(double[] a, double[] b, Color color, double width) {
        Line l = new Line(a[0], a[1], b[0], b[1]);
        l.setStroke(color);
        l.setStrokeWidth(width);
        l.setStrokeLineCap(StrokeLineCap.ROUND);
        return l;
    }

    private void centeredText(String str, double x, double y, double size, FontWeight weight, Color color) {
        Text t = new Text(str);
        t.setFont(Font.font("System", weight, size));
        t.setFill(color);
        t.setTextOrigin(VPos.CENTER);
        t.setX(x - t.getLayoutBounds().getWidth() / 2);
        t.setY(y);
        t.setMouseTransparent(true);
        getChildren().add(t);
    }

    private static Color terrainColor(Terrain t) {
        return switch (t) {
            case FOREST -> Color.web("#4E8F3A");
            case PASTURE -> Color.web("#A5D26B");
            case FIELDS -> Color.web("#F2D04B");
            case HILLS -> Color.web("#C8643C");
            case MOUNTAINS -> Color.web("#8D9AA3");
            case DESERT -> Color.web("#E8D9A8");
        };
    }

    private static String terrainName(Terrain t) {
        return switch (t) {
            case FOREST -> "Forest";
            case PASTURE -> "Pasture";
            case FIELDS -> "Fields";
            case HILLS -> "Hills";
            case MOUNTAINS -> "Mountains";
            case DESERT -> "Desert";
        };
    }
}