package com.example.graphanim.persistence;

public class NodeData {
    public String name;
    public double x;
    public double y;

    // Default constructor (needed for Gson)
    public NodeData() {}

    public NodeData(String name, double x, double y) {
        this.name = name;
        this.x = x;
        this.y = y;
    }
}
