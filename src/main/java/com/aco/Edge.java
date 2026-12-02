package com.aco;

public class Edge {
    private static final double MIN_PHEROMONE = 1e-6;

    private final Node nodeA;
    private final Node nodeB;
    private final double distance;
    private double pheromone;

    public Edge(Node nodeA, Node nodeB, double initialPheromone) {
        this.nodeA = nodeA;
        this.nodeB = nodeB;
        this.distance = Math.max(nodeA.distanceTo(nodeB), 1e-6);
        this.pheromone = initialPheromone;
    }

    public Node getNodeA() {
        return nodeA;
    }

    public Node getNodeB() {
        return nodeB;
    }

    public double getDistance() {
        return distance;
    }

    public double getPheromone() {
        return pheromone;
    }

    public void setPheromone(double pheromone) {
        this.pheromone = Math.max(pheromone, MIN_PHEROMONE);
    }

    public void evaporate(double rho) {
        this.pheromone = Math.max(this.pheromone * (1.0 - rho), MIN_PHEROMONE);
    }

    public void addPheromone(double delta) {
        this.pheromone += delta;
    }
}