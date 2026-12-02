package com.aco;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;

import java.util.List;
import java.util.Random;

public class Main extends Application {
    private static final double CANVAS_WIDTH = 780;
    private static final double CANVAS_HEIGHT = 600;
    private static final double ANT_SIZE = 9.0;

    private final Random random = new Random();
    private AntColony colony;
    private Canvas canvas;
    private AnimationTimer timer;

    private boolean running = false;
    private boolean stopAfterCurrentCycle = false;
    private long lastFrameNanos = 0;
    private double antSpeed = 260.0; // пикселей в секунду

    private Label iterationLabel;
    private Label bestLengthLabel;
    private Label avgLengthLabel;
    private Button startStopBtn;
    private CheckBox showBestRouteCheck;
    private CheckBox showWeightsCheck;
    private Spinner<Integer> nodeCountSpinner;

    @Override
    public void start(Stage stage) {
        Graph initialGraph = Graph.createRandom(10, CANVAS_WIDTH, CANVAS_HEIGHT, 60, 0.1, random);
        colony = new AntColony(initialGraph, 20);

        canvas = new Canvas(CANVAS_WIDTH, CANVAS_HEIGHT);
        StackPane canvasHolder = new StackPane(canvas);
        canvasHolder.setStyle("-fx-background-color: #f8f9fa; -fx-border-color: #cbd5e1;");

        VBox controlPanel = createControlPanel();

        BorderPane root = new BorderPane();
        root.setCenter(canvasHolder);
        root.setRight(controlPanel);

        timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (lastFrameNanos == 0) {
                    lastFrameNanos = now;
                    return;
                }
                double dt = Math.min((now - lastFrameNanos) / 1_000_000_000.0, 0.05);
                lastFrameNanos = now;

                boolean cycleFinished = colony.updateAnimation(antSpeed * dt);
                if (cycleFinished) {
                    updateStats();
                    if (stopAfterCurrentCycle) {
                        stopSimulation();
                    }
                }
                draw();
            }
        };

        updateStats();
        draw();

        Scene scene = new Scene(root, CANVAS_WIDTH + 280, CANVAS_HEIGHT + 4);
        stage.setTitle("Алгоритм муравьиной колонии (Ant System — TSP)");
        stage.setScene(scene);
        stage.setResizable(false);
        stage.show();
    }

    private VBox createControlPanel() {
        VBox panel = new VBox(12);
        panel.setPadding(new Insets(16));
        panel.setPrefWidth(280);
        panel.setStyle("-fx-background-color: #ffffff; -fx-border-color: #cbd5e1; -fx-border-width: 0 0 0 1;");

        Label title = new Label("Управление симуляцией");
        title.setFont(Font.font("System", FontWeight.BOLD, 16));

        startStopBtn = new Button("Старт");
        startStopBtn.setMaxWidth(Double.MAX_VALUE);
        startStopBtn.setOnAction(e -> toggleSimulation());

        Button oneCycleBtn = new Button("1 цикл");
        oneCycleBtn.setMaxWidth(Double.MAX_VALUE);
        oneCycleBtn.setOnAction(e -> {
            stopAfterCurrentCycle = true;
            startSimulation();
        });

        Button fastBtn = new Button("+50 циклов");
        fastBtn.setMaxWidth(Double.MAX_VALUE);
        fastBtn.setOnAction(e -> {
            stopSimulation();
            for (int i = 0; i < 50; i++) {
                colony.runIteration();
            }
            updateStats();
            draw();
        });

        HBox stepBox = new HBox(8, oneCycleBtn, fastBtn);
        HBox.setHgrow(oneCycleBtn, Priority.ALWAYS);
        HBox.setHgrow(fastBtn, Priority.ALWAYS);

        Button resetBtn = new Button("Сбросить феромоны");
        resetBtn.setMaxWidth(Double.MAX_VALUE);
        resetBtn.setOnAction(e -> {
            stopSimulation();
            colony.reset();
            updateStats();
            draw();
        });

        Label speedLbl = new Label("Скорость муравьев:");
        Slider speedSlider = new Slider(80, 900, antSpeed);
        speedSlider.valueProperty().addListener((obs, o, n) -> antSpeed = n.doubleValue());

        nodeCountSpinner = new Spinner<>(6, 20, 10);
        nodeCountSpinner.setMaxWidth(Double.MAX_VALUE);

        Button newGraphBtn = new Button("Новый граф");
        newGraphBtn.setMaxWidth(Double.MAX_VALUE);
        newGraphBtn.setOnAction(e -> {
            stopSimulation();
            int count = nodeCountSpinner.getValue();
            Graph g = Graph.createRandom(count, CANVAS_WIDTH, CANVAS_HEIGHT, 60,
                    colony.getInitialPheromone(), random);
            colony.setGraph(g, count * 2);
            updateStats();
            draw();
        });

        showBestRouteCheck = new CheckBox("Лучший найденный путь");
        showBestRouteCheck.setSelected(true);
        showBestRouteCheck.setOnAction(e -> draw());

        showWeightsCheck = new CheckBox("Показать длины ребер");
        showWeightsCheck.setSelected(false);
        showWeightsCheck.setOnAction(e -> draw());

        Label statsTitle = new Label("Статистика");
        statsTitle.setFont(Font.font("System", FontWeight.BOLD, 14));

        iterationLabel = new Label();
        bestLengthLabel = new Label();
        avgLengthLabel = new Label();

        panel.getChildren().addAll(
                title,
                startStopBtn,
                stepBox,
                resetBtn,
                new Separator(),
                speedLbl,
                speedSlider,
                new Separator(),
                new Label("Количество узлов (городов):"),
                nodeCountSpinner,
                newGraphBtn,
                new Separator(),
                showBestRouteCheck,
                showWeightsCheck,
                new Separator(),
                statsTitle,
                iterationLabel,
                bestLengthLabel,
                avgLengthLabel
        );
        return panel;
    }

    private void toggleSimulation() {
        if (running) {
            stopSimulation();
        } else {
            stopAfterCurrentCycle = false;
            startSimulation();
        }
    }

    private void startSimulation() {
        running = true;
        lastFrameNanos = 0;
        startStopBtn.setText("Пауза");
        timer.start();
    }

    private void stopSimulation() {
        running = false;
        stopAfterCurrentCycle = false;
        startStopBtn.setText("Старт");
        timer.stop();
    }

    private void updateStats() {
        iterationLabel.setText("Завершено циклов: " + colony.getIteration());
        String bestText = Double.isInfinite(colony.getBestTourLength())
                ? "—"
                : String.format("%.1f", colony.getBestTourLength());
        bestLengthLabel.setText("Лучшая длина: " + bestText);
        avgLengthLabel.setText(String.format("Средняя в цикле: %.1f", colony.getLastAverageLength()));
    }

    private void draw() {
        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.setFill(Color.web("#f8f9fa"));
        gc.fillRect(0, 0, CANVAS_WIDTH, CANVAS_HEIGHT);

        Graph graph = colony.getGraph();
        List<Edge> edges = graph.getUniqueEdges();

        double maxPheromone = 0.0;
        for (Edge e : edges) {
            if (e.getPheromone() > maxPheromone) {
                maxPheromone = e.getPheromone();
            }
        }

        // 1. Все дороги и интенсивность феромонов
        for (Edge e : edges) {
            Node a = e.getNodeA();
            Node b = e.getNodeB();

            gc.setStroke(Color.rgb(203, 213, 225, 0.55));
            gc.setLineWidth(1.0);
            gc.strokeLine(a.getX(), a.getY(), b.getX(), b.getY());

            if (colony.getIteration() > 0 && maxPheromone > 0) {
                double ratio = e.getPheromone() / maxPheromone;
                if (ratio > 0.05) {
                    gc.setStroke(Color.rgb(37, 99, 235, Math.min(0.85, ratio)));
                    gc.setLineWidth(1.0 + 7.0 * ratio);
                    gc.strokeLine(a.getX(), a.getY(), b.getX(), b.getY());
                }
            }

            if (showWeightsCheck.isSelected()) {
                double mx = (a.getX() + b.getX()) / 2.0;
                double my = (a.getY() + b.getY()) / 2.0;
                gc.setFill(Color.web("#64748b"));
                gc.setFont(Font.font("System", 10));
                gc.fillText(String.format("%.0f", e.getDistance()), mx, my);
            }
        }

        // 2. Лучший найденный замкнутый маршрут
        List<Node> bestTour = colony.getBestTour();
        if (showBestRouteCheck.isSelected() && bestTour.size() > 1) {
            gc.setStroke(Color.web("#16a34a"));
            gc.setLineWidth(2.5);
            for (int i = 0; i < bestTour.size() - 1; i++) {
                Node from = bestTour.get(i);
                Node to = bestTour.get(i + 1);
                gc.strokeLine(from.getX(), from.getY(), to.getX(), to.getY());
            }
        }

        // 3. Узлы графа (города)
        double r = 14;
        gc.setFont(Font.font("System", FontWeight.BOLD, 12));
        for (Node node : graph.getNodes()) {
            gc.setFill(Color.WHITE);
            gc.fillOval(node.getX() - r, node.getY() - r, 2 * r, 2 * r);

            gc.setStroke(Color.web("#0f172a"));
            gc.setLineWidth(2.0);
            gc.strokeOval(node.getX() - r, node.getY() - r, 2 * r, 2 * r);

            String label = String.valueOf(node.getId() + 1);
            gc.setFill(Color.web("#0f172a"));
            double textOffset = label.length() > 1 ? 7 : 4;
            gc.fillText(label, node.getX() - textOffset, node.getY() + 4);
        }

        // 4. Муравьи-квадратики, ползущие между городами
        double half = ANT_SIZE / 2.0;
        for (Ant ant : colony.getAnts()) {
            double ax = ant.getX() - half;
            double ay = ant.getY() - half;

            // Активные муравьи ярко-оранжевые, дошедшие до финиша цикла — приглушенные
            if (colony.isIterationInProgress() && ant.isFinished()) {
                gc.setFill(Color.rgb(249, 115, 22, 0.35));
                gc.setStroke(Color.rgb(124, 45, 18, 0.45));
            } else {
                gc.setFill(Color.web("#f97316"));
                gc.setStroke(Color.web("#7c2d12"));
            }
            gc.setLineWidth(1.5);
            gc.fillRect(ax, ay, ANT_SIZE, ANT_SIZE);
            gc.strokeRect(ax, ay, ANT_SIZE, ANT_SIZE);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}