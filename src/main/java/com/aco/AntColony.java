package com.aco;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class AntColony {
    private static final double ALPHA = 1.5;
    private static final double BETA = 2.0;
    private static final double RHO = 0.5;
    private static final double Q = 100.0;
    private static final double INITIAL_PHEROMONE = 0.1;

    private Graph graph;
    private final List<Ant> ants = new ArrayList<>();
    private final Random random = new Random();

    private int iteration = 0;
    private boolean iterationInProgress = false;
    private List<Node> bestTour = new ArrayList<>();
    private double bestTourLength = Double.POSITIVE_INFINITY;
    private double lastAverageLength = 0.0;

    public AntColony(Graph graph, int antCount) {
        this.graph = graph;
        initAnts(antCount);
        reset();
    }

    private void initAnts(int antCount) {
        ants.clear();
        for (int i = 0; i < antCount; i++) {
            ants.add(new Ant());
        }
    }

    public void setGraph(Graph graph, int antCount) {
        this.graph = graph;
        initAnts(antCount);
        reset();
    }

    public void reset() {
        graph.resetPheromones(INITIAL_PHEROMONE);
        iteration = 0;
        iterationInProgress = false;
        bestTour.clear();
        bestTourLength = Double.POSITIVE_INFINITY;
        lastAverageLength = 0.0;

        List<Node> nodes = graph.getNodes();
        int n = nodes.size();
        for (int i = 0; i < ants.size(); i++) {
            ants.get(i).reset(nodes.get(i % n), n);
        }
    }

    public void beginIteration() {
        List<Node> nodes = graph.getNodes();
        int n = nodes.size();
        for (int i = 0; i < ants.size(); i++) {
            Ant ant = ants.get(i);
            Node startNode = nodes.get(i % n);
            ant.reset(startNode, n);
            ant.completeTour(graph, ALPHA, BETA, random);
        }
        iterationInProgress = true;
    }

    /**
     * Двигает всех муравьев вперед на stepPixels.
     * Возвращает true, если все муравьи завершили текущий цикл.
     */
    public boolean updateAnimation(double stepPixels) {
        if (!iterationInProgress) {
            beginIteration();
        }

        boolean allFinished = true;
        for (Ant ant : ants) {
            ant.advance(stepPixels, graph);
            if (!ant.isFinished()) {
                allFinished = false;
            }
        }

        if (allFinished) {
            finishIteration();
            return true;
        }
        return false;
    }

    public void finishIteration() {
        if (!iterationInProgress) {
            return;
        }

        double sumLengths = 0.0;
        for (Ant ant : ants) {
            ant.snapToEnd();
            double length = ant.getTourLength();
            sumLengths += length;

            if (length < bestTourLength) {
                bestTourLength = length;
                bestTour = new ArrayList<>(ant.getTour());
            }
        }

        // Испарение феромона на всех ребрах
        for (Edge edge : graph.getUniqueEdges()) {
            edge.evaporate(RHO);
        }

        // Нанесение нового феромона
        for (Ant ant : ants) {
            double length = ant.getTourLength();
            double delta = Q / length;
            List<Node> tour = ant.getTour();
            for (int i = 0; i < tour.size() - 1; i++) {
                Edge edge = graph.getEdge(tour.get(i), tour.get(i + 1));
                edge.addPheromone(delta);
            }
        }

        iteration++;
        iterationInProgress = false;
        lastAverageLength = sumLengths / ants.size();
    }

    /** Мгновенное выполнение одного полного цикла (для быстрой перемотки). */
    public void runIteration() {
        if (!iterationInProgress) {
            beginIteration();
        }
        finishIteration();
    }

    public Graph getGraph() { return graph; }
    public List<Ant> getAnts() { return Collections.unmodifiableList(ants); }
    public int getIteration() { return iteration; }
    public boolean isIterationInProgress() { return iterationInProgress; }
    public List<Node> getBestTour() { return Collections.unmodifiableList(bestTour); }
    public double getBestTourLength() { return bestTourLength; }
    public double getLastAverageLength() { return lastAverageLength; }
    public double getInitialPheromone() { return INITIAL_PHEROMONE; }
}