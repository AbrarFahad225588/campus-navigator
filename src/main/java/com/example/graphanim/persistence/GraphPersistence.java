package com.example.graphanim.persistence;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

public class GraphPersistence {
    private static final String FILE_NAME = "graph_data.json";
    private static final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    // Save
    public static void saveGraph(GraphData data) {
        try (FileWriter writer = new FileWriter(FILE_NAME)) {
            gson.toJson(data, writer);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // Load
    public static GraphData loadGraph() {
        try (FileReader reader = new FileReader(FILE_NAME)) {
            return gson.fromJson(reader, GraphData.class);
        } catch (IOException e) {
            e.printStackTrace();
            return new GraphData();
        }
    }
}
