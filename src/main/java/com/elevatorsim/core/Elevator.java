package com.elevatorsim.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;

/**
 * One elevator car. Moves floor by floor following the LOOK rules in {@link Stops}.
 *
 * <p>States:
 * <ul>
 *   <li>AT_FLOOR – stationary at {@link #floor()}, deciding what to do next</li>
 *   <li>MOVING – travelling from {@link #floor()} towards the next floor in {@link #direction()}</li>
 *   <li>DOORS_OPEN – stopped, people getting on and off</li>
 * </ul>
 */
public final class Elevator {
    public enum State { AT_FLOOR, MOVING, DOORS_OPEN }

    private final int id;
    private final int capacity;

    private int floor;
    private double progress; // 0..1 of the way from floor to floor + direction.step
    private Direction direction = Direction.IDLE;
    private State state = State.AT_FLOOR;
    private double dwellRemaining;

    private final List<Passenger> riders = new ArrayList<>();
    private final Stops stops = new Stops();
    private Integer parkingFloor;

    private boolean express, held;
    private double extraDwell;
    public void setExpress(boolean v) { express=v; }
    public void setHeld(boolean v) { held=v; }
    public void requestFloor(int floor) { stops.addCarCall(floor); }
    private Stops activeRoute() {
        if (!express || riders.isEmpty()) return stops;
        Stops route = new Stops();
        for (Passenger p:riders) route.addCarCall(p.destination());
        return route;
    }
    private int stopCount;
    private double distanceTravelled;

    public Elevator(int id, int capacity, int startFloor) {
        this.id = id;
        this.capacity = capacity;
        this.floor = startFloor;
    }

    // ---- read-only view for dispatchers -------------------------------------------------

    public int id() { return id; }
    public int capacity() { return capacity; }
    public int floor() { return floor; }
    public double progress() { return progress; }
    public Direction direction() { return direction; }
    public State state() { return state; }
    public double dwellRemaining() { return dwellRemaining; }
    public int load() { return riders.size(); }
    public boolean isFull() { return riders.size() >= capacity; }
    public List<Passenger> riders() { return Collections.unmodifiableList(riders); }
    public Integer parkingFloor() { return parkingFloor; }
    public int stopCount() { return stopCount; }
    public double distanceTravelled() { return distanceTravelled; }

    /** Copy of the car's targets, safe to modify (used for route estimates). */
    public Stops stopsSnapshot() { return stops.copy(); }

    /** True if the car has nothing to do (no riders, no assigned calls). */
    public boolean isIdle() {
        return state == State.AT_FLOOR && stops.isEmpty() && riders.isEmpty();
    }

    /** Continuous position in floors, e.g. 4.5 = halfway between floors 4 and 5. */
    public double position() {
        return floor + direction.step * progress;
    }

    /** Where to wait when idle; null = stay wherever the car ends up. */
    public void setParkingFloor(Integer parkingFloor) {
        this.parkingFloor = parkingFloor;
    }

    Stops stops() { return stops; }

    // ---- simulation step ----------------------------------------------------------------

    void tick(double dt, double now, Building building, BuildingConfig cfg) {
        double remaining = dt;
        int decisions = 0;
        while (remaining > 1e-9 && decisions < 8) {
            switch (state) {
                case DOORS_OPEN -> {
                    if (held) {
                        // A held car remains stationary and can accept new riders in its departure direction.
                        if (!express || riders.isEmpty()) {
                            Direction d = departureDirection(building);
                            if (d != Direction.IDLE && building.hasWaiting(floor,d)) board(new HallCall(floor,d),now,building);
                        }
                        return;
                    }
                    double used = Math.min(remaining, dwellRemaining);
                    dwellRemaining -= used;
                    remaining -= used;
                    if (dwellRemaining <= 1e-9) state = State.AT_FLOOR;
                }
                case MOVING -> {
                    double needed = (1 - progress) * cfg.floorTravelSec();
                    if (remaining < needed) {
                        progress += remaining / cfg.floorTravelSec();
                        remaining = 0;
                    } else {
                        remaining -= needed;
                        floor += direction.step;
                        progress = 0;
                        distanceTravelled += 1;
                        state = State.AT_FLOOR;
                    }
                }
                case AT_FLOOR -> {
                    decisions++;
                    if (!decide(now + (dt - remaining), building, cfg)) return; // staying put
                }
            }
        }
    }

