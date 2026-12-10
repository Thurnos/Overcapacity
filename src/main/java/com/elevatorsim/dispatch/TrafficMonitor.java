package com.elevatorsim.dispatch;

import com.elevatorsim.core.BuildingConfig;
import com.elevatorsim.core.Direction;
import com.elevatorsim.core.HallCall;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Guesses the current traffic pattern from recent hall-button presses
 * (only what a real controller with up/down buttons can see).
 */
public final class TrafficMonitor {

    public enum Mode { OFF_PEAK, UP_PEAK, DOWN_PEAK, TWO_WAY }

    private record Press(double time, HallCall call) {
    }

    private final double windowSec;
    private final int minPressesForPeak;
    private final Deque<Press> presses = new ArrayDeque<>();

    /**
     * @param windowSec         how far back to look
     * @param minPressesForPeak fewer presses than this in the window = off-peak
     */
    public TrafficMonitor(double windowSec, int minPressesForPeak) {
        this.windowSec = windowSec;
        this.minPressesForPeak = minPressesForPeak;
    }

    public void record(HallCall call, double now) {
        presses.addLast(new Press(now, call));
    }

    public Mode mode(double now) {
        while (!presses.isEmpty() && presses.peekFirst().time() < now - windowSec) {
            presses.removeFirst();
        }
        int n = presses.size();
        if (n < minPressesForPeak) return Mode.OFF_PEAK;

        int lobbyUp = 0;
        int down = 0;
        for (Press p : presses) {
            if (p.call().floor() == BuildingConfig.LOBBY) lobbyUp++;
            if (p.call().direction() == Direction.DOWN) down++;
        }
        if (lobbyUp >= 0.6 * n) return Mode.UP_PEAK;
        if (down >= 0.6 * n) return Mode.DOWN_PEAK;
        return Mode.TWO_WAY;
    }
}
