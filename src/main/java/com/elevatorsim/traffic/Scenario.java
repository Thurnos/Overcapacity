package com.elevatorsim.traffic;

import java.util.List;

/**
 * A traffic pattern. Each arriving passenger is one of three kinds:
 * from the lobby up, from an upper floor down to the lobby, or between two upper floors.
 *
 * @param name              label shown in reports
 * @param durationSec       how long people keep arriving
 * @param arrivalsPerMinute average arrival rate (Poisson)
 * @param fromLobbyShare    share of trips starting at the lobby
 * @param toLobbyShare      share of trips ending at the lobby (the rest are inter-floor)
 */
public record Scenario(String name, double durationSec, double arrivalsPerMinute,
                       double fromLobbyShare, double toLobbyShare) {

    public Scenario {
        if (fromLobbyShare + toLobbyShare > 1.0 + 1e-9) {
            throw new IllegalArgumentException("lobby shares add up to more than 1");
        }
    }

    public Scenario withRate(double perMinute) {
        return new Scenario(name, durationSec, perMinute, fromLobbyShare, toLobbyShare);
    }

    /** Morning rush, lunch, and evening rush, 30 minutes each. */
    public static List<Scenario> standard(double arrivalsPerMinute) {
        return List.of(
                new Scenario("Morning up-peak", 1800, arrivalsPerMinute, 0.85, 0.05),
                new Scenario("Lunch two-way", 1800, arrivalsPerMinute, 0.40, 0.40),
                new Scenario("Evening down-peak", 1800, arrivalsPerMinute, 0.05, 0.85));
    }
}
