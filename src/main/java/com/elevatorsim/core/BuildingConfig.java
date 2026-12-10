package com.elevatorsim.core;

/**
 * Physical parameters of the building and its cars.
 * Floors are numbered 0 (lobby) to floors - 1.
 *
 * @param floors          number of floors including the lobby
 * @param elevators       number of cars
 * @param capacity        max passengers per car
 * @param floorTravelSec  seconds to travel one floor at cruising speed
 * @param doorCycleSec    seconds to open and close the doors once
 * @param perPassengerSec seconds each boarding or alighting passenger adds
 * @param stopOverheadSec extra seconds a stop costs for slowing down and speeding up
 */
public record BuildingConfig(
        int floors,
        int elevators,
        int capacity,
        double floorTravelSec,
        double doorCycleSec,
        double perPassengerSec,
        double stopOverheadSec) {

    public static final int LOBBY = 0;

    public BuildingConfig {
        if (floors < 2) throw new IllegalArgumentException("need at least 2 floors");
        if (elevators < 1) throw new IllegalArgumentException("need at least 1 elevator");
        if (capacity < 1) throw new IllegalArgumentException("capacity must be positive");
    }

    /** A 20-floor office tower with 4 cars of 12 people. */
    public static BuildingConfig defaults() {
        return new BuildingConfig(20, 4, 12, 1.5, 5.0, 1.0, 2.0);
    }

    /** Total time a stop takes when {@code movers} people get on or off. */
    public double stopTime(int movers) {
        return doorCycleSec + stopOverheadSec + perPassengerSec * movers;
    }

    public int topFloor() {
        return floors - 1;
    }

    public BuildingConfig withFloors(int f) {
        return new BuildingConfig(f, elevators, capacity, floorTravelSec, doorCycleSec, perPassengerSec, stopOverheadSec);
    }

    public BuildingConfig withElevators(int e) {
        return new BuildingConfig(floors, e, capacity, floorTravelSec, doorCycleSec, perPassengerSec, stopOverheadSec);
    }

    public BuildingConfig withCapacity(int c) {
        return new BuildingConfig(floors, elevators, c, floorTravelSec, doorCycleSec, perPassengerSec, stopOverheadSec);
    }
}
