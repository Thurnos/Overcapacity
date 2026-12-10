package com.elevatorsim.dispatch;

import com.elevatorsim.core.Building;
import com.elevatorsim.core.Elevator;
import com.elevatorsim.core.HallCall;

/**
 * Decides which car answers each hall call. Implement this to try a new algorithm.
 * A new instance is created for every simulation run, so it may keep state.
 */
public interface Dispatcher {

    String name();

    /** Pick a car for a new (or re-opened) hall call. Return null to leave it unassigned for now. */
    Elevator assign(HallCall call, Building building, double now);

    /** Called every time someone presses a hall button, even if the call is already active. */
    default void onHallButtonPressed(HallCall call, double now) {
    }

    /** Called once per time step after assignment: reassign calls, set parking floors, etc. */
    default void onTick(Building building, double now) {
    }
}
