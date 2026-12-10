package com.elevatorsim.traffic;

import com.elevatorsim.core.BuildingConfig;
import com.elevatorsim.core.Passenger;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Generates a reproducible list of passengers for a scenario (same seed = same traffic). */
public final class PassengerGenerator {
    private PassengerGenerator() {
    }

    public static List<Passenger> generate(Scenario scenario, BuildingConfig config, long seed) {
        Random rng = new Random(seed);
        List<Passenger> passengers = new ArrayList<>();
        double meanGapSec = 60.0 / scenario.arrivalsPerMinute();
        double t = 0;
        int id = 0;
        int lobby = BuildingConfig.LOBBY;
        int floors = config.floors();

        while (true) {
            t += -Math.log(1 - rng.nextDouble()) * meanGapSec; // exponential gaps = Poisson arrivals
            if (t >= scenario.durationSec()) break;

            double kind = rng.nextDouble();
            int origin;
            int destination;
            if (kind < scenario.fromLobbyShare()) {
                origin = lobby;
                destination = randomUpperFloor(rng, floors);
            } else if (kind < scenario.fromLobbyShare() + scenario.toLobbyShare()) {
                origin = randomUpperFloor(rng, floors);
                destination = lobby;
            } else {
                origin = randomUpperFloor(rng, floors);
                do {
                    destination = randomUpperFloor(rng, floors);
                } while (destination == origin && floors > 2);
                if (destination == origin) continue; // only one upper floor exists
            }
            passengers.add(new Passenger(id++, origin, destination, t));
        }
        return passengers;
    }

    private static int randomUpperFloor(Random rng, int floors) {
        return 1 + rng.nextInt(floors - 1);
    }
}
