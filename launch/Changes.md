# Fault Lines · Android release guide

These builds are standalone updates to the Atlas package. Install only the newest APK if you want all of the features. The original 3.8 Classic app remains separate.

| Release | What to try |
|---|---|
| [5.8 Living World](https://github.com/InstantAxtion/Zombie-city/releases/tag/zcs-v5.8.0) | Start Florida, pick a town and open Explore → Living world. Compare civilian alarm and available exits near a bridge and at a rail interchange. Place zombies yourself. The red contour represents concentration. It is not a territorial border. |
| [5.9 Civilization Collapse](https://github.com/InstantAxtion/Zombie-city/releases/tag/zcs-v5.9.0) | Use Explore → Response → Civil defense → Services map after several simulated hours. A region can mobilize reserves and still lose power, clinic capacity and transport access. Check whether relief columns arrive. |
| [6.0 Signal Fires](https://github.com/InstantAxtion/Zombie-city/releases/tag/zcs-v6.0.0) | Try the original music and event sounds in Settings. Start in Miami and watch the map clear its editing buttons as time starts. Tap a headline for an illustrated incident, or use Reports → Local dispatch. Pause to place more zombies. |
| [6.1 Holdouts](https://github.com/InstantAxtion/Zombie-city/releases/tag/zcs-v6.1.0) | Open Explore → Watch → Lifelines. See community transfers, defenses and withdrawals. Use City watch to follow a town and stop on its next major change. |
| [6.2 Breaking Point](https://github.com/InstantAxtion/Zombie-city/releases/tag/zcs-v6.2.0) | Pick Story pace under the clock. Tap a dispatch to read the history of the same community. See [playback and performance](Playback.md) for the map key and measurements. |
| [6.3 Aftershock](https://github.com/InstantAxtion/Zombie-city/releases/tag/zcs-v6.3.0) | Try a shared opening, watch a local defense and compare runs. [6.3 guide](Aftershock.md) |
| [6.4 Crossroads](https://github.com/InstantAxtion/Zombie-city/releases/tag/zcs-v6.4.0) | Preview ten openings or follow real travel outcomes in City journeys. [Release guide and checks](Crossroads.md) |
| [7.0 Fault Lines](https://github.com/InstantAxtion/Zombie-city/releases/tag/zcs-v7.0.0) | Start a fresh map for distributed patrols. Try Jacksonville with one zombie and tap Reports during play. [Guide and measurements](FaultLines.md) |
| [7.0.1 Fault Lines](https://github.com/InstantAxtion/Zombie-city/releases/tag/zcs-v7.0.1) | See [Android performance, route checks and sandbox verification](Playback701.md). Try a fresh Miami start with 2,500 zombies. |
| [7.1 Last Stand](https://github.com/InstantAxtion/Zombie-city/releases/tag/zcs-v7.1.0) | Compare staggered and simultaneous placements. Open Defense and evacuations from the run report. [Results and guide](LastStand.md) |

## Reading the map

- Switch to Fronts for the overrun symbols at wider zooms. Empty relief camps no longer produce green crosses. With zero living civilians, the footer directs you to the results.
- Green pairs show displaced groups, amber or red show infection. Guard columns have gold chevrons. Large maps sample traffic, so the icons do not represent a census.
- Zoom into a settlement for transport tags. Tap the scale and open Route atlas. Direct travel times use modeled links. Distance and travel time can disagree because of congestion, service disruption and road type.
- Use Explore → Last lights to find the largest remaining communities, towns under threat, isolated settlements or refugee hosts.
- Open Reports → Hourly replay to watch the latest 169 hourly samples, including the starting frame where available. These are snapshots of aggregate heat, not video or individual paths. Swipe the graph to scrub or play at 1, 3 or 8 hours per second. Return to live map leaves the sandbox paused.

## Reproduce the seven-day worker test

Use the extracted 6.0.0 source and the WorkerWeek.java in this folder. No network access is needed.

```sh
bash test.sh
javac -cp build/test -d build/test /path/to/WorkerWeek.java
java -Xmx128m -cp build/test com.instantaxtion.zombiesandbox.WorkerWeek S12
java -Xmx128m -cp build/test com.instantaxtion.zombiesandbox.WorkerWeek WORLD
```

Both tests used seed 1006. The harness explicitly places the starting zombies, checks conservation hourly and serializes, reloads and reattaches the entire session daily. The 128 MiB limit applies to the host Java simulation with no Android renderer.

| Run | Living at day 7 | Zombies | Traveling groups | Isolated communities | Completed relief deliveries |
|---|---:|---:|---:|---:|---:|
| Standard Florida, 10,000 in Miami | 2,820,670 | 16,626,545 | 2,521 | 4 | 107 |
| Hidden Carriers World, 20,000 per hub across 50 hubs | 3,174,175,028 | 3,892,687,624 | 95,773 | 988 | 2,913 |

These are individual simulated runs. Counts, geography and service capacities are fictional approximations. They do not establish player retention, battery life or performance on a particular phone.

## Sound

[Listen to the 42-second score preview](Atlas-6.0-Signal-Fires.mp3). ScorePreview.java drives the in-game synthesizer through both themes and six scripted test cues. The game composes its own mix from local combat, illness, overload and changes in emergency response.

## 6.1 follow-up

**Try Miami with 3,250 zombies.** Tap Start Florida, select Miami, press Play and choose Custom quantity. A single placement stayed active for a day in 27 of 48 runs. [Results across all 480 trials](Balance.md) use the current version. The older 1,250 recommendation was specific to the 5.6 simulation.

- **Explore → Watch** has City watch, Lifelines, Last lights, Places to try, Parallel worlds and Living world. Following does not move the camera. Next local change advances by up to 24 hours and returns to your saved speed after the stop.
- **Explore → Response** shows the Survivor network and Siege desk. A convoy or evacuation can stop short if conditions change. Movement counts represent journeys, so repeat trips can appear.
- **Explore → History** has the recorded timeline, event reports, origins and documentary.
- **Layers** lets you switch off the simplified symbols used when the map is crowded. The reduction applies only to rendering. Zoom in for more detail.

Using the same seven-day procedure on the signed 6.1 release source, the Miami test ended with 3,725,786 living and 15,778,578 zombies. The World test ended with 3,536,908,286 living, 3,604,339,092 zombies and 95,158 traveling groups. Daily saves reopened with matching counts. These are simulated outcomes from a single starting seed.

CheckWorld.java runs an additional 48 hours on World using seed 6106 with one million zombies distributed across 50 hubs. At the final survey, community relief had moved 33,409 people to their destinations, 1,536 were still traveling, and 11,079 had been interrupted. The teams delivered 3,141 medical kits. The test checks seat and shelter reservations hourly and reloads at the end of each day.
