# Zombie City Atlas 7.0.0 · Fault Lines

[Android APK](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v7.0.0/ZombieCity-7.0.0.apk) · [Source zip](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v7.0.0/ZombieCitySandbox-7.0.0-source.zip) · [Checksums and screenshots](https://github.com/InstantAxtion/Zombie-city/releases/tag/zcs-v7.0.0)

[7.0.1 performance patch](Playback701.md) · [Download the updated APK](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v7.0.1/ZombieCity-7.0.1.apk)

**Use a fresh map for the new patrol distribution.** The APK updates the signed Atlas app on Android 8 and newer. Classic 3.8 remains separate. Existing saves retain the positions of their original responders. Locations from old saves start at neutral readiness.

## Three ways to play

From the title screen tap **Choose your first outbreak** or, if you already have a save, **Opening book**. A preview never starts an outbreak. Confirm the placement you want, then tap Play. No waves or automatic camera moves. Infection can spread through bites and travelers.

| Start | What to watch |
| --- | --- |
| **Jacksonville · Patient zero** | One zombie in a river city. Watch carriers move while the streets seem quiet. Try Fresh seed to see how easily a different patrol contains it. |
| **Miami · Breaking point** | Start with 2,500. Watch the local patrol, the first reinforcements and the Guard. Compare the result with Roll another outcome in the run report. |
| **Surprise me** | Preview a place on your loaded map. The generator looks for crossings, rail stops, commuter hubs, remote settlements and regional stations. Inspect the rules and choose whether to place anything. |

For a blank map select **Start Florida**, **Start World** or **Choose map**. Use Find to choose a location. Play opens Quick setup while the map is clear. You can watch ordinary travel with zero zombies or set a quantity. Pause to access the brush during playback.

## Watch without giving orders

* **Reports** during playback keeps the clock running. Tap a town to switch the live readout. Close dismisses the tray. All reports or Explore opens detailed screens and pauses time.
* **Watch** includes City journeys for road evacuees, Last lights for late survivors and Parallel worlds to compare alternative futures without changing the live game. City journeys follows population groups. It cannot identify individuals after they merge into the population.
* **Response** shows the current defense, fallback routes, medical calls and relief efforts. Blue marks police, gold marks troops. Supplies, fatigue, local readiness and arriving reserves can change a defense. Hordes can follow evacuation routes or try a less defended neighboring location.
* **History** combines the replay and incident timelines. **Data** shows the hourly chart, travel, losses and comparisons. The archive prefers other runs from the same location and starting quantity. Check the elapsed time and any additional placements when comparing outcomes.
* **Story pace** slows for a dispatch and eases back up afterward. Fixed speeds keep their own targets. The clock pauses once when no civilians remain. Resume to watch the aftermath.
* **Settings** groups sound, map and help. Performance includes a local playback sample and a separate simulation benchmark. Updates checks GitHub and requires Android approval to install a downloaded package.

## What the map represents

Populations are grouped at 1,728 Florida and 8,003 World locations. The map uses generalized geography. Additional ferry links are inferred from coastlines, so crossings can be approximate. Personnel, territorial fronts and vehicle groups are gameplay models. The map selects significant movements to keep the screen legible. The street strip is a symbolic view of the selected location.

## Verification

[Packaged simulation and Android checks](https://github.com/InstantAxtion/Zombie-city/actions/runs/51420320063)

### Duration and saves

Two 30-day JVM sessions used 128 MiB heaps, advanced the clock through 8,640 steps apiece, verified accounting hourly and serialized and reopened every day. They were deliberately driven beyond any automatic pause. The Florida run started with 10,000 in Miami and had no civilians by the day 18 checkpoint. World began with one million at 50 hubs under Hidden carriers and ended day 30 with 3,145,225,030 living. These are individual scenarios. Neither predicts an average outcome.

Two previous-version checkpoints restored at tick 576 and matched a fresh serialization through 36 more steps. An additional 16-day Florida run compared three restored states with uninterrupted play for 103 steps each. The large-quantity test placed 500 groups of one billion and checked 72 simulation steps. That test covers grouped arithmetic and conservation only, with no Android display or touch input.

[Florida](long-S12.txt) · [World](long-WORLD.txt) · [Stress log](stress70.txt) · [Endurance](Endurance.java) · [Upgrade](Upgrade70.java) · [Stress](Stress.java)

### What changed in Miami

![Miami containment and Guard presence in eight paired starts at each of nine sizes](miami.svg)

The standard Miami test uses nine quantities with seeds 1–8 at each quantity. Each session advances for up to one simulated day, ending earlier if there are no zombies or carriers. Both releases use the same sites and seed numbers. Changed simulation rules can still produce different decisions.

| Starting zombies | Contained in 6.4 | Contained in 7.0 | Troops in Miami, 6.4 → 7.0 | Median local combat minutes, 6.4 → 7.0 |
| ---: | ---: | ---: | ---: | ---: |
| 1 | 8 | 8 | 0 → 0 | 72.5 → 105 |
| 1,000 | 8 | 7 | 0 → 3 | 115 → 160 |
| 1,250 | 8 | 6 | 0 → 5 | 135 → 180 |
| 1,500 | 7 | 6 | 1 → 8 | 137.5 → 212.5 |
| 2,000 | 2 | 4 | 1 → 8 | 1,357.5 → 1,010 |
| 2,500 | 3 | 2 | 2 → 8 | 1,322.5 → 1,400 |
| 3,000 | 0 | 2 | 3 → 8 | 1,365 → 1,405 |
| 5,000 | 0 | 2 | 3 → 8 | 1,422.5 → 1,422.5 |
| 10,000 | 0 | 0 | 5 → 8 | 1,405 → 1,432.5 |

At each five-minute step, the test counts local combat when defenders and zombies remain in Miami and the attack is active. Minutes are cumulative and can include separate fights. Troop presence means the Guard was recorded at that location at least once. The starting site had 2,853 police in 6.4 and 38–44 in 7.0 across the sampled seeds. A separate check verifies county personnel totals.

**15 of 72** runs peaked strictly between 2,500 and 556,962 active zombies statewide. None of the 6.4 runs in this sample did. Many starts still converge, especially at either extreme. Only one of 48 additional single-zombie starts in six other Florida cities remained active through the first day. Jacksonville's seed 2 is available in the opening book so you can reproduce it. Handpicked openings intentionally illustrate possibilities. They do not predict the likelihood of survival.

[6.4 sessions](baseline-miami.txt) · [7.0 sessions](source-miami.txt) · [Independent 7.0 engine check](miami70.txt) · [Six other cities](singles70.txt) · [Twelve handpicked starts](openings70.txt)

### Paired simulation cost

Mean simulation thread CPU milliseconds per tick, including a map statistics refresh after each pair of ticks. Four seven-day trials used the same host, with the version running first alternating by day and trial. Trials 0 and 1 overlapped other checks on the computer. Trials 2 and 3 ran with those jobs stopped. Each version produced matching daily hashes and travel counts across its own repeats.

| Map | 6.4 | 7.0 | Change |
| --- | ---: | ---: | ---: |
| Florida, days 1–7 | 2.880 | 3.393 | +17.8% |
| Florida, days 5–7 | 2.038 | 3.276 | +60.7% |
| World, days 1–7 | 9.623 | 7.594 | −21.1% |
| World, days 5–7 | 8.355 | 5.610 | −32.9% |

Florida used 10,000 zombies in Miami. World used one million across 50 hubs with Hidden carriers. Both used seed 1006. The second pair of trials alone measured +18.6% in Florida and −22.3% on World. These costs cover the new rules and their consequences together. The outbreaks take different paths. For instance, day seven ended with 99,421 groups traveling on World in 6.4 and 37,882 in 7.0. The numbers exclude Android drawing and do not predict device frame rates.

[Paired results](trials70.txt) · [Comparison driver](Compare70.java) · [Workload](Observe.java) · [Summary and consistency checks](summary70.py)

### Investigating the Florida slowdown

A separate Java Flight Recorder sample covered Florida on days five through seven. The busiest application methods in the 7.0 sample were the route search queue and expansion of neighboring roads. Together, Routes.offer and Routes.advance accounted for 372 of 1,780 application samples, compared with 65 of 1,003 samples in 6.4. The game now sends many more responder groups to contested sites. This is a place to investigate for future optimization. Samples identify where time was spent, without proving how much of the slowdown each method caused.

[6.4 profile](baseline-late.txt) · [7.0 profile](source-late.txt) · [Sampling driver](LateFlorida.java)

### Repeat the checks

Use a JDK 17 or newer with Flight Recorder, Python 3 and Bash. Extract the source for each release to a separate writable directory. In the 7.0 folder set the paths below. The comparison harness compiles both source trees. Its output includes each day’s tick, number of groups in transit, mean thread CPU milliseconds per tick, 95th percentile time per pair of ticks, population hash, exposed sites, next risk and cross-border group count.

```sh
kit=/path/to/launch
old=/path/to/extracted-6.4.0
pkg=com.instantaxtion.zombiesandbox
bash test.sh
java -Xmx128m -cp build/test "$pkg.BalanceTest" full
bash "$kit/faultlines.sh" "$old" > trials70.txt
for path in "$old" .
do
    (cd "$path"
     javac -cp build/test -d build/test "$kit/Miami70.java" "$kit/LateFlorida.java"
     java -Xmx128m -cp build/test "$pkg.Miami70"
     java -Xmx160m -cp build/test "$pkg.LateFlorida")
done
javac -cp build/test -d build/test "$kit"/{Endurance,One,FirstDay,Cadence,Stress}.java
for map in S12 WORLD
do
    java -Xmx128m -cp build/test "$pkg.Endurance" "$map"
done
for test in One FirstDay Cadence Stress
do
    java -Xmx128m -cp build/test "$pkg.$test"
done
python3 "$kit/summary70.py"
```

The final command validates the published data files in the kit. To compare your own timings, place your trials70.txt next to a copy of the script and the three Miami result files. Timings vary by host. The code and assets used for the Android release are in the source archive. The extra benchmark utilities live in this launch folder.

### Android playback and upgrade

[Android test script at release](https://github.com/InstantAxtion/Zombie-city/blob/zcs-v7.0.0/smoke.sh) · [Launch](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v7.0.0/menu.png) · [Live reports](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v7.0.0/live.png) · [Florida fronts](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v7.0.0/fronts.png) · [Aftermath](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v7.0.0/late.png) · [World](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v7.0.0/reports.png)

One GitHub Actions run used the same Pixel 5 profile for both APKs, with Android 15, two virtual CPUs, 3 GiB RAM, 1080 × 2340 pixels and software graphics. Each run started a new Florida map with 100,000 zombies in Miami and selected 10 days per minute. After resetting Android gfxinfo counters, the script waited 45 seconds and sampled frames and memory. Approximate FPS uses the rendered frame count divided by 45. Separate starts have different seeds, and events vary between versions.

| Version | Frames | Approx. FPS | Janky frames | Median / p95 frame time | Total PSS |
| --- | ---: | ---: | ---: | ---: | ---: |
| 6.4.0 | 699 | 15.5 | 98.71% | 101 / 129 ms | 37.4 MiB |
| 7.0.0 | 567 | 12.6 | 97.53% | 150 / 200 ms | 36.0 MiB |

**Throughput regressed by 18.9% in this test.** The extended sample at about 111 seconds recorded 1,526 frames, 97.05% jank and 39.0 MiB PSS. Neither version achieved smooth playback in this environment. The tests check functional correctness and capture performance measurements. They do not enforce a minimum FPS.

The separate on-device simulation benchmark used 144 warm-up steps and timed 576 steps with one million zombies on each map. Florida averaged 0.71 ms per step with p95 of 1.81 ms. World averaged 1.03 ms with p95 of 2.83 ms. These numbers exclude drawing.

The signed APK updated 6.4 in place and restored its Florida save at tick 2,219. A new Florida save restored at tick 28. World restored at tick 11. Live reports advanced from tick 16 to tick 20 with the tray open. Additional checks covered setup, recipe previews and sharing, audio playback state, journeys, parallel simulations and international travel. The nine portraits show distinct fronts and a readable end state. Labels can still crowd active fronts in central Florida. The emulator used no audio output. Listening tests, thermal behavior, battery use and physical phone performance remain unverified.
