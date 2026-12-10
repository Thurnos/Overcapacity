# OVERCAPACITY 0.4 — The Night Shift

An evolving Java 21 desktop management roguelike built on Thurnos's real elevator simulation. Survive a week of increasingly busy shifts, combine upgrades and augments, unlock permanent career perks, and progress through the towers.

## Run it

- Extract the entire archive. Windows: double-click `PLAY-WINDOWS.bat`. Linux: `bash play-linux.sh`.
- Or run `java -jar OVERCAPACITY.jar` from this folder. Java 21+ is required. No runtime third-party dependencies.
- For IntelliJ, open `pom.xml` and select a Java 21 SDK, then run `overcapacity.Desktop`.
- Rebuild and execute all tests using `bash build-linux.sh` or `build-windows.bat` (Windows script supplied but not executed on Windows).
- Your old career profile at `~/.overcapacity/profile.properties` is reused. The profile stores Blueprints, career unlocks, achievements, discovered passenger types and sound preference, not an in-progress run. Back it up if you wish to preserve a snapshot before upgrading. An alternate profile can be selected with `java -Dovercapacity.profile=/path/to/profile.properties -jar OVERCAPACITY.jar`.

## Progression and towers

Startup Office (12 floors, two cars) starts unlocked. Win to unlock Corporate HQ (25 floors, three cars), then win HQ to unlock Grand Hotel (30 floors, three cars). Each tower has a five-day contract with three rushes daily, pick-one-of-three upgrades, escalating-price rerolls and optional paid extra upgrades, and between-day augment selection and supply shop. Normal days last 300 simulation seconds, quick/training days 90 seconds, plus last-call clearance and choice screens. Training has all augments available and starts with automation enabled, and counts toward career progress. Friday bosses: Startup all-hands top-floor traffic; HQ car A goes temporarily offline; Grand Hotel lunch checkout wave sends guests to the lobby. In training the HQ outage is shorter.

There are 20 upgrade types, 10 augments, 8 passenger types, five tag families with partial set bonuses, 9 permanent perks in three prerequisite branches, a saved passenger compendium, and career achievement unlocks. The economy and all game numbers are provisional, not balanced through human playtests yet.

## Controls

| Action | Result |
|---|---|
| Click car, then floor | Assign floor calls (or request empty floor) |
| Drag waiting passenger to car shaft | Reserve passenger and assign hall call |
| Right-click floor | Floor inspector: full paginated queue, weights, cells, patience and ETA |
| Click passenger in inspector | Reserve for selected car |
| UP/DOWN buttons | Assign directional hall call to selected car |
| Mouse wheel / PREV / NEXT | Page through long queues |
| 1–5 | Select car |
| I | Toggle inspector |
| E | Express: serve onboard destinations before new pickups |
| H | Hold doors, toggle again to release |
| A | Toggle automatic dispatch after unlocking it |
| Space | Slow to 25% speed for 10 real seconds, uses a daily charge |
| F | 1x / 2x simulation pace |
| Esc | Pause / resume |

## What's new in 0.4 — The Night Shift

- **Spendable tips and score are separate.** A delivery uses the old full combo multiplier for score, but a smaller cash fare and square-root combo multiplier for spendable tips. Augment multipliers still reward strong builds.
- **Supply shop:** four rotating equipment offers after each of the first four days; install upgrades for tips, refresh stock, buy reputation recovery (+12, once per night), or buy two extra planning charges for the next shift (once per night).
- **Rush choices:** one free upgrade remains; optionally purchase one extra upgrade before choosing the free one. Rerolls increase in price and cannot reset the paid-extra limit. The final post-Friday choice does not permit a paid extra.
- **Dynamic prices:** higher prices for later days, repeated upgrades, purchases in the same shop, and rerolls. Normal and quick modes have separate time-based price scaling. Some prices are lower in quick mode to keep spending meaningful during short days.
- **Budget redemption:** successful contracts automatically convert spare tips into a small number of Blueprints at a progressively increasing exchange price. Failed contracts keep ordinary earned Blueprints but do not redeem surplus tips. Unspent remainder resets at run end.
- **New visual direction:** original procedural 2D building cutaway, office furniture, meeting tables, lobby reception, hotel beds, skyline windows, lighting, brushed metal elevator doors, cable rails, passenger sprites, cabin close-up, subtle idle animation and short boarding transitions. All car positions remain native engine positions. At high floor counts the presentation is compact. This is still stylized Java2D art rather than final production illustration or a 3D rendering engine.
- HUD shows spendable wallet, full score combo, daily income/spending, and total score; end-of-contract results show redemption and spend. Previous saved career profiles are compatible.

