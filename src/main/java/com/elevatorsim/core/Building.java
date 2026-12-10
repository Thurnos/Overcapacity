package com.elevatorsim.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The building: its cars, the people waiting on each floor, and which car serves which hall call. */
public final class Building {
    private final BuildingConfig config;
    /** Optional game rules; defaults preserve the original benchmark behavior. */
    public interface Rules {
        default boolean canBoard(Elevator car, Passenger p) { return true; }
        default double extraDwell(Elevator car, Passenger p) { return 0; }
        default boolean eligible(Elevator car, HallCall call) { return true; }
    }
    private Rules rules = new Rules() {};
    public void rules(Rules rules) { this.rules = java.util.Objects.requireNonNull(rules); }
    boolean canBoard(Elevator e, Passenger p) { return rules.canBoard(e,p); }
    double extraDwell(Elevator e, Passenger p) { return rules.extraDwell(e,p); }
    public boolean eligible(Elevator e, HallCall call) { return rules.eligible(e,call); }
    public List<Passenger> waitingPassengers(HallCall call) { return List.copyOf(queue(call)); }
    public Elevator addCar() { Elevator e = new Elevator(elevators.size(), config.capacity(), 0); elevators.add(e); return e; }
    public void removePassenger(Passenger p) { HallCall call = new HallCall(p.origin(),p.direction()); queue(call).remove(p); if (!hasWaiting(call.floor(),call.direction())) unassign(call); }
    public void step(Elevator car,double dt,double now,BuildingConfig physics) { car.tick(dt,now,this,physics); }
    private final List<Elevator> elevators = new ArrayList<>();
    private final Map<HallCall, Deque<Passenger>> waiting = new HashMap<>();
    /** Active hall calls, in the order they were pressed. Value = assigned car, or null if unassigned. */
    private final Map<HallCall, Elevator> activeCalls = new LinkedHashMap<>();

    public Building(BuildingConfig config) {
        this.config = config;
        for (int i = 0; i < config.elevators(); i++) {
            elevators.add(new Elevator(i, config.capacity(), BuildingConfig.LOBBY));
        }
    }

    public BuildingConfig config() { return config; }
    public List<Elevator> elevators() { return Collections.unmodifiableList(elevators); }

    /** Active hall calls and the car each is assigned to (null = not yet assigned). */
    public Map<HallCall, Elevator> activeCalls() { return Collections.unmodifiableMap(activeCalls); }

    public List<HallCall> unassignedCalls() {
        List<HallCall> result = new ArrayList<>();
        activeCalls.forEach((call, car) -> { if (car == null) result.add(call); });
        return result;
    }

    public boolean hasWaiting(int floor, Direction dir) {
        Deque<Passenger> q = waiting.get(new HallCall(floor, dir));
        return q != null && !q.isEmpty();
    }

    public int waitingCount(HallCall call) {
        Deque<Passenger> q = waiting.get(call);
        return q == null ? 0 : q.size();
    }

    /** Arrival time of the person who has waited longest at this hall call, or NaN. */
    public double oldestWaitingSince(HallCall call) {
        Deque<Passenger> q = waiting.get(call);
        return q == null || q.isEmpty() ? Double.NaN : q.peekFirst().arrivalTime();
    }

    /** Assign (or reassign) a hall call to a car. */
    public void assign(HallCall call, Elevator car) {
        if (!activeCalls.containsKey(call)) return;
        Elevator previous = activeCalls.get(call);
        if (previous == car) return;
        if (previous != null) previous.stops().removeHallCall(call);
        activeCalls.put(call, car);
        car.stops().addHallCall(call);
    }

    public boolean isQuiet() {
        if (!activeCalls.isEmpty()) return false;
        for (Elevator e : elevators) if (e.load() > 0) return false;
        return true;
    }

    // ---- used by the simulation and cars ------------------------------------------------

    public void addPassenger(Passenger p) {
        HallCall call = new HallCall(p.origin(), p.direction());
        waiting.computeIfAbsent(call, c -> new ArrayDeque<>()).addLast(p);
        activeCalls.putIfAbsent(call, null);
    }

    Deque<Passenger> queue(HallCall call) {
        return waiting.computeIfAbsent(call, c -> new ArrayDeque<>());
    }

    public void unassign(HallCall call) {
        if (!activeCalls.containsKey(call)) return;
        Elevator previous = activeCalls.put(call, null);
        if (previous != null) previous.stops().removeHallCall(call);
        if (!hasWaiting(call.floor(), call.direction())) activeCalls.remove(call);
    }

    /** A car stopped and boarded people for this call. Clear it, or re-dispatch if people were left behind. */
    void onCallServed(HallCall call) {
        if (!activeCalls.containsKey(call)) return;
        Elevator assigned = activeCalls.get(call);
        if (assigned != null) assigned.stops().removeHallCall(call);
        if (hasWaiting(call.floor(), call.direction())) {
            activeCalls.put(call, null); // car was full: someone else must come
        } else {
            activeCalls.remove(call);
        }
    }
}
