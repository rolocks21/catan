package catan.gui;

import catan.game.Action;
import catan.game.Building;
import catan.game.Engine;
import catan.game.GameState;
import catan.game.Phase;
import catan.game.Player;
import catan.game.Result;
import catan.model.BoardFactory;
import catan.model.Edge;
import catan.model.Hex;
import catan.model.Resource;
import catan.model.Vertex;
import javafx.application.Application;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.Spinner;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;

public final class CatanApp extends Application implements BoardPane.Listener {
    private enum Mode { ROAD, SETTLEMENT, CITY }

    private static final int PLAYERS = 4;

    private Engine engine;
    private BoardPane boardPane;
    private Mode mode = Mode.ROAD;

    private final Label turnLabel = new Label();
    private final Label hintLabel = new Label();
    private final Label message = new Label();
    private final VBox playersBox = new VBox(8);
    private final Button rollButton = new Button("Roll dice");
    private final Button endButton = new Button("End turn");
    private final CostCard costCard = new CostCard();

    @Override
    public void start(Stage stage) {
        newGame();
        boardPane = new BoardPane(this);

        ToggleGroup group = new ToggleGroup();
        ToggleButton roadBtn = modeButton("Road", Mode.ROAD, group);
        ToggleButton settleBtn = modeButton("Settlement", Mode.SETTLEMENT, group);
        ToggleButton cityBtn = modeButton("City", Mode.CITY, group);
        roadBtn.setSelected(true);
        group.selectedToggleProperty().addListener((obs, old, now) -> {
            if (now == null) old.setSelected(true);
            else mode = (Mode) now.getUserData();
        });
        HBox modes = new HBox(6, roadBtn, settleBtn, cityBtn);

        rollButton.setOnAction(e -> onRoll());
        endButton.setOnAction(e -> submit(new Action.EndTurn()));

        Button cheatButton = new Button("Give me 2 of each resource");
        cheatButton.setOnAction(e -> {
            Player p = engine.state().players.get(engine.state().current);
            for (Resource r : Resource.values()) p.add(r, 2);
            refresh();
        });
        Button newButton = new Button("New game");
        newButton.setOnAction(e -> {
            newGame();
            say("", false);
            refresh();
        });

        for (Button b : List.of(rollButton, endButton, cheatButton, newButton)) {
            b.setMaxWidth(Double.MAX_VALUE);
        }

        turnLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        hintLabel.setWrapText(true);
        hintLabel.setMinHeight(40);

        VBox side = new VBox(10,
                turnLabel, hintLabel, rollButton, endButton,
                new Label("Build with a click:"), modes,
                costCard,
                playersBox,
                new Separator(), new Label("Testing tools"), cheatButton, newButton);
        side.setPadding(new Insets(12));

        ScrollPane scroll = new ScrollPane(side);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setPrefWidth(350);
        scroll.setStyle("-fx-background-color: transparent;");

        message.setWrapText(true);
        message.setStyle("-fx-padding: 6 12 8 12;");

        BorderPane root = new BorderPane();
        root.setCenter(boardPane);
        root.setRight(scroll);
        root.setBottom(message);

        stage.setTitle("Catan");
        stage.setScene(new Scene(root, 1060, 720));
        stage.show();
        refresh();
    }

    // ----- clicks from the board -----

    @Override
    public void vertexClicked(Vertex v) {
        GameState s = engine.state();
        Action a = null;
        if (s.phase == Phase.SETUP_SETTLEMENT) {
            a = new Action.PlaceSetupSettlement(v);
        } else if (s.phase == Phase.MAIN && mode == Mode.SETTLEMENT) {
            a = new Action.BuildSettlement(v);
        } else if (s.phase == Phase.MAIN && mode == Mode.CITY) {
            a = new Action.BuildCity(v);
        }
        if (a == null) {
            say("Not now. " + hint(s.phase), true);
            return;
        }
        submit(a);
    }

    @Override
    public void edgeClicked(Edge e) {
        GameState s = engine.state();
        Action a = null;
        if (s.phase == Phase.SETUP_ROAD) {
            a = new Action.PlaceSetupRoad(e);
        } else if (s.phase == Phase.MAIN && mode == Mode.ROAD) {
            a = new Action.BuildRoad(e);
        }
        if (a == null) {
            say("Not now. " + hint(s.phase), true);
            return;
        }
        submit(a);
    }

