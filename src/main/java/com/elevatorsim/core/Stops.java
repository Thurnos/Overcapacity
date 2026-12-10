package com.elevatorsim.core;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;

/**
 * The targets a car has to visit: car calls (destinations of riders) and
 * hall calls assigned to it by the dispatcher. Also holds the LOOK rules,
 * so the real car and the dispatcher's route estimator behave the same way.
 */
public final class Stops {
    private final TreeSet<Integer> carCalls = new TreeSet<>();
    private final Set<HallCall> hallCalls = new HashSet<>();

    public Stops copy() {
        Stops s = new Stops();
        s.carCalls.addAll(carCalls);
        s.hallCalls.addAll(hallCalls);
        return s;
    }

    public void addCarCall(int floor) { carCalls.add(floor); }
    public void removeCarCall(int floor) { carCalls.remove(floor); }
    public void addHallCall(HallCall call) { hallCalls.add(call); }
    public void removeHallCall(HallCall call) { hallCalls.remove(call); }

    public Set<Integer> carCalls() { return Collections.unmodifiableSet(carCalls); }
    public Set<HallCall> hallCalls() { return Collections.unmodifiableSet(hallCalls); }

    public boolean isEmpty() {
        return carCalls.isEmpty() && hallCalls.isEmpty();
    }

    public boolean hasHallCall(int floor, Direction dir) {
        return hallCalls.contains(new HallCall(floor, dir));
    }

    /** Is there any target at this floor? */
    public boolean anyAt(int floor) {
        return carCalls.contains(floor) || hasHallCall(floor, Direction.UP) || hasHallCall(floor, Direction.DOWN);
    }

    /** Is there any target strictly beyond {@code floor} in direction {@code dir}? */
    public boolean anyAhead(int floor, Direction dir) {
        if (dir == Direction.IDLE) return false;
        if (dir == Direction.UP ? carCalls.higher(floor) != null : carCalls.lower(floor) != null) {
            return true;
        }
        for (HallCall c : hallCalls) {
            if ((c.floor() - floor) * dir.step > 0) return true;
        }
        return false;
    }

    /**
     * LOOK stopping rule for a car at {@code floor} travelling {@code dir}:
     * stop for riders getting off, for hall calls in the same direction, and
     * for opposite-direction hall calls only at the turnaround point.
     */
    public boolean shouldStop(int floor, Direction dir) {
        if (carCalls.contains(floor)) return true;
        if (dir == Direction.IDLE) return anyAt(floor);
        if (hasHallCall(floor, dir)) return true;
        return hasHallCall(floor, dir.opposite()) && !anyAhead(floor, dir);
    }

    /** LOOK direction choice: keep going while targets lie ahead, otherwise reverse. */
    public Direction nextDirection(int floor, Direction current) {
        if (current != Direction.IDLE) {
            if (anyAhead(floor, current)) return current;
            if (anyAhead(floor, current.opposite())) return current.opposite();
            return Direction.IDLE;
        }
        Integer nearest = nearestTarget(floor);
        return nearest == null ? Direction.IDLE : Direction.between(floor, nearest);
    }

    private Integer nearestTarget(int floor) {
        Integer best = null;
        for (int f : carCalls) best = closer(floor, best, f);
        for (HallCall c : hallCalls) best = closer(floor, best, c.floor());
        return best;
    }

    private static Integer closer(int from, Integer best, int candidate) {
        if (best == null || Math.abs(candidate - from) < Math.abs(best - from)) return candidate;
        return best;
    }
}
