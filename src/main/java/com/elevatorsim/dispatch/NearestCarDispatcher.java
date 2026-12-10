package com.elevatorsim.dispatch;

import com.elevatorsim.core.Building;
import com.elevatorsim.core.Direction;
import com.elevatorsim.core.Elevator;
import com.elevatorsim.core.HallCall;

/**
 * Baseline: send the closest car, with a penalty for cars that are moving away
 * or travelling the other way. Simple, and roughly how many older systems behave.
 */
public final class NearestCarDispatcher implements Dispatcher {

    @Override
    public String name() {
        return "Nearest car";
    }

    @Override
    public Elevator assign(HallCall call, Building building, double now) {
        Elevator best = null;
        double bestScore = Double.POSITIVE_INFINITY;
        for (Elevator car : building.elevators()) {
            if (!building.eligible(car, call)) continue;
            double score = Math.abs(car.position() - call.floor());
            if (car.direction() != Direction.IDLE) {
                boolean headingTowards = (call.floor() - car.position()) * car.direction().step >= 0;
                if (!headingTowards || car.direction() != call.direction()) {
                    score += building.config().floors();
                }
            }
            if (car.isFull()) score += 2.0 * building.config().floors();
            if (score < bestScore) {
                bestScore = score;
                best = car;
            }
        }
        return best;
    }
}