    @Override
    public void hexClicked(Hex h) {
        GameState s = engine.state();
        if (s.phase != Phase.MOVE_ROBBER) {
            say("Not now. " + hint(s.phase), true);
            return;
        }

        Set<Integer> victims = new TreeSet<>();
        for (int i = 0; i < 6; i++) {
            Building b = s.buildings.get(new Vertex(h, h.neighbor(i), h.neighbor(i + 1)));
            if (b != null && b.owner() != s.current) victims.add(b.owner());
        }

        Integer victim = null;
        if (victims.size() == 1) {
            victim = victims.iterator().next();
        } else if (victims.size() > 1) {
            List<String> names = new ArrayList<>();
            for (int id : victims) names.add("Player " + (id + 1));
            ChoiceDialog<String> dialog = new ChoiceDialog<>(names.get(0), names);
            dialog.setTitle("Steal");
            dialog.setHeaderText("Steal a card from which player?");
            Optional<String> choice = dialog.showAndWait();
            if (choice.isEmpty()) return;
            victim = Integer.parseInt(choice.get().substring("Player ".length())) - 1;
        }
        submit(new Action.MoveRobber(h, victim));
    }

    // ----- actions -----

    private boolean submit(Action action) {
        Phase before = engine.state().phase;
        Result r = engine.apply(engine.state().current, action);
        if (!r.ok()) {
            say(r.error(), true);
        } else if (before == Phase.SETUP_ROAD && engine.state().phase == Phase.ROLL) {
            say("Setup finished. Player " + (engine.state().current + 1) + ", roll the dice.", false);
        } else {
            say("", false);
        }
        refresh();
        return r.ok();
    }

    private void onRoll() {
        int roller = engine.state().current;
        if (!submit(new Action.RollDice())) return;
        GameState s = engine.state();
        say("Player " + (roller + 1) + " rolled " + s.lastRoll + ".", false);
        if (s.phase == Phase.DISCARD) handleDiscards();
        if (s.phase == Phase.MOVE_ROBBER) {
            say("Player " + (roller + 1) + " rolled a 7. Click a tile to move the robber.", false);
        }
    }

    private void handleDiscards() {
        GameState s = engine.state();
        while (s.phase == Phase.DISCARD) {
            int player = Collections.min(s.discardOwed.keySet());
            int owed = s.discardOwed.get(player);
            Result r = engine.apply(player, new Action.Discard(askDiscard(player, owed)));
            if (!r.ok()) say(r.error(), true);
        }
        refresh();
    }

    private Map<Resource, Integer> askDiscard(int player, int owed) {
        Player p = engine.state().players.get(player);
        Dialog<Map<Resource, Integer>> dialog = new Dialog<>();
        dialog.setTitle("Discard cards");
        dialog.setHeaderText("Player " + (player + 1) + " must discard " + owed + " cards");
        dialog.getDialogPane().getButtonTypes().add(ButtonType.OK);

        Map<Resource, Spinner<Integer>> spinners = new EnumMap<>(Resource.class);
        Label total = new Label("Selected: 0 / " + owed);
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);
        grid.setPadding(new Insets(10));

        int row = 0;
        for (Resource r : Resource.values()) {
            Spinner<Integer> sp = new Spinner<>(0, p.count(r), 0);
            sp.setPrefWidth(90);
            sp.valueProperty().addListener((o, a, b) ->
                    total.setText("Selected: " + sum(spinners) + " / " + owed));
            spinners.put(r, sp);
            grid.add(new Label(r.name().toLowerCase(Locale.ROOT) + " (have " + p.count(r) + ")"), 0, row);
            grid.add(sp, 1, row);
            row++;
        }
        grid.add(total, 0, row, 2, 1);
        dialog.getDialogPane().setContent(grid);

        Button ok = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        ok.addEventFilter(ActionEvent.ACTION, ev -> {
            if (sum(spinners) != owed) {
                total.setText("Select exactly " + owed + " cards (now " + sum(spinners) + ")");
                ev.consume();
            }
        });

