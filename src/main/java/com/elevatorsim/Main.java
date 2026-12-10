package com.elevatorsim;

import com.elevatorsim.core.BuildingConfig;
import com.elevatorsim.core.Passenger;
import com.elevatorsim.core.Simulation;
import com.elevatorsim.dispatch.CostBasedDispatcher;
import com.elevatorsim.dispatch.Dispatcher;
import com.elevatorsim.dispatch.NearestCarDispatcher;
import com.elevatorsim.metrics.SimulationResult;
import com.elevatorsim.traffic.PassengerGenerator;
import com.elevatorsim.traffic.Scenario;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Runs every dispatcher on the same traffic for each scenario and prints a comparison.
 *
 * <pre>
 * Options:
 *   --floors N     floors including the lobby (default 20)
 *   --cars N       number of elevators (default 4)
 *   --capacity N   people per car (default 12)
 *   --rate X       arrivals per minute (default 14)
 *   --seed N       random seed (default 42)
 * </pre>
 */
public final class Main {

    public static void main(String[] args) {
        BuildingConfig config = BuildingConfig.defaults();
        double rate = 14;
        long seed = 42;

        for (int i = 0; i + 1 < args.length; i += 2) {
            String value = args[i + 1];
            switch (args[i]) {
                case "--floors" -> config = config.withFloors(Integer.parseInt(value));
                case "--cars" -> config = config.withElevators(Integer.parseInt(value));
                case "--capacity" -> config = config.withCapacity(Integer.parseInt(value));
                case "--rate" -> rate = Double.parseDouble(value);
                case "--seed" -> seed = Long.parseLong(value);
                default -> {
                    System.err.println("Unknown option: " + args[i]);
                    System.exit(1);
                }
            }
        }

        Map<String, Supplier<Dispatcher>> dispatchers = new LinkedHashMap<>();
        dispatchers.put("nearest", NearestCarDispatcher::new);
        dispatchers.put("cost", () -> new CostBasedDispatcher(false, false));
        dispatchers.put("cost+reassign", () -> new CostBasedDispatcher(true, false));
        dispatchers.put("cost+reassign+parking", () -> new CostBasedDispatcher(true, true));

        System.out.printf("Building: %d floors, %d cars x %d people, %.0f arrivals/min, seed %d%n",
                config.floors(), config.elevators(), config.capacity(), rate, seed);

        Simulation simulation = new Simulation(config);
        for (Scenario scenario : Scenario.standard(rate)) {
            List<Passenger> traffic = PassengerGenerator.generate(scenario, config, seed);
            System.out.printf("%n== %s (%d passengers over %.0f min) ==%n",
                    scenario.name(), traffic.size(), scenario.durationSec() / 60);
            System.out.printf("%-36s %9s %9s %9s %11s %9s %7s%n",
                    "Dispatcher", "avg wait", "p95 wait", "max wait", "avg journey", "delivered", "stops");
            for (Supplier<Dispatcher> factory : dispatchers.values()) {
                SimulationResult r = simulation.run(factory.get(), traffic, scenario.durationSec(), 3600);
                System.out.printf("%-36s %8.1fs %8.1fs %8.1fs %10.1fs %5d/%-4d %6d%n",
                        r.dispatcherName(), r.averageWait(), r.p95Wait(), r.maxWait(),
                        r.averageJourney(), r.delivered(), r.total(), r.stops());
            }
        }
    }
}
