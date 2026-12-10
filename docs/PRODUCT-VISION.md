# OVERCAPACITY — Product direction

**Fantasy:** start as a struggling elevator operator and become an engineer of gloriously overpowered vertical transportation. The player should feel the difference between Monday's manual chaos and Friday's automated orchestra. The real dispatch algorithms are the technical foundation, not a substitute for compelling gameplay.

## Design hierarchy

1. Read the building: destination, urgency, passenger weight, queue congestion, car capacity, route and rush forecast should be readable at a glance.
2. Solve the immediate puzzle: make room for a couch, prioritize an executive, rescue a crowded floor without abandoning other passengers.
3. Shape a build: choose upgrades and augments that alter actual engine behavior. Automate routine pickups and intervene for exceptions. Exploit the interaction of speed, capacity, patience and scoring effects.
4. Survive Friday: a tower-specific boss event tests the build rather than just increasing passenger counts.
5. Build a career: unlock new dispatch strategies, augments, towers and permanent options. Losing a run should still move the career forward.

## Release 0.3 — Feel and architecture

- Move the presentation to LibGDX with a separate renderer module; preserve Java simulator and headless tests.
- Design a coherent visual direction: 2D dollhouse/cutaway tower, floor-specific rooms, expressive animated passengers, door animations, rush alarms and layered original music. Current Java2D art is provisional.
- Move content definitions to JSON, introduce a typed event bus and modifier pipeline, and make all augment effects independently testable. Complete achievement-driven unlocks and tag thresholds; tune combo rewards.
- Add better route UI (direction arrows, true ETA to selected hall call, selectable passenger information, crowd overflow selection) and onboarding/tutorial hints. Add proper geometric packing if playtests justify it.
- Turn dispatch upgrades into meaningful options: oldest-wait-first, cost-based assignment, protected reassignment, traffic-aware parking and floor zoning. Keep manual reservations authoritative. Use engine benchmark comparisons to tune these policies.
- Target manual playtests, not only automatic tests. Measure run duration, lost riders, perceived control, frequency of enjoyable decisions and how fast builds snowball.

## Vertical slice — Steam demo candidate

- Startup Office + Corporate HQ, full five-day runs, distinct boss days, at least 20 upgrades and 10 augments, complete first skill-tree branches, persistent career and compendium.
- Test two or more intentionally broken build archetypes (Sardine Express and Five-Star Concierge first), with sensible counter-pressure.
- Settings, save migration, input remapping, audio and accessible time controls, consistent art, feedback, and reliable Windows packaging.
- Demo success is measured by real players completing runs and choosing to restart, not by the number of systems implemented.

## Beyond the slice

Grand Hotel, City Hospital, Mega Mall, Haunted Hotel and Space Elevator; difficulty modifiers, seeded daily runs, extended shifts, build sharing and Steam integration. Develop these only after the core workweek loop is fun. Network leaderboards and Twitch mode are later work, not implemented in 0.2.

## 0.3 delivered — Traffic Intelligence

Three towers, 20 upgrades, 10 augments, 8 passenger types, nine permanent perks, passenger files, native ETA, manual-protected automatic reassignment, urgency priority and soft floor zones, two extra Friday boss patterns, a JSON content catalog, door animations and a tutorial screen. The default engine benchmark still matches the independently compiled original. Java2D is intentionally retained until dependencies are available and a LibGDX migration can be tested. The UI is more functional but not final commercial art; the core priority for the next milestone is **manual playtest and feedback**, then a production renderer and deeper build synergies.

## 0.4 delivered — The Night Shift

Cash and score are now separate. Free upgrade choices coexist with paid extra picks, supply stock, repairs to reputation, planning services, rising costs, and diminishing budget redemption. The intention is to make tips a resource the player spends to support a chosen build rather than just a scoreboard. The cutaway renderer now features furnished architecture, cabin interiors, lighting and character animation. Next priorities: manual playtest of spending and difficulty, richer art/animation, accessibility and soundscape; then further towers and content.
