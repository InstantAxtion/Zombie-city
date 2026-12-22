# Can Miami hold out?

In 5.6.0, open Florida and select Miami. Set Custom quantity to **1,250**, place once and play. Watch for the first departure into another district. Repeat from a fresh map. For a controlled comparison use Parallel Worlds from Explore and change one rule.

## What the simulator did

Each row used twelve fresh Florida simulations, random seeds 10000 through 10011, with one placement at the Miami location at index 900. The modeled group has 39,379 residents and represents part of the urban area. No further input. Each run stopped at extinction or after 288 five-minute steps. Active includes latent infection and zombies in transit.

| Placed | Active after 24 hours | Guard detected | Zombies reached another district |
|---:|---:|---:|---:|
| 1,000 | 1/12 | 1/12 | 1/12 |
| 1,250 | 6/12 | 6/12 | 6/12 |
| 1,500 | 12/12 | 12/12 | 12/12 |
| 10,000 | 12/12 | 12/12 | 12/12 |

There is a sharp change around 1,250 in this sample. It gives us a useful playtest setting. Twelve runs in one neighborhood cannot establish the odds for other places or players. Guard detection includes deployments in transit. These are simulation outcomes, not measures of player enjoyment.

Reproduce from the extracted GitHub source root with MiamiTrials.java from this folder.

```sh
bash test.sh
javac -cp build/test -d build/test /path/to/MiamiTrials.java
java -Xmx128m -cp build/test com.instantaxtion.zombiesandbox.MiamiTrials
```

## Verify containment in 5.7.0

The last zombie visible on the map can disappear while a carrier is traveling. The clock should continue until that traveler is accounted for. This synthetic test checks both people who turn during travel and zombies already on the move. It then clears the last threat and checks that the automatic pause triggers once.

```sh
bash test.sh
javac -cp build/test -d build/test /path/to/TransitTest.java
java -Xmx128m -cp build/test com.instantaxtion.zombiesandbox.TransitTest
```
