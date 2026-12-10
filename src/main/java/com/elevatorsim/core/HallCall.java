package com.elevatorsim.core;

/**
 * A pressed hall button: "someone on this floor wants to go UP/DOWN".
 * With conventional buttons the dispatcher does not know the destination
 * until the passenger boards and presses a button inside the car.
 */
public record HallCall(int floor, Direction direction) {
}
