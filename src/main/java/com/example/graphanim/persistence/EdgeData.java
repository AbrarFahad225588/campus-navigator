package com.example.graphanim.persistence;

public class EdgeData {
    public String from;
    public String to;
    public double weight;

    // Default constructor (needed for Gson)
    public EdgeData() {}

    public EdgeData(String from, String to, double weight) {
        this.from = from;
        this.to = to;
        this.weight = weight;
    }
}
