package com.elevatorsim.dispatch;

import com.elevatorsim.core.Building;
import com.elevatorsim.core.BuildingConfig;
import com.elevatorsim.core.Elevator;
import com.elevatorsim.core.HallCall;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Assigns each hall call to the car with the lowest estimated cost:
 *
 * <pre>
 * cost = estimated wait for the new call
 *      + DELAY_WEIGHT x extra stop time x people already relying on the car
 *      + penalty when the car is (nearly) full
 * </pre>
 *
 * Optionally re-checks assignments every few seconds, and parks idle cars
 * according to the detected traffic pattern.
 */
public final class CostBasedDispatcher implements Dispatcher {

    /** How much one second of delay to someone already relying on the car counts, relative to the new call's wait. */
    private static final double DELAY_WEIGHT = 0.5;
    /** Penalty (seconds) for a car at or above 80% load, scaled by how full it is. */
    private static final double FULL_PENALTY = 120;
    /** Only move a call to another car if that saves at least this many seconds (avoids flip-flopping). */
    private static final double REASSIGN_MARGIN_SEC = 10;
    private static final double REASSIGN_EVERY_SEC = 5;

    private final boolean reassign;
    private final boolean smartParking;
    private final TrafficMonitor monitor = new TrafficMonitor(300, 15);
    private double lastReassign = Double.NEGATIVE_INFINITY;

    public CostBasedDispatcher(boolean reassign, boolean smartParking) {
        this.reassign = reassign;
        this.smartParking = smartParking;
    }

    @Override
    public String name() {
        String n = "Cost-based";
        if (reassign) n += " + reassign";
        if (smartParking) n += " + parking";
        return n;
    }

    @Override
    public void onHallButtonPressed(HallCall call, double now) {
        monitor.record(call, now);
    }

    @Override
    public Elevator assign(HallCall call, Building building, double now) {
        Elevator best = null;
        double bestCost = Double.POSITIVE_INFINITY;
        for (Elevator car : building.elevators()) {
            if (!building.eligible(car, call)) continue;
            double c = cost(car, call, building.config());
            if (c < bestCost) {
                bestCost = c;
                best = car;
            }
        }
        return best;
    }

    /** Lower is better. */
    public static double cost(Elevator car, HallCall call, BuildingConfig cfg) {
        RouteEstimator.Estimate est = RouteEstimator.estimate(car, call, cfg);
        double cost = est.etaSec();

        boolean alreadyStopsThere = car.stopsSnapshot().anyAt(call.floor());
        if (!alreadyStopsThere) {
            int peopleAffected = car.load() + car.stopsSnapshot().hallCalls().size();
            cost += DELAY_WEIGHT * cfg.stopTime(1) * peopleAffected;
        }

        double loadFactor = car.load() / (double) car.capacity();
        if (loadFactor >= 0.8) cost += FULL_PENALTY * loadFactor;
        return cost;
    }

    @Override
    public void onTick(Building building, double now) {
        if (reassign && now - lastReassign >= REASSIGN_EVERY_SEC) {
            lastReassign = now;
            reassignCalls(building);
        }
        if (smartParking) {
            park(building, monitor.mode(now));
        }
    }

    private void reassignCalls(Building building) {
        BuildingConfig cfg = building.config();
        List<Map.Entry<HallCall, Elevator>> calls = new ArrayList<>(building.activeCalls().entrySet());
        for (Map.Entry<HallCall, Elevator> entry : calls) {
            HallCall call = entry.getKey();
            Elevator current = entry.getValue();
            if (current == null) continue;
            double currentCost = cost(current, call, cfg);
            Elevator best = current;
            double bestCost = currentCost;
            for (Elevator car : building.elevators()) {
                if (car == current) continue;
                double c = cost(car, call, cfg);
                if (c < bestCost) {
                    bestCost = c;
                    best = car;
                }
            }
            if (best != current && bestCost + REASSIGN_MARGIN_SEC < currentCost) {
                building.assign(call, best);
            }
        }
    }

    /** Send idle cars to where the next demand is likely to appear. */
    private void park(Building building, TrafficMonitor.Mode mode) {
        BuildingConfig cfg = building.config();
        List<Elevator> cars = building.elevators();
        int n = cars.size();
        for (int i = 0; i < n; i++) {
            Elevator car = cars.get(i);
            Integer target = switch (mode) {
                // Morning: everyone starts at the lobby, so wait there.
                case UP_PEAK -> BuildingConfig.LOBBY;
                // Evening: calls come from upper floors; spread cars over the top half.
                case DOWN_PEAK -> cfg.topFloor() - (int) Math.round(i * (cfg.floors() / 2.0) / n);
                // Otherwise: spread cars evenly so someone is always nearby; keep one at the lobby.
                case TWO_WAY, OFF_PEAK -> (int) Math.round(i * (cfg.topFloor() / (double) n));
            };
            car.setParkingFloor(target);
        }
    }
}
