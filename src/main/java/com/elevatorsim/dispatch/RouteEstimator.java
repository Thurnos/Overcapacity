package com.elevatorsim.dispatch;

import com.elevatorsim.core.BuildingConfig;
import com.elevatorsim.core.Direction;
import com.elevatorsim.core.Elevator;
import com.elevatorsim.core.HallCall;
import com.elevatorsim.core.Stops;

/**
 * Estimates how long a car would take to reach a hall call if it were added to
 * the car's current targets, by replaying the car's LOOK route on a copy of its stops.
 *
 * <p>It's an estimate: people who board along the way add destinations that
 * can't be known yet (conventional up/down buttons), so it is optimistic for busy cars.
 */
public final class RouteEstimator {

    /** Estimated seconds until the car opens its doors for the call, and how many stops it makes first. */
    public record Estimate(double etaSec, int stopsBefore) {
    }

    /** Assumed number of people getting on or off at each intermediate stop. */
    private static final int ASSUMED_MOVERS_PER_STOP = 2;

    private RouteEstimator() {
    }

    public static Estimate estimate(Elevator car, HallCall call, BuildingConfig cfg) {
        Stops stops = car.stopsSnapshot();
        stops.addHallCall(call);

        int floor = car.floor();
        Direction dir = car.direction();
        double t = 0;
        switch (car.state()) {
            case DOORS_OPEN -> t += car.dwellRemaining();
            case MOVING -> {
                t += (1 - car.progress()) * cfg.floorTravelSec();
                floor += dir.step;
            }
            case AT_FLOOR -> { }
        }

        int stopsBefore = 0;
        int guard = cfg.floors() * 4;
        while (guard-- > 0) {
            if (stops.shouldStop(floor, dir)) {
                if (floor == call.floor() && servesCallHere(stops, floor, dir, call)) {
                    return new Estimate(t, stopsBefore);
                }
                t += cfg.stopTime(ASSUMED_MOVERS_PER_STOP);
                stopsBefore++;
                clearServedTargets(stops, floor, dir);
            }
            Direction next = stops.nextDirection(floor, dir);
            if (next == Direction.IDLE) break;
            dir = next;
            floor += dir.step;
            t += cfg.floorTravelSec();
        }
        return new Estimate(Double.POSITIVE_INFINITY, stopsBefore);
    }

    private static boolean servesCallHere(Stops stops, int floor, Direction dir, HallCall call) {
        return dir == Direction.IDLE
                || dir == call.direction()
                || !stops.anyAhead(floor, dir); // turnaround point
    }

    private static void clearServedTargets(Stops stops, int floor, Direction dir) {
        stops.removeCarCall(floor);
        if (dir == Direction.IDLE || !stops.anyAhead(floor, dir)) {
            stops.removeHallCall(new HallCall(floor, Direction.UP));
            stops.removeHallCall(new HallCall(floor, Direction.DOWN));
        } else {
            stops.removeHallCall(new HallCall(floor, dir));
        }
    }
}
