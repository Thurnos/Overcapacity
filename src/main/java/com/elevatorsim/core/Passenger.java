package com.elevatorsim.core;

/** A person travelling from an origin floor to a destination floor. */
public final class Passenger {
    private final int id;
    private final int origin;
    private final int destination;
    private final double arrivalTime;

    private double boardTime = Double.NaN;
    private double exitTime = Double.NaN;

    public Passenger(int id, int origin, int destination, double arrivalTime) {
        if (origin == destination) {
            throw new IllegalArgumentException("origin and destination must differ");
        }
        this.id = id;
        this.origin = origin;
        this.destination = destination;
        this.arrivalTime = arrivalTime;
    }

    /** Fresh copy with no recorded times, so every dispatcher gets identical traffic. */
    public Passenger fresh() {
        return new Passenger(id, origin, destination, arrivalTime);
    }

    public int id() { return id; }
    public int origin() { return origin; }
    public int destination() { return destination; }
    public double arrivalTime() { return arrivalTime; }
    public double boardTime() { return boardTime; }
    public double exitTime() { return exitTime; }

    public Direction direction() {
        return Direction.between(origin, destination);
    }

    void markBoarded(double time) { this.boardTime = time; }
    void markExited(double time) { this.exitTime = time; }

    public boolean hasBoarded() { return !Double.isNaN(boardTime); }
    public boolean isDelivered() { return !Double.isNaN(exitTime); }

    /** Seconds from pressing the hall button until boarding. */
    public double waitTime() { return boardTime - arrivalTime; }

    /** Seconds from pressing the hall button until arriving at the destination. */
    public double journeyTime() { return exitTime - arrivalTime; }
}