See `docs/ECONOMY-v04.md` for the formulas, balance assumptions, and automated playthrough results. The economy has been tested by automated training-mode agents, not by human playtesters. The renderer remains Java2D, and original engine source is unchanged in this release.

## What's new in 0.3

- Grand Hotel and two additional distinct boss twists; new hotel guest, influencer and interview passengers.
- Collective Intelligence reassigns eligible automatic calls at most every five simulation seconds, requiring a five-second estimated cost improvement; explicit manual calls and passenger reservations are protected. Uses the original route cost estimator with game-specific capacity penalties. Floor zoning is a soft cost preference, not a hard restriction; Urgency Dispatch prioritizes the order in which unassigned calls are considered.
- ETA comes from the original LOOK route estimator. It is an estimate, not a promise: unknown future stops and game modifiers can change actual wait times.
- New augments include Overtime (double tips, 50% higher rush arrival rate), Red Carpet, Chaos Theory, Concierge and Bulk Discount. Some rules are adapted from the design document for this build: Overtime increases traffic rather than phase duration; Chaos Theory counts served stops; Momentum currently rewards express stops rather than an exact nonstop-trip streak.
- JSON catalog: `src/main/resources/content.json` contains passenger stats, names, descriptions and tags. Copy it next to the JAR to override the bundled content. Existing identifiers and required positive integer stats must remain valid. Adding brand-new behavior still requires Java code; numeric augment formulas remain in Game/EngineBridge. The catalog parser supports nested objects, strings and positive integer stats, not arbitrary JSON values.
- Procedural 2D room artwork, animated door panels, floor inspector, redesigned Break Room, onboarding screen, persistent compendium and nine-node career tree. Art is still placeholder vector artwork. Sound is a procedural delivery ding, not a complete soundtrack.

## Real engine

The entire original `com.elevatorsim` simulator remains present. `Elevator` is the authoritative floor-by-floor state machine; `Stops` implements LOOK; `Building` manages queues and hall calls; original `NearestCarDispatcher`, `CostBasedDispatcher`, `RouteEstimator` and traffic-aware parking are used. `overcapacity.EngineBridge` translates game requests, capacity and timing into the native simulation. The game has no parallel motion algorithm. Game physics are arcade-scaled, not a validated physical elevator control system.

Standalone benchmark:

```sh
java -cp OVERCAPACITY.jar com.elevatorsim.Main
java -cp OVERCAPACITY.jar com.elevatorsim.Main --floors 25 --cars 4 --rate 20 --seed 42
```

The original uploaded ZIP was compiled separately, and default benchmark output matched the integrated output byte for byte. Both outputs are in `docs/`. This verifies the default configurations only, not all possible engine behaviors.

## Testing

See `docs/test-results-v04.txt`. All four test suites passed, including economy purchase and reconciliation tests, full automated training weeks for all three towers, native movement and capacity, directional dispatch, manual protection, ETA, automatic reassignment, boss outage, augment effects, profile round-trip and rendering. GUI launch checked in Linux/Xvfb. No hands-on Windows testing or manual balance evaluation. Screenshots are actual program renders from seeded training runs.

## Next

Keep developing toward the Steam demo vision in `docs/PRODUCT-VISION.md`. LibGDX migration is not part of this release; Java2D remains the verified renderer. Geometric passenger packing, original soundtrack, complete event-driven modifier pipeline, complete tag milestones, additional towers, and manual playtesting remain future work.