        dialog.setResultConverter(bt -> {
            Map<Resource, Integer> out = new EnumMap<>(Resource.class);
            for (var e : spinners.entrySet()) {
                if (e.getValue().getValue() > 0) out.put(e.getKey(), e.getValue().getValue());
            }
            return out;
        });
        return dialog.showAndWait().orElse(Map.of());
    }

    private static int sum(Map<Resource, Spinner<Integer>> spinners) {
        int total = 0;
        for (Spinner<Integer> sp : spinners.values()) total += sp.getValue();
        return total;
    }

    private void newGame() {
        long seed = System.nanoTime();
        engine = new Engine(BoardFactory.create(new Random(seed)), PLAYERS, new Random(seed + 1));
    }

    // ----- display -----

    private void refresh() {
        GameState s = engine.state();
        boardPane.render(s);
        turnLabel.setText("Player " + (s.current + 1) + "'s turn"
                + (s.lastRoll > 0 ? "   (last roll: " + s.lastRoll + ")" : ""));

        boolean setup = s.phase == Phase.SETUP_SETTLEMENT || s.phase == Phase.SETUP_ROAD;
        String prefix = setup
                ? "Setup round " + (s.setupIndex < s.players.size() ? 1 : 2) + " of 2. "
                : "";
        hintLabel.setText(prefix + hint(s.phase));

        rollButton.setDisable(s.phase != Phase.ROLL);
        endButton.setDisable(s.phase != Phase.MAIN);
        costCard.update(s.players.get(s.current));
        playersBox.getChildren().setAll(playerCards(s));
    }

    private List<Node> playerCards(GameState s) {
        List<Node> cards = new ArrayList<>();
        for (Player p : s.players) {
            Label name = new Label("Player " + (p.id + 1) + (p.id == s.current ? "  (playing)" : "")
                    + "   VP: " + points(s, p.id));
            name.setStyle("-fx-font-weight: bold; -fx-text-fill: #212121;");
            Label hand = new Label(handText(p));
            hand.setWrapText(true);
            hand.setStyle("-fx-text-fill: #212121;");

            VBox card = new VBox(3, name, hand);
            card.setPadding(new Insets(6, 8, 6, 10));
            card.setStyle("-fx-border-color: " + hex(BoardPane.playerColor(p.id))
                    + "; -fx-border-width: 0 0 0 6; -fx-background-color: "
                    + (p.id == s.current ? "#E3F2FD" : "#F5F5F5") + ";");
            cards.add(card);
        }
        return cards;
    }

    private ToggleButton modeButton(String text, Mode m, ToggleGroup group) {
        ToggleButton b = new ToggleButton(text);
        b.setUserData(m);
        b.setToggleGroup(group);
        return b;
    }

    private void say(String text, boolean error) {
        message.setText(text);
        message.setStyle("-fx-padding: 6 12 8 12; -fx-text-fill: " + (error ? "#C62828" : "#2E7D32") + ";");
    }

    private static String hint(Phase phase) {
        return switch (phase) {
            case SETUP_SETTLEMENT -> "Click a corner to place your settlement.";
            case SETUP_ROAD -> "Click a side next to your new settlement to place a road.";
            case ROLL -> "Roll the dice.";
            case DISCARD -> "Players with more than 7 cards must discard.";
            case MOVE_ROBBER -> "Click a tile to move the robber.";
            case MAIN -> "Pick Road, Settlement or City, then click the board. End your turn when done.";
            case GAME_OVER -> "Game over.";
        };
    }

    private static int points(GameState s, int player) {
        int pts = 0;
        for (Building b : s.buildings.values()) {
            if (b.owner() == player) pts += (b.type() == Building.Type.CITY) ? 2 : 1;
        }
        return pts;
    }

    private static String handText(Player p) {
        StringBuilder sb = new StringBuilder();
        for (Resource r : Resource.values()) {
            if (sb.length() > 0) sb.append("  ");
            sb.append(r.name().toLowerCase(Locale.ROOT)).append(' ').append(p.count(r));
        }
        return sb.toString();
    }

    private static String hex(Color c) {
        return String.format("#%02X%02X%02X",
                Math.round(c.getRed() * 255), Math.round(c.getGreen() * 255), Math.round(c.getBlue() * 255));
    }
}