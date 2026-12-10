package com.elevatorsim.core;

/** Travel direction of a car or a hall call. */
public enum Direction {
    UP(1), DOWN(-1), IDLE(0);

    public final int step;

    Direction(int step) {
        this.step = step;
    }

    public Direction opposite() {
        return switch (this) {
            case UP -> DOWN;
            case DOWN -> UP;
            case IDLE -> IDLE;
        };
    }

    /** Direction needed to get from one floor to another (IDLE if equal). */
    public static Direction between(int from, int to) {
        if (to > from) return UP;
        if (to < from) return DOWN;
        return IDLE;
    }
}