    /** Decide what to do at the current floor. Returns false if the car stays idle. */
    private boolean decide(double now, Building building, BuildingConfig cfg) {
        if (activeRoute().shouldStop(floor, direction) && serveStop(now, building, cfg)) {
            return true;
        }
        if (held) { state=State.DOORS_OPEN; dwellRemaining=.1; return true; }
        Direction next = activeRoute().nextDirection(floor, direction);
        if (next == Direction.IDLE && stops.isEmpty() && parkingFloor != null && parkingFloor != floor) {
            next = Direction.between(floor, parkingFloor);
        }
        direction = next;
        if (next == Direction.IDLE) {
            return false;
        }
        state = State.MOVING;
        progress = 0;
        return true;
    }

    /** Let riders off and waiting passengers on. Returns false if nobody moved. */
    private boolean serveStop(double now, Building building, BuildingConfig cfg) {
        extraDwell = 0;
        int alighted = 0;
        Iterator<Passenger> it = riders.iterator();
        while (it.hasNext()) {
            Passenger p = it.next();
            if (p.destination() == floor) {
                p.markExited(now);
                it.remove();
                alighted++;
            }
        }
        stops.removeCarCall(floor);

        Direction departure = departureDirection(building);
        int boarded = 0;
        if (departure != Direction.IDLE && (!express || riders.isEmpty())) {
            boarded = board(new HallCall(floor, departure), now, building);
        }

        if (alighted + boarded == 0) {
            // Nothing to do here (e.g. car full or call already served): drop calls at this floor.
            for (Direction d : new Direction[]{Direction.UP, Direction.DOWN}) {
                HallCall c = new HallCall(floor, d);
                if (stops.hallCalls().contains(c)) {
                    stops.removeHallCall(c);
                    building.unassign(c);
                }
            }
            return false;
        }

        direction = departure;
        dwellRemaining = cfg.stopTime(alighted + boarded) + extraDwell;
        state = State.DOORS_OPEN;
        stopCount++;
        return true;
    }

    /** Which way the car will leave this floor; decides which waiting passengers board. */
    private Direction departureDirection(Building building) {
        if (direction != Direction.IDLE) {
            if (stops.anyAhead(floor, direction) || building.hasWaiting(floor, direction)) return direction;
            if (building.hasWaiting(floor, direction.opposite())) return direction.opposite();
            return stops.nextDirection(floor, direction);
        }
        if (stops.hasHallCall(floor, Direction.UP)) return Direction.UP;
        if (stops.hasHallCall(floor, Direction.DOWN)) return Direction.DOWN;
        if (building.hasWaiting(floor, Direction.UP)) return Direction.UP;
        if (building.hasWaiting(floor, Direction.DOWN)) return Direction.DOWN;
        return stops.nextDirection(floor, Direction.IDLE);
    }

    private int board(HallCall call, double now, Building building) {
        Deque<Passenger> queue = building.queue(call);
        int boarded = 0;
        for (Iterator<Passenger> it = queue.iterator(); it.hasNext() && riders.size() < capacity;) {
            Passenger p = it.next();
            if (!building.canBoard(this,p)) continue;
            it.remove();
            extraDwell += building.extraDwell(this,p);
            p.markBoarded(now);
            riders.add(p);
            stops.addCarCall(p.destination());
            boarded++;
        }
        stops.removeHallCall(call);
        building.onCallServed(call);
        return boarded;
    }
}
