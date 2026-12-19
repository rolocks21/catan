package catan.gui;

import catan.game.Costs;
import catan.game.Player;
import catan.model.Resource;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import java.util.Locale;
import java.util.Map;

public final class CostCard extends VBox {
    private final Row road = new Row("Road", Costs.ROAD);
    private final Row settlement = new Row("Settlement", Costs.SETTLEMENT);
    private final Row city = new Row("City", Costs.CITY);

    public CostCard() {
        super(6);
        Label title = new Label("Building costs");
        title.setStyle("-fx-font-weight: bold; -fx-text-fill: #212121;");

        Label legend = new Label("B brick  L lumber  W wool  G grain  O ore");
        legend.setStyle("-fx-font-size: 11px; -fx-text-fill: #5D4037;");

        getChildren().addAll(title, road, settlement, city, legend);
        setPadding(new Insets(8, 10, 8, 10));
        setStyle("-fx-background-color: #FFF8E1; -fx-border-color: #BCAAA4;"
                + " -fx-border-radius: 6; -fx-background-radius: 6;");
    }

    public void update(Player current) {
        road.update(current);
        settlement.update(current);
        city.update(current);
    }

    public static Color resourceColor(Resource r) {
        return switch (r) {
            case BRICK -> Color.web("#C8643C");
            case LUMBER -> Color.web("#4E8F3A");
            case WOOL -> Color.web("#A5D26B");
            case GRAIN -> Color.web("#F2D04B");
            case ORE -> Color.web("#8D9AA3");
        };
    }

    private static StackPane chip(Resource r) {
        Rectangle box = new Rectangle(22, 22);
        box.setArcWidth(6);
        box.setArcHeight(6);
        box.setFill(resourceColor(r));
        box.setStroke(Color.web("#37474F"));

        Text letter = new Text(r.name().substring(0, 1));
        letter.setFont(Font.font("System", FontWeight.BOLD, 12));
        letter.setFill(Color.web("#212121"));

        StackPane chip = new StackPane(box, letter);
        Tooltip.install(chip, new Tooltip(r.name().toLowerCase(Locale.ROOT)));
        return chip;
    }

    private static final class Row extends HBox {
        private final Map<Resource, Integer> cost;
        private final Label mark = new Label();

        Row(String name, Map<Resource, Integer> cost) {
            super(8);
            this.cost = cost;
            setAlignment(Pos.CENTER_LEFT);

            Label label = new Label(name);
            label.setMinWidth(78);
            label.setStyle("-fx-text-fill: #212121;");

            HBox chips = new HBox(3);
            for (Resource r : Resource.values()) {
                for (int i = 0; i < cost.getOrDefault(r, 0); i++) chips.getChildren().add(chip(r));
            }

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            mark.setStyle("-fx-text-fill: #2E7D32; -fx-font-weight: bold;");

            getChildren().addAll(label, chips, spacer, mark);
        }

        void update(Player p) {
            boolean affordable = true;
            for (var entry : cost.entrySet()) {
                if (p.count(entry.getKey()) < entry.getValue()) affordable = false;
            }
            mark.setText(affordable ? "\u2713" : "");
            setOpacity(affordable ? 1.0 : 0.55);
        }
    }
}