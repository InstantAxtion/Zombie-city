# Zombie City Atlas 6.3 · Aftershock

[Android installer](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v6.3.0/ZombieCity-6.3.0.apk) · [Source](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v6.3.0/ZombieCitySandbox-6.3.0-source.zip) · [Android 15 check](https://github.com/InstantAxtion/Zombie-city/actions/runs/51167248768)

## Try two versions of Miami

Open **Run archive → Outbreak recipes → Paste a recipe**. Paste one line, preview the settings and confirm the placement when you are ready. Save a checkpoint first if you have a run you want to keep. Press Play to start the clock. For the comparison, leave the rules unchanged after placing the zombies.

Both openings use the same Miami neighborhood, the same seed, the same emergency response and exactly 1,250 zombies. Only the zombie traits change.

**Slow burn**

```
AT63:S12:1cm1:900:1250:18:65:65:100:1:100:100:100:100:63
```

**Sprinters**

```
AT63:S12:1cm1:900:1250:2:165:250:100:1:100:100:100:100:63
```

<details>
<summary>What happened in the test runs?</summary>

Slow burn was contained at 14:45 on the first day after 70,360 evacuation trips. Sprinters reached 5,240,065 zombies by the next midnight. These are sandbox outcomes for one seed. Travel counts include repeat trips.

</details>

## Four more starting points

| Starting place | What to watch | Copy this code |
| --- | --- | --- |
| Key West | Look for silent carriers leaving the islands after the first fight. | `AT63:S12:1cm1:1027:500:54:140:80:100:1:100:100:100:100:63` |
| Orlando | Zombies cannot roam. Can infected people still carry the outbreak to another town? | `AT63:S12:1cm1:1097:5000:12:110:0:100:1:100:100:100:100:63` |
| Tampa | Bites do not transmit. Time how long responders need to clear 5,000 zombies. | `AT63:S12:1cm1:549:5000:6:0:100:100:1:100:100:100:100:63` |
| London | Watch international flights during a long incubation period. | `AT63:WORLD:1cm1:2849:50000:54:140:80:100:1:100:100:100:100:511` |

[Opening test code](Openings.java) · [First-day results](openings.txt)

An opening code describes one placement at midnight, the rules and the seed. A placement made later, subsequent edits and extra zombies are outside the recipe. Old saves do not contain the original 6.3 seed and milestone history. Use a new 6.3 opening for repeatable comparisons.

## Read the live map

- **Story pace** gives a new dispatch a few seconds of slower playback. With less than 5% of civilians left, it runs quiet intervals at up to ten days per minute. It never moves the camera.
- **The street strip** represents the selected location. The scene and crowd sizes are symbolic. Tap it for the actual counts and the regional strategy. Pin a place to track it through the outbreak.
- **City dispatches** follow local events. Tap a headline for the moment it describes. **Reports** includes a chart slider for recorded snapshots and a Run report with a link to the documentary.
- **Last lights** identifies holdouts and refugee hosts. Look for places where relief is still possible. A neighboring town with spare resources can help restore electricity after a threat passes.
- **Run archive** compares the latest 24 runs on this device. Use Saved games to return to a map.

[Early Florida](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v6.3.0/florida.png) · [City dispatches](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v6.3.0/dispatch.png) · [Late outbreak](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v6.3.0/late.png)

## Stability and correctness

The 298-map host checks cover population, connected routes and outbreaks. An independent 576-tick audit compared the indexed route risks and border counts with a full scan through border changes and a save reload. Repeated openings matched for 144 ticks each in Florida and World.

[Endurance.java](Endurance.java) ran 8,640 five-minute steps per map on a 128 MiB Java heap. It checked accounting hourly and reloaded the full session every day. The largest World daily checkpoint contained 99,421 traveling groups on day seven. This tests the Java simulation and its worker handoff. It excludes the Android display and graphics memory.

[30 days in Florida](florida30.txt) · [30 days on World](world30.txt)

## Simulation cost

Four paired trials used the same openings, with each release running its own AI, session observers and map statistics code. The order alternated by day and trial. Each row is the mean simulation thread CPU time per five-minute tick, including map statistics after every two ticks. Seed 1006 started Florida in Miami with 10,000 zombies and World with one million spread across 50 hubs under Hidden Carriers.

| Map | 6.2 | 6.3 | Change |
| --- | ---: | ---: | ---: |
| Florida, days 1–7 | 1.178 ms | 1.170 ms | −0.6% |
| Florida, days 5–7 | 1.060 ms | 0.788 ms | −25.7% |
| World, days 1–7 | 4.548 ms | 4.684 ms | +3.0% |
| World, days 5–7 | 4.418 ms | 4.664 ms | +5.6% |

Late Florida had fewer active trips and World had more. These are scenario costs. AI changes alter the workload, and small differences can also reflect normal variation. Neither run includes Android rendering or input.

To isolate the map counters, a separate World trial alternated between the old full scan and the new index at 1,008 identical simulation states. Both agreed on the checked results. The new calculation averaged 1.976 ms compared with 2.040 ms for the full scan. It performed worse on days six and seven, when the index had more active threats to visit. Index maintenance in the simulation is outside this measurement.

[Paired samples](trials63.txt) · [Same-state map statistics](routecost.txt)

### Reproduce locally

Extract both source archives. Use a JDK, Python 3 and Bash. From the 6.3 source directory, replace the paths below with the extracted 6.2 source and the repository launch directory.

```sh
kit=/path/to/launch
previous=/path/to/6.2.0
bash "$kit/aftershock.sh" "$previous" > samples.txt
python3 "$kit/summary63.py" samples.txt
bash "$kit/routes63.sh" "$previous"
javac -cp build/test -d build/test "$kit/Endurance.java" "$kit/Openings.java"
java -Xmx128m -cp build/test com.instantaxtion.zombiesandbox.Openings
for map in S12 WORLD
do
    java -Xmx128m -cp build/test com.instantaxtion.zombiesandbox.Endurance "$map"
done
```

The comparison checks repeatability within each version. Rows list release, tick, traveling groups, CPU ms per tick, p95 CPU ms per two ticks, population hash, affected sites, next risk site and cross-border groups. The paired JVM uses two class loaders with a shared 256 MiB heap. Both source directories need writable build folders.

## Android playback

The Android 15 emulator installed 6.3.0 over 6.2.0, restored saves, opened Outbreak recipes and Run archive, and ran Florida at ten days per minute with 100,000 manually placed zombies. Six screenshots passed checks for blank frames and missing color layers. These checks cannot identify every label collision or animation defect.

| SwiftShader stress run, about 110 seconds | 6.2 | 6.3 |
| --- | ---: | ---: |
| Frames reported by Android | 1,099 | 1,763 |
| Approximate frames per second | 10 | 16 |
| Median frame time | 113 ms | 81 ms |
| 95th percentile frame time | 150 ms | 129 ms |
| Frames flagged as janky | 100% | 97.33% |

These are individual [6.2](https://github.com/InstantAxtion/Zombie-city/actions/runs/51146913164) and [6.3](https://github.com/InstantAxtion/Zombie-city/actions/runs/51167248768) runs on hosted software graphics. The maps reached different outbreak states. Presented frames can repeat the last completed display list while the worker owns the simulation. Rendering still missed the target in this test. No physical Samsung frame timing, battery or sustained thermal measurements were available.

The separate Android simulation benchmark seeded one million zombies for 576 steps. Florida averaged 0.94 ms per step with a 2.37 ms p95. World averaged 2.69 ms with a 6.80 ms p95. This shorter test excludes the screen and follows a different outbreak from the seven-day host comparison.
