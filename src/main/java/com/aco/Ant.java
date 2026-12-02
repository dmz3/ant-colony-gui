package com.aco;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class Ant {
    private Node startNode;
    private Node currentNode;
    private final List<Node> tour = new ArrayList<>();
    private boolean[] visited;
    private double tourLength;

    // Состояние для плавной анимации движения
    private double x;
    private double y;
    private int segmentIndex;
    private double distanceOnSegment;
    private boolean finished;

    public void reset(Node startNode, int totalNodes) {
        this.startNode = startNode;
        this.currentNode = startNode;
        this.tour.clear();
        this.tour.add(startNode);
        this.visited = new boolean[totalNodes];
        this.visited[startNode.getId()] = true;
        this.tourLength = 0.0;

        this.x = startNode.getX();
        this.y = startNode.getY();
        this.segmentIndex = 0;
        this.distanceOnSegment = 0.0;
        this.finished = false;
    }

    public void completeTour(Graph graph, double alpha, double beta, Random random) {
        int n = graph.size();
        for (int step = 1; step < n; step++) {
            Node next = selectNextNode(graph, alpha, beta, random);
            moveTo(next, graph);
        }
        // Замыкаем маршрут возвратом в стартовый узел
        Edge returnEdge = graph.getEdge(currentNode, startNode);
        tourLength += returnEdge.getDistance();
        tour.add(startNode);
        currentNode = startNode;

        // Готовим муравья к старту анимации из начального узла
        this.x = startNode.getX();
        this.y = startNode.getY();
        this.segmentIndex = 0;
        this.distanceOnSegment = 0.0;
        this.finished = false;
    }

    public void advance(double stepPixels, Graph graph) {
        if (finished || tour.size() < 2) {
            finished = true;
            return;
        }

        double remaining = stepPixels;
        while (remaining > 0 && !finished) {
            Node from = tour.get(segmentIndex);
            Node to = tour.get(segmentIndex + 1);
            double segLength = graph.getEdge(from, to).getDistance();

            if (distanceOnSegment + remaining >= segLength) {
                remaining -= (segLength - distanceOnSegment);
                segmentIndex++;
                distanceOnSegment = 0.0;
                x = to.getX();
                y = to.getY();
                if (segmentIndex >= tour.size() - 1) {
                    finished = true;
                }
            } else {
                distanceOnSegment += remaining;
                remaining = 0;
                double t = distanceOnSegment / segLength;
                x = from.getX() + (to.getX() - from.getX()) * t;
                y = from.getY() + (to.getY() - from.getY()) * t;
            }
        }
    }

    public void snapToEnd() {
        if (!tour.isEmpty()) {
            Node end = tour.get(tour.size() - 1);
            this.x = end.getX();
            this.y = end.getY();
            this.segmentIndex = Math.max(0, tour.size() - 1);
            this.distanceOnSegment = 0.0;
        }
        this.finished = true;
    }

    public Node selectNextNode(Graph graph, double alpha, double beta, Random random) {
        List<Node> candidates = new ArrayList<>();
        double[] weights = new double[graph.size()];
        double totalWeight = 0.0;

        for (Node candidate : graph.getNodes()) {
            int id = candidate.getId();
            if (!visited[id]) {
                Edge edge = graph.getEdge(currentNode, candidate);
                double tau = Math.pow(edge.getPheromone(), alpha);
                double eta = Math.pow(1.0 / edge.getDistance(), beta);
                double desirability = tau * eta;

                candidates.add(candidate);
                weights[id] = desirability;
                totalWeight += desirability;
            }
        }

        if (totalWeight <= 0.0 || Double.isNaN(totalWeight)) {
            return candidates.get(random.nextInt(candidates.size()));
        }

        double r = random.nextDouble();
        double cumulativeProbability = 0.0;
        for (Node candidate : candidates) {
            double probability = weights[candidate.getId()] / totalWeight;
            cumulativeProbability += probability;
            if (cumulativeProbability >= r) {
                return candidate;
            }
        }
        return candidates.get(candidates.size() - 1);
    }

    public void moveTo(Node nextNode, Graph graph) {
        Edge edge = graph.getEdge(currentNode, nextNode);
        tourLength += edge.getDistance();
        currentNode = nextNode;
        visited[nextNode.getId()] = true;
        tour.add(nextNode);
    }

    public List<Node> getTour() {
        return Collections.unmodifiableList(tour);
    }

    public double getTourLength() {
        return tourLength;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public int getSegmentIndex() {
        return segmentIndex;
    }

    public boolean isFinished() {
        return finished;
    }
}