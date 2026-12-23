# Zombie City Atlas 6.4.0 · Crossroads

[Download for Android](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v6.4.0/ZombieCity-6.4.0.apk) · [Source archive](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v6.4.0/ZombieCitySandbox-6.4.0-source.zip) · [Release files and checksums](https://github.com/InstantAxtion/Zombie-city/releases/tag/zcs-v6.4.0)

Android 8 and newer. Install over the 6.3 Atlas app with the same signature. Zombie City Classic remains a separate app. Maps and simulation work offline. The optional GitHub updater verifies the package and still requires the Android installation prompt.

## Where to begin

On a first launch, tap **Choose your first outbreak**. If you already have a save, tap **Opening book**. Preview any starting point and change its rules before placing zombies. The map opens paused. Tap Play to start the clock.

Want a blank map? Tap **Start Florida**, **Start World**, or **Choose map**. Use **Find** to pick a location. Play lets you set the quantity, or you can watch ordinary travel with no zombies. Additional outbreaks always require manual placement. Infection can spread through bites and traveling carriers.

| Opening | What to watch |
| --- | --- |
| Miami · Slow burn | Time the first civilian departure and see if crews can hold the neighborhood. |
| Miami · Sprinters | Repeat Miami with the same seed and 1,250 zombies. Only the strain changes. |
| Key West · The long bridge | Follow travelers as they leave the islands. |
| Orlando · No roaming | Check how far infected travelers can carry the outbreak without roaming zombies. |
| Tampa · A fixed horde | Bites cannot spread infection. How long can the initial group last? |
| London · Departure gate | Inspect flight connections before the first carriers turn. |
| Tokyo · Rush hour | Compare the arrival of regional reserves with heavy traffic. |
| São Paulo · Mutual aid | Watch hospitals absorb the pressure from neighboring towns. |
| Lagos · Ground routes | Flights are disabled. Look for overland spread through border crossings. |
| Sydney · One contact | Place one zombie and watch the effect of a delayed report. |

## Follow the people who leave

1. Start the clock and open **Reports → City journeys**. Select **Play journey** to see the story unfold or step through the journal by hand.
2. Check **Living arrivals** and **Turned on the road**. The journal records road transfers in the simulation. It excludes commutes, flights and ambulances. Living arrivals can include carriers. The same person may make several journeys.
3. Open a linked place to see its current population. Pin it to City watch or return to your original view. The journal never takes control of the camera.
4. Select a different community and choose **Status → Follow its journeys** to start a second journal. Each journal keeps the opening and recent moments, up to 24 scenes linking five places. A new journal starts from the point the game begins observing it. Events from before an upgrade cannot be recovered.

The drawings are symbolic. The model combines travelers with local populations on arrival and does not assign permanent individual identities. Use **Save checkpoint** to keep the complete current simulation. A shared recipe reproduces only a single opening at midnight, including its rules and seed.

## Check your phone

Under **Settings → Performance**, tap **Measure next playback**. Play for a few minutes, pause and return to Performance. The report stays in memory until you close the app or record another sample. **Copy report** writes it to the clipboard. No report is uploaded.

For a useful comparison, use the same opening, zoom, speed and refresh target each time. The report counts fresh application draws and lists repeated display frames separately. It does not measure final GPU presentation. Slow clock settings intentionally redraw less often. Android battery percentages and thermal status reflect the entire device. Thermal status is available on supported Android 10+ devices. Under **Map details**, Reduce motion limits animated effects and disables inertial scrolling.

## Release checks

[Android 15 workflow](https://github.com/InstantAxtion/Zombie-city/actions/runs/51401486507)

The host suite checked 298 maps. All ten openings matched the bundled locations, produced the requested quantities and round-tripped through a share code. A 288-step Miami test tracked five linked locations, 10,328 living arrivals and 7,465 people who turned in transit. The simulation totals agreed with a run without journey tracking. The separate 576-step transit audit checked the optimized index against a full scan through border changes, closures, cordons, a save restore and extra placements.

### Long runs

Each 30-day session ran 8,640 steps on a host JVM with a 128 MiB heap and the simulation worker enabled. Population and responder accounting ran hourly. Each day the game serialized the whole session, reopened it, and checked totals and the recorded peak. All 60 daily checkpoints agreed with 6.3 for living population, zombies, active travel groups, isolated communities and completed deliveries. World reached 99,421 groups in transit at the day-seven checkpoint. The Android display and graphics allocations are outside this test.

[Florida results](florida64.txt) · [World results](world64.txt) · [Endurance test](Endurance.java)

### Paired CPU comparison

Four trials used both release archives on the same host. The version that ran first alternated by day and trial. Each version used its own observers and map counters. Daily population hashes, trip counts, affected sites, next destination at risk and cross-border counts matched. The numbers below are mean simulation thread CPU milliseconds per tick including a map statistics update after each pair of ticks. They exclude Android drawing, storage and worker handoff.

| Scenario | 6.3.0 | 6.4.0 | CPU time change |
| --- | ---: | ---: | ---: |
| Florida, days 1–7 | 3.424 ms | 3.291 ms | −3.9% |
| Florida, days 5–7 | 2.505 ms | 2.222 ms | −11.3% |
| World, days 1–7 | 15.287 ms | 12.667 ms | −17.1% |
| World, days 5–7 | 12.772 ms | 9.437 ms | −26.1% |

Both tests used seed 1006. Florida started with 10,000 zombies in Miami. The World opening used one million across 50 hubs under Hidden Carriers. Results depend on the workload and host. Compare versions within this paired test. Earlier release reports used different host conditions.

[Raw paired results](trials64.txt) · [Comparison driver](Compare64.java) · [Sample code](Observe.java)

### Repeat the checks

Extract both source archives to writable directories. Use Bash, Python 3 and a JDK. In the 6.4 source directory, set the two paths below and run the commands. The script compiles the tests in each folder. The paired run uses two class loaders sharing a 256 MiB heap.

```sh
kit=/path/to/launch
previous=/path/to/extracted-6.3.0
bash "$kit/crossroads.sh" "$previous" > samples.txt
python3 "$kit/summary64.py" samples.txt
javac -cp build/test -d build/test "$kit/Endurance.java"
for map in S12 WORLD
do
    java -Xmx128m -cp build/test com.instantaxtion.zombiesandbox.Endurance "$map"
done
```

### Android 15 results

The [release check](https://github.com/InstantAxtion/Zombie-city/actions/runs/51401486507) used the Android 15 AOSP image on a Pixel 5 emulator profile with software graphics, Vulkan disabled, two cores and 3 GiB of RAM. A Florida save created on 6.3 opened at tick 8 after the upgrade. The test previewed Slow burn, played a City journey, copied the playback report and reopened Florida and World saves. Classic remained installed alongside Atlas.

The built-in benchmark placed one million zombies across 50 sites. It timed 576 simulation steps following 144 warm-up steps, using elapsed time and excluding rendering.

| Map | Mean step | 95th percentile |
| --- | ---: | ---: |
| Florida | 0.73 ms | 1.87 ms |
| World | 2.04 ms | 5.37 ms |

**Rendering remains the main performance issue.** The Florida overview started with 100,000 zombies at 10 days per minute. Android recorded 1,422 frames in about 110 seconds, roughly 12.9 frames per second. Android flagged 97.05% of frames as janky. The median frame time was 125 ms and the 95th percentile was 150 ms. Process memory after the run was about 39 MiB PSS.

The 6.3 emulator recorded roughly 16 frames per second on the same scenario. That test used a different system image and graphics configuration, so these two runs cannot isolate the effect of the engine changes. Phone performance, battery drain and thermal throttling still need physical device measurements.

[Title screen](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v6.4.0/menu.png) · [City journeys](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v6.4.0/dispatch.png) · [Florida](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v6.4.0/florida.png) · [Day 19](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v6.4.0/late.png) · [World](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v6.4.0/reports.png) · [Settings](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v6.4.0/settings.png)
