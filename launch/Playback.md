# Breaking Point · Watching the outbreak

[Get 6.2.0 for Android](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v6.2.0/ZombieCity-6.2.0.apk)

## A first run in Miami

1. Start Florida and press Play. Choose 1,000 zombies for Miami. You can also start with no zombies to see ordinary travel.
2. Tap the speed control and choose **Story pace**. Quiet stretches pass at a target of five game days per minute. During a fresh dispatch the target drops to ten game minutes per second for 4.5 seconds. A cooldown gives the clock room to advance during heavy fighting. Select any fixed speed to leave Story pace.
3. Look for movement toward populated places and signs of rescue or defense. Zoom in to separate nearby routes. **Explore → Watch → Lifelines** emphasizes the relief network.
4. Tap a headline to pause and read that moment. **Reports → City dispatches** lets you compare outcomes, follow evacuations or look for comebacks. A story records local counts at the time of the update. The map can have moved on by the time you open it.
5. To keep tabs on one place, pin it in **City watch**. Fast-forwarding to a local change leaves your camera in place.

The dispatch archive follows up to 16 locations and keeps the opening and up to 13 more updates per place. A full archive can retire older stories. It prioritizes the starting location. It does not create outbreaks, move units or change infection odds.

## Choosing a refresh target

Open **Settings → Performance**. Balanced targets 30 frames per second during fast playback. Smooth targets 60 and Battery targets 15. Slow clock speeds can refresh less frequently. Drag and zoom gestures are independent of these targets. Actual rates depend on the device and simulation load.

The rolling readout samples up to 240 live frames. Drawing covers the main thread building the screen. Waiting measures time spent taking the simulation back from its worker. Neither includes the GPU finishing a frame. The p95 helps distinguish occasional expensive frames from the average.

## Performance checks

Four paired seven-day runs per map used the extracted 6.1.0 and 6.2.0 Java sources. The table gives average simulation thread CPU milliseconds per five-minute game tick, including session observers and a map statistics update every two ticks. The 6.2 session includes dispatches. Both sides use the same map statistics calculation extracted from the 6.1 view. This host comparison excludes Android drawing, input, audio, thread handoff and file I/O.

| Map and period | 6.1.0 | 6.2.0 | Change in CPU time |
| --- | ---: | ---: | ---: |
| Florida, full week | 1.365 ms | 1.425 ms | +4.4% |
| Florida, days 5–7 | 1.270 ms | 1.345 ms | +5.9% |
| World, full week | 5.725 ms | 4.741 ms | −17.2% |
| World, days 5–7 | 6.019 ms | 4.660 ms | −22.6% |

The largest benefit appeared when the World run had tens of thousands of groups in transit. Florida cost about 0.06 ms more per tick across the full week. Individual runs vary with JIT compilation and machine load. Only one opening per map was tested here. These results do not predict phone frame rates or battery life.

The runs use seed 1006. Miami starts with 10,000 manually placed zombies. World uses Hidden Carriers with 20,000 zombies in each of 50 hubs. Order alternates each day and each trial. Each pair runs in one JVM with two class loaders and a shared 256 MiB heap. At each daily checkpoint both versions agreed on the totals hash, traveling group count, number of affected sites, next destination at risk and cross-border trip count.

Separate [daily save checks](WorkerWeek.java) used a 128 MiB Java heap for each run. At the end of day seven the World session had 95,158 groups traveling. Both seven-day runs reopened after every daily save, with matching live totals and the same daily results as 6.1.0. This heap size covers the host simulation only.

### Repeat the paired check

Extract both releases in separate folders. Run the following inside the extracted 6.2.0 folder with a JDK, Bash and Python 3. Both source folders need writable build directories. The timing script compiles test classes and does not edit the sources.

```sh
bash /path/to/launch/timing.sh /path/to/extracted-6.1.0 > results.txt
python3 /path/to/launch/summarize.py results.txt
```

[Raw paired samples](replicates.txt) include the release, tick, trips, mean CPU ms per tick, p95 CPU ms per two-tick batch, totals hash, affected sites, next risk index and cross-border trip count. See [Observe.java](Observe.java) and [Compare.java](Compare.java) for the measured code.

## Android 15 stress test

The [release check](https://github.com/InstantAxtion/Zombie-city/actions/runs/51146913164) installed 6.2.0 over 6.1.0, restored games, opened City dispatches and ran Florida at the fastest fixed speed with 100,000 zombies placed by the test. The separate 576-step simulation benchmarks with one million seeded zombies averaged 1.07 ms for Florida and 2.95 ms for World. Their 95th percentiles were 2.52 ms and 7.02 ms.

**Rendering is still a concern.** Android gfxinfo counted 1,099 frames over approximately 110 seconds during the Florida stress run, about 10 FPS. It flagged all 1,099 frames as janky. Median frame time was 113 ms and p95 was 150 ms. This emulator uses SwiftShader software graphics on a hosted runner. We have no paired 6.1 graphics baseline or physical phone measurement. The simulation timings alone cannot establish smooth playback.

[Early Florida](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v6.2.0/florida.png) · [City dispatches](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v6.2.0/dispatch.png) · [Late outbreak](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v6.2.0/late.png)
