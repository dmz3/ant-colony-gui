package com.aco;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class Graph {
    private final List<Node> nodes;
    private final Edge[][] adjacencyMatrix;
    private final List<Edge> uniqueEdges;

    public Graph(List<Node> nodes, double initialPheromone) {
        this.nodes = new ArrayList<>(nodes);
        int n = nodes.size();
        this.adjacencyMatrix = new Edge[n][n];
        this.uniqueEdges = new ArrayList<>();

        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                Edge edge = new Edge(nodes.get(i), nodes.get(j), initialPheromone);
                adjacencyMatrix[i][j] = edge;
                adjacencyMatrix[j][i] = edge;
                uniqueEdges.add(edge);
            }
        }
    }

    public static Graph createRandom(int nodeCount, double width, double height,
            double padding, double initialPheromone, Random random) {
        List<Node> nodes = new ArrayList<>();
        double minDistance = Math.min(width, height) / Math.sqrt(nodeCount) * 0.45;

        for (int i = 0; i < nodeCount; i++) {
            double x = 0, y = 0;
            boolean valid = false;

            for (int attempt = 0; attempt < 200; attempt++) {
                x = padding + random.nextDouble() * (width - 2 * padding);
                y = padding + random.nextDouble() * (height - 2 * padding);
                valid = true;
                for (Node existing : nodes) {
                    if (Math.hypot(existing.getX() - x, existing.getY() - y) < minDistance) {
                        valid = false;
                        break;
                    }
                }
                if (valid)
                    break;
            }
            nodes.add(new Node(i, x, y));
        }
        return new Graph(nodes, initialPheromone);
    }

    public List<Node> getNodes() {
        return Collections.unmodifiableList(nodes);
    }

    public List<Edge> getUniqueEdges() {
        return Collections.unmodifiableList(uniqueEdges);
    }

    public Edge getEdge(int fromId, int toId) {
        return adjacencyMatrix[fromId][toId];
    }

    public Edge getEdge(Node from, Node to) {
        return adjacencyMatrix[from.getId()][to.getId()];
    }

    public int size() {
        return nodes.size();
    }

    public void resetPheromones(double initialPheromone) {
        for (Edge edge : uniqueEdges) {
            edge.setPheromone(initialPheromone);
        }
    }
}