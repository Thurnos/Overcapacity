# Elevator Dispatch Simulator

A Java 21 simulator for comparing elevator dispatching algorithms in a busy building.
Every algorithm runs on exactly the same randomly generated traffic (same seed), so the numbers are a fair comparison.

## Run it

```sh
./run.sh                          # plain javac, no build tool needed
./run.sh --cars 6 --floors 40 --rate 20

mvn compile exec:java             # or with Maven
mvn compile exec:java -Dexec.args="--cars 6 --rate 20"
```

Options: `--floors` (incl. lobby, default 20), `--cars` (4), `--capacity` (12), `--rate` arrivals per minute (14), `--seed` (42).

## Sample output (defaults)

```
== Lunch two-way (432 passengers over 30 min) ==
Dispatcher                            avg wait  p95 wait  max wait avg journey delivered   stops
Nearest car                              29.5s    104.5s    272.0s       74.7s   432/432     518
Cost-based                               27.9s     83.2s    163.1s       66.2s   432/432     494
Cost-based + reassign                    21.1s     64.9s     95.5s       62.8s   432/432     521
Cost-based + reassign + parking          21.1s     65.0s    119.1s       61.6s   432/432     520
```

## Project layout

```
src/main/java/com/elevatorsim/
├── Main.java                      runs all dispatchers on all scenarios, prints a table
├── core/
│   ├── BuildingConfig.java        floors, cars, capacity, speeds, door times
│   ├── Building.java              waiting queues per floor/direction, active hall calls
│   ├── Elevator.java              car state machine: AT_FLOOR → MOVING → DOORS_OPEN
│   ├── Stops.java                 a car's targets + the LOOK rules (shared with the estimator)
│   ├── Simulation.java            fixed 0.5 s time step loop
│   ├── Passenger.java, HallCall.java, Direction.java
├── dispatch/
│   ├── Dispatcher.java            ← implement this to try a new algorithm
│   ├── NearestCarDispatcher.java  baseline
│   ├── CostBasedDispatcher.java   cost = ETA + delay to others + load penalty; optional reassign + parking
│   ├── RouteEstimator.java        replays a car's LOOK route to estimate arrival time
│   └── TrafficMonitor.java        detects up-peak / down-peak / two-way from button presses
├── traffic/
│   ├── Scenario.java              morning, lunch, evening patterns
│   └── PassengerGenerator.java    Poisson arrivals, reproducible by seed
└── metrics/
    └── SimulationResult.java      avg / p95 / max wait, journey time, stops
```

## Model

- Floors are 0 (lobby) to `floors - 1`. Cars start at the lobby.
- Conventional up/down hall buttons: dispatchers see the floor and direction of a call, not the destination.
  The destination becomes a car call once the passenger boards.
- Cars move one floor every `floorTravelSec`. A stop costs `doorCycleSec + stopOverheadSec + perPassengerSec × people moving`.
- Cars follow LOOK: they keep going while targets lie ahead, and only pick up opposite-direction calls at the turnaround point.
  Anyone waiting in the car's departure direction boards when it stops, whichever car the call was assigned to.
- If a car is full, the people left behind re-open the call and the dispatcher assigns it again.
- People never picked up count as waiting until the simulation ends, so a dispatcher can't look good by leaving people stranded.

## Ideas for next steps

1. **Waiting-age term** – in overloaded runs, the cost-based dispatcher can leave some calls waiting very long (see the max wait column at `--rate 30`). Weight delays to long-waiting calls more heavily.
2. **Destination dispatch** – add a mode where passengers enter their destination at the lobby, and group people with nearby destinations into the same car.
3. **Up-peak zoning** – split the floors into zones per car in the morning.
4. **Tuning** – the weights in `CostBasedDispatcher` are hand-picked; tune them (grid search or a genetic algorithm) over several seeds.
5. **Unit tests** – JUnit tests for `Stops` (LOOK rules) and `RouteEstimator` are a good first addition.
6. **Average over seeds** – results from one seed are noisy; run 10+ seeds and report the mean.
