# Economy — v0.4, The Night Shift

## Why change it?

In v0.3, the same rapidly growing multiplier both represented a player's performance and minted purchasing power. There were few meaningful outlets beyond 40-tip rerolls. A separate score lets the player break the scoring system without automatically invalidating every shop decision.

## Income and spending formulas

All money is an in-game currency, not real money.

- Score: old base fare × full combo multiplier `(1 + 0.1 × combo)` × applicable augment/bonus multipliers. Per-delivery score is capped at 100 million for numerical safety.
- Tips: `(2 + 1.5 × premium-service levels + 0.35 × floors traveled + max(0, 3 − 0.05 × passenger age in seconds)) × (1 + 0.12 × sqrt(combo)) × applicable augment/bonus multipliers`, rounded to the nearest integer. Per-delivery cash cap and integer wallet cap prevent overflow.
- Price scaling: `1.5 × (dayLength / 300)^0.85 × (1 + 0.12 × (day − 1))`. Round prices upward to multiples of 5 (minimum 10).
- Base equipment prices: 175 for regular items, 240 for motor/cables/wider car, 290 for dispatch algorithms, 440 for an extra shaft. Multiply by `1.35^min(8, levels already installed)` and `1.22^min(12, paid purchases this night)` in the night shop.
- Extra mid-shift upgrade: 1.45 × equipment base price and repeat-level multiplier; no more than one per choice screen. Free picks remain free.
- Rush reroll: base 45 × `1.7^min(12, rerolls this screen)`. Shop refresh: base 65 × `1.8^min(12, refreshes this night)`.
- Guest relations: base 150, restores 12 reputation (maximum 100). Planning overtime: base 110, grants 2 additional planning charges next day. Each service is available once per night.
- Winning a contract: convert surplus wallet into Blueprints, first at `150 × (dayLength/300)^0.85`, then add `100 × (dayLength/300)^0.85` to the unrounded marginal price for each subsequent Blueprint. Round each marginal cost upward to 5; maximum 50 conversion Blueprints. Failed contracts cannot redeem spare cash. Remainder is discarded when a new run begins.

## Automated balance evidence

`test-results-v04.txt` contains 12 complete training-mode runs, two seeds in each combination of 3 towers and 2 day lengths. A heuristic bought affordable stock, occasionally purchased a second upgrade at rush choice screens, and bought services where appropriate. This is not an optimized or human strategy. It validates the economy and shows that spending is feasible, but does not establish fun or final balance.

Gross income minus all spending (including cashout) reconciled with every wallet after each simulation tick. The original simulator benchmark remained unchanged. In a separate no-purchase regression, the same quick-run seeds and delivery counts as v0.3 yielded gross tips substantially lower before redemption. See original v0.3 test-results-v03.txt for previous wallet values.

Future balancing: evaluate actual manual runs, rate of affordable but competing offers, reputation-service demand, the percentage of income spent on progression vs recovery, and whether redemption encourages excessive hoarding. Consider stronger optional late-game money sinks only if needed.
