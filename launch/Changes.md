# Signal Fires · Android release guide

All three are standalone updates to the Atlas package. Install only the newest APK if you want all of the features. The original 3.8 Classic app remains separate.

| Release | What to try |
|---|---|
| [5.8 Living World](https://github.com/InstantAxtion/Zombie-city/releases/tag/zcs-v5.8.0) | Start Florida, pick a town and open Explore → Living world. Compare civilian alarm and available exits near a bridge and at a rail interchange. Place zombies yourself. The red contour represents concentration. It is not a territorial border. |
| [5.9 Civilization Collapse](https://github.com/InstantAxtion/Zombie-city/releases/tag/zcs-v5.9.0) | Use Explore → Civil defense → Services map after several simulated hours. A region can mobilize reserves and still lose power, clinic capacity and transport access. Check whether relief columns arrive. |
| [6.0 Signal Fires](https://github.com/InstantAxtion/Zombie-city/releases/tag/zcs-v6.0.0) | Try the original music and event sounds in Settings. Start in Miami and watch the map clear its editing buttons as time starts. Tap a headline for an illustrated incident, or use Reports → Local dispatch. Pause to place more zombies. |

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
