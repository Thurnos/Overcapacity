package com.elevatorsim.core;

import com.elevatorsim.dispatch.Dispatcher;
import com.elevatorsim.metrics.SimulationResult;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Runs one dispatcher against one list of passengers with a fixed time step. */
public final class Simulation {
    public static final double TIME_STEP_SEC = 0.5;

    private final BuildingConfig config;

    public Simulation(BuildingConfig config) {
        this.config = config;
    }

    /**
     * @param dispatcher   a fresh dispatcher instance (dispatchers may keep state)
     * @param traffic      passengers to generate; copied, so the list can be reused
     * @param durationSec  how long new passengers keep arriving
     * @param maxDrainSec  extra time allowed to deliver everyone after arrivals stop
     */
    public SimulationResult run(Dispatcher dispatcher, List<Passenger> traffic, double durationSec, double maxDrainSec) {
        Building building = new Building(config);
        List<Passenger> passengers = new ArrayList<>();
        for (Passenger p : traffic) passengers.add(p.fresh());
        passengers.sort(Comparator.comparingDouble(Passenger::arrivalTime));

        int next = 0;
        double now = 0;
        double end = durationSec + maxDrainSec;
        while (now < end) {
            while (next < passengers.size() && passengers.get(next).arrivalTime() <= now) {
                Passenger p = passengers.get(next++);
                building.addPassenger(p);
                dispatcher.onHallButtonPressed(new HallCall(p.origin(), p.direction()), now);
            }

            for (HallCall call : building.unassignedCalls()) {
                Elevator car = dispatcher.assign(call, building, now);
                if (car != null) building.assign(call, car);
            }
            dispatcher.onTick(building, now);

            for (Elevator e : building.elevators()) {
                e.tick(TIME_STEP_SEC, now, building, config);
            }
            now += TIME_STEP_SEC;

            if (now >= durationSec && next == passengers.size() && building.isQuiet()) break;
        }

        int stops = 0;
        double floorsTravelled = 0;
        for (Elevator e : building.elevators()) {
            stops += e.stopCount();
            floorsTravelled += e.distanceTravelled();
        }
        return new SimulationResult(dispatcher.name(), passengers, now, stops, floorsTravelled);
    }
}
