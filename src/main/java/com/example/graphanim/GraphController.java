package com.example.graphanim;

import javafx.animation.PathTransition;
import javafx.animation.SequentialTransition;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.QuadCurve;
import javafx.util.Duration;

import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class GraphController {

    @FXML private ComboBox<String> startBox, endBox;
    @FXML private Button findPathBtn;
    @FXML private Circle movingDot;   // শুধু Dijkstra path এর জন্য
    @FXML private Pane graphPane;

    // Edges
    @FXML private QuadCurve edgeAB, edgeAC, edgeBD, edgeBE, edgeCF, edgeCD, edgeDG, edgeEH, edgeFH, edgeGI, edgeIJ;

    // Graphs
    private final Map<String, Map<String, Double>> graph = new HashMap<>();
    private final Map<String, QuadCurve> edgeMap = new HashMap<>();
    private final Map<String, List<String>> graph2 = new HashMap<>();

    // Thread synchronization
    private final ExecutorService executorService = Executors.newCachedThreadPool();
    private final Object edgeColorLock = new Object();
    private final Set<String> shortestPathEdges = new HashSet<>();

    @FXML
    public void initialize() {
        // Fill nodes
        List<String> nodes = Arrays.asList("A","B","C","D","E","F","G","H","I","J");
        startBox.getItems().addAll(nodes); //  ata 44 num line
        endBox.getItems().addAll(nodes);
        // input box

        // Weighted graph
        graph.put("A", Map.of("B",4.0,"C",2.0));
        graph.put("B", Map.of("A",4.0,"D",5.0,"E",10.0));
        graph.put("C", Map.of("A",2.0,"F",3.0,"D",4.0));
        graph.put("D", Map.of("B",5.0,"C",4.0,"G",2.0));
        graph.put("E", Map.of("B",10.0,"H",1.0));
        graph.put("F", Map.of("C",3.0,"H",6.0));
        graph.put("G", Map.of("D",2.0,"I",3.0));
        graph.put("H", Map.of("E",1.0,"F",6.0));
        graph.put("I", Map.of("G",3.0,"J",4.0));
        graph.put("J", Map.of("I",4.0));

        // Edge map
        edgeMap.put("A-B", edgeAB); edgeMap.put("B-A", edgeAB);
        edgeMap.put("A-C", edgeAC); edgeMap.put("C-A", edgeAC);
        edgeMap.put("B-D", edgeBD); edgeMap.put("D-B", edgeBD);
        edgeMap.put("B-E", edgeBE); edgeMap.put("E-B", edgeBE);
        edgeMap.put("C-F", edgeCF); edgeMap.put("F-C", edgeCF);
        edgeMap.put("C-D", edgeCD); edgeMap.put("D-C", edgeCD);
        edgeMap.put("D-G", edgeDG); edgeMap.put("G-D", edgeDG);
        edgeMap.put("E-H", edgeEH); edgeMap.put("H-E", edgeEH);
        edgeMap.put("F-H", edgeFH); edgeMap.put("H-F", edgeFH);
        edgeMap.put("G-I", edgeGI); edgeMap.put("I-G", edgeGI);
        edgeMap.put("I-J", edgeIJ); edgeMap.put("J-I", edgeIJ);

        // Unweighted adjacency (DFS paths)
        graph2.put("A", Arrays.asList("B", "C"));
        graph2.put("B", Arrays.asList("A", "D", "E"));
        graph2.put("C", Arrays.asList("A", "D", "F"));
        graph2.put("D", Arrays.asList("B", "C", "G"));
        graph2.put("E", Arrays.asList("B", "H"));
        graph2.put("F", Arrays.asList("C", "H"));
        graph2.put("G", Arrays.asList("D", "I"));
        graph2.put("H", Arrays.asList("E", "F"));   // H–J বাদ
        graph2.put("I", Arrays.asList("G", "J"));
        graph2.put("J", Arrays.asList("I"));

        // Button action
        findPathBtn.setOnAction(e -> {
            String start = startBox.getValue();
            String end = endBox.getValue();
            if (start != null && end != null) {
                findAllPathsSimultaneous(start, end);
            }
        });
    }

    // ---------------------- Dijkstra ----------------------
    private List<String> dijkstra(String start, String end) {
        Map<String, Double> dist = new HashMap<>();
        Map<String, String> prev = new HashMap<>();
        PriorityQueue<String> pq = new PriorityQueue<>(Comparator.comparingDouble(dist::get));

        for (String node : graph.keySet()) {
            dist.put(node, Double.MAX_VALUE);
        }
        dist.put(start, 0.0);
        pq.add(start);

        while (!pq.isEmpty()) {
            String u = pq.poll();
            if (u.equals(end)) break;
            for (Map.Entry<String, Double> entry : graph.get(u).entrySet()) {
                String v = entry.getKey();
                double weight = entry.getValue();
                if (dist.get(u) + weight < dist.get(v)) {
                    dist.put(v, dist.get(u) + weight);
                    prev.put(v, u);
                    pq.add(v);
                }
            }
        }

        List<String> path = new ArrayList<>();
        String u = end;
        while (u != null) {
            path.add(0, u);
            u = prev.get(u);
        }
        return (path.get(0).equals(start)) ? path : new ArrayList<>();
    }

    // ---------------------- DFS All Paths ----------------------
    private void dfs(String node, String end, Set<String> visited,
                     List<String> currentPath, List<List<String>> allPaths) {
        visited.add(node);
        currentPath.add(node);

        if (node.equals(end)) {
            allPaths.add(new ArrayList<>(currentPath));
        } else {
            for (String neighbor : graph2.getOrDefault(node, Collections.emptyList())) {
                if (!visited.contains(neighbor)) {
                    dfs(neighbor, end, visited, currentPath, allPaths);
                }
            }
        }

        currentPath.remove(currentPath.size() - 1);
        visited.remove(node);
    }

    // ---------------------- Reset all edge colors ----------------------
    private void resetAllEdgeColors() {
        Platform.runLater(() -> {
            for (QuadCurve edge : edgeMap.values()) {
                edge.setStroke(Color.BLACK); // Reset to default color
            }
        });
    }

    // ---------------------- Mark shortest path edges ----------------------
    private void markShortestPathEdges(List<String> shortestPath) {
        shortestPathEdges.clear();
        for (int i = 0; i < shortestPath.size() - 1; i++) {
            String u = shortestPath.get(i);
            String v = shortestPath.get(i + 1);
            shortestPathEdges.add(u + "-" + v);
            shortestPathEdges.add(v + "-" + u); // Both directions
        }
    }

    // ---------------------- Set edge color with synchronization ----------------------
    private void setEdgeColor(String edgeKey, Color color, boolean isShortestPath) {
        synchronized (edgeColorLock) {
            QuadCurve edge = edgeMap.get(edgeKey);
            if (edge != null) {
                Platform.runLater(() -> {
                    // If this is a shortest path edge being colored, mark it
                    if (isShortestPath && color == Color.RED) {
                        shortestPathEdges.add(edgeKey);
                        shortestPathEdges.add(edgeKey.split("-")[1] + "-" + edgeKey.split("-")[0]); // Both directions
                        edge.setStroke(Color.RED);
                    } else if (!shortestPathEdges.contains(edgeKey)) {
                        // Only color if it's not already part of shortest path
                        edge.setStroke(color);
                    }
                    // If it's already a shortest path edge, keep it red
                });
            }
        }
    }

    // ---------------------- Animate All Paths Simultaneously ----------------------
    public void findAllPathsSimultaneous(String start, String end) {
        // Reset edge colors first
        resetAllEdgeColors();

        List<List<String>> allPaths = new ArrayList<>();
        dfs(start, end, new HashSet<>(), new ArrayList<>(), allPaths);

        List<String> shortest = dijkstra(start, end);
        // Don't mark shortest path edges here - let animation do it dynamically

        System.out.println("All paths from " + start + " to " + end + ":");

        // CountDownLatch to wait for all animations to start
        CountDownLatch startLatch = new CountDownLatch(allPaths.size());

        for (List<String> path : allPaths) {
            System.out.println(path);

            executorService.submit(() -> {
                try {
                    Color color = path.equals(shortest) ? Color.RED : Color.BLUE;
                    boolean isShortestPath = path.equals(shortest);
                    Platform.runLater(() -> animatePathSimultaneous(path, color, startLatch, isShortestPath));
                } catch (Exception e) {
                    e.printStackTrace();
                    startLatch.countDown();
                }
            });
        }

        // Optional: Wait for all animations to start
        executorService.submit(() -> {
            try {
                startLatch.await(); // Wait for all animations to begin
                System.out.println("All path animations have started.");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }

    // Animate one path with synchronized edge coloring
    private void animatePathSimultaneous(List<String> path, Color color, CountDownLatch startLatch, boolean isShortestPath) {
        SequentialTransition seq = new SequentialTransition();

        // আলাদা dot প্রতিটি path এর জন্য
        Circle dot = new Circle(6, color);
        graphPane.getChildren().add(dot);

        for (int i = 0; i < path.size() - 1; i++) {
            String u = path.get(i);
            String v = path.get(i + 1);
            String edgeKey = u + "-" + v;
            QuadCurve edge = edgeMap.get(edgeKey);

            if (edge != null) {
                PathTransition pt = new PathTransition(Duration.seconds(1.5), edge, dot);

                // Edge coloring happens when animation finishes
                pt.setOnFinished(e -> {
                    setEdgeColor(edgeKey, color, isShortestPath);
                });

                seq.getChildren().add(pt);
            }
        }

        // Remove dot after animation completes
        seq.setOnFinished(e -> {
            graphPane.getChildren().remove(dot);
        });

        startLatch.countDown();
        seq.play();
    }

    // Clean up executor service when controller is destroyed
    public void cleanup() {
        if (executorService != null && !executorService.isShutdown()) {
            executorService.shutdown();
        }
    }
}