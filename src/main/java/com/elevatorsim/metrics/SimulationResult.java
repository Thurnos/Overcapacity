package com.elevatorsim.metrics;

import com.elevatorsim.core.Passenger;

import java.util.Arrays;
import java.util.List;

/** Outcome of one simulation run, with the summary statistics used to compare dispatchers. */
public final class SimulationResult {
    private final String dispatcherName;
    private final int total;
    private final int delivered;
    private final double endTime;
    private final int stops;
    private final double floorsTravelled;
    private final double[] waits;
    private final double[] journeys;

    public SimulationResult(String dispatcherName, List<Passenger> passengers, double endTime,
                            int stops, double floorsTravelled) {
        this.dispatcherName = dispatcherName;
        this.total = passengers.size();
        this.endTime = endTime;
        this.stops = stops;
        this.floorsTravelled = floorsTravelled;
        // Anyone never picked up counts as waiting until the simulation ended, so failures are not hidden.
        this.waits = passengers.stream()
                .mapToDouble(p -> p.hasBoarded() ? p.waitTime() : endTime - p.arrivalTime())
                .sorted().toArray();
        this.journeys = passengers.stream().filter(Passenger::isDelivered)
                .mapToDouble(Passenger::journeyTime).sorted().toArray();
        this.delivered = journeys.length;
    }

    public String dispatcherName() { return dispatcherName; }
    public int total() { return total; }
    public int delivered() { return delivered; }
    public double endTime() { return endTime; }
    public int stops() { return stops; }
    public double floorsTravelled() { return floorsTravelled; }

    public double averageWait() { return mean(waits); }
    public double p95Wait() { return percentile(waits, 0.95); }
    public double maxWait() { return waits.length == 0 ? 0 : waits[waits.length - 1]; }
    public double averageJourney() { return mean(journeys); }
    public double p95Journey() { return percentile(journeys, 0.95); }

    private static double mean(double[] values) {
        return values.length == 0 ? 0 : Arrays.stream(values).average().orElse(0);
    }

    /** Nearest-rank percentile of an already sorted array. */
    private static double percentile(double[] sorted, double q) {
        if (sorted.length == 0) return 0;
        int rank = (int) Math.ceil(q * sorted.length);
        return sorted[Math.max(0, Math.min(sorted.length - 1, rank - 1))];
    }
}
