# Zombie City Atlas 7.0.1 · Playback and route checks

[Download the signed APK](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v7.0.1/ZombieCity-7.0.1.apk) · [Source](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v7.0.1/ZombieCitySandbox-7.0.1-source.zip) · [How to play](FaultLines.md) · [GitHub tests](https://github.com/InstantAxtion/Zombie-city/actions/runs/51423968111)

Install the latest APK directly over Atlas. For the new patrol distribution, choose a fresh map. Existing saves keep their staffing. There is no need to install 7.0.0 first. Classic remains separate.

## What changed since 7.0.0

* A steady, zoomed-out map can switch to a smaller terrain and movement layer after 24 slow frames. Text, buttons and location labels keep the display resolution. The game tries the smaller layer only on large, busy overviews running at accelerated speed. It returns to full resolution when you move the map, pause or change to detailed views. If the trial itself gets more than 8% slower, the game abandons it for that view.
* The background used to be filled twice under the map. The board now draws its background only above and below the map. The new cache uses native terrain up to 2.1 million pixels. Heat textures fit the viewport. Street scenes are composed on a small canvas. Extra terrain buffers can cost memory on larger screens.
* An emergency vehicle uses the free-flow travel time to rule out roads that cannot improve its arrival time. Active road closures, congestion, borders and infrastructure damage still apply. The clock targets and the number of people, responses and trips simulated are unchanged.

## Android comparison

| APK | Frames | Approx. FPS | Janky frames | Median / p95 frame | PSS |
| --- | ---: | ---: | ---: | ---: | ---: |
| 7.0.0 | 306 | 6.8 | 96.73% | 350 / 400 ms | 35.4 MiB |
| 7.0.1 | 354 | 7.9 | 98.02% | 300 / 350 ms | 42.4 MiB |

The patch rendered **15.7% more frames** in this run. The [earlier comparison with 6.4](FaultLines.md#android-playback-and-upgrade) showed a regression in 7.0.0. The virtual machine and the random outbreaks differ between jobs. Comparing 6.4 against 7.0.1 across these jobs would be unreliable.

The same Android 15 virtual phone ran 7.0.0 and then upgraded to 7.0.1. Both runs started fresh statewide maps, placed 100,000 zombies in Miami, selected 10 days per minute and measured 45 seconds. The scripts used fresh random seeds, so the action was similar but not identical. The FPS estimate divides rendered frames by 45. PSS is one memory sample per window. The emulator used two virtual CPUs, a 1080 × 2340 display and software graphics. These measurements do not predict performance, battery life or thermal limits on a physical phone. Audio state was checked with audio output disabled. No listening test was possible.

The [Android script](https://github.com/InstantAxtion/Zombie-city/blob/zcs-v7.0.1/smoke.sh) requires functional checks, portrait screenshots and at least as many frames as the preceding version in this run. A single comparison can still be affected by scheduling and simulation variance.

**Playback is still the main limitation.** Android reported more jank in percentage terms even though the APK presented more frames. The median rendering interval from IssueDrawCommandsStart to SwapBuffers fell from 147.00 to 111.81 ms, while the interval from DrawStart to SyncQueued rose from 4.44 to 13.90 ms in the last 120 samples of each window. Recording more on the CPU can cost time and memory. Neither build reached the balanced 30 FPS target. The 7.0.1 extended sample recorded 880 frames and 48.1 MiB PSS after roughly 113 seconds. The screenshots at the ends of the short and extended windows show day 5 at 08:40 and day 13 at 09:40, about eight simulated days in 67 seconds. The accelerated clock fell behind its 10 day/minute target on this emulator.

The in-app one-million-zombie benchmark excludes rendering. Across 576 timed simulation steps, Florida averaged 1.21 ms with a p95 of 3.20 ms. World averaged 2.16 ms with a p95 of 5.86 ms.

The release APK restored the 7.0.0 Florida save at tick 1,727. New saves restored at tick 30 for Florida and tick 12 for World. Live reports advanced from tick 18 to tick 22 with the tray open. The UI run logged 116 text-targeted taps. Nine portrait screenshots passed programmatic checks and were reviewed visually. The event labels can still obscure part of a busy front.

[Menu](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v7.0.1/menu.png) · [Quick setup](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v7.0.1/setup.png) · [Settings](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v7.0.1/settings.png) · [Live tray](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v7.0.1/live.png) · [Road journal](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v7.0.1/dispatch.png) · [Florida](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v7.0.1/florida.png) · [World](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v7.0.1/reports.png)

| [Day 5](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v7.0.1/fronts.png) | [Day 13](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v7.0.1/late.png) |
| --- | --- |
| ![Polk recovering as the outbreak spreads](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v7.0.1/fronts.png) | ![The front reaches the Florida panhandle](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v7.0.1/late.png) |

## How the simulation held up

* [All 298 maps](manual701.txt) ran for 24 simulated hours with no manual placement. Each map remained free of infection and the simulation clock kept running. Each was then restarted from a confirmed recipe and ran for six hours, including the time after containment. Four were contained within those six hours. None restarted. Only one suggestion was sampled per map, so this measures the placement rules, not a containment probability.
* [The 12 openings](openings70.txt) were replayed to containment or the first day. [Miami](source-miami.txt) was sampled at nine placement sizes with eight seeds each. All 72 Miami trials matched their 7.0.0 results for starting patrol size, peak zombies, end-of-test zombies and carriers, local combat minutes, maximum troops present and test duration.
* [Route comparisons](routes701.txt) covered 1,320 paired searches in Florida, Indonesia and World with traffic, power, border and closure changes. Costs, next hops and the search order matched. Across [three isolated trials](routing-cpu.txt) the Florida responder searches used 14.5% less thread CPU time in total. These timings only include the warmed responder searches. The two smaller batches test correctness alone.
* With a 128 MiB JVM heap, both [Florida](long-S12.txt) and [World](long-WORLD.txt) completed 30 simulated days each, including hourly conservation checks and daily save and restore cycles. Every line of both 30-day logs matched 7.0.0. Florida ran out of civilians by the day 18 checkpoint. World still had 3,145,225,030 living on day 30. These were two individual runs.

![Which Miami openings stayed active, with gold dots for the Guard](miami.svg)

## Simulation thread CPU time

Mean simulation thread CPU milliseconds per tick, excluding Android rendering.

| Workload | 6.4.0 | 7.0.0 | 7.0.1 | Change from 6.4.0 | Change from 7.0.0 |
| --- | ---: | ---: | ---: | ---: | ---: |
| Florida, days 1–7 | 2.763 | 3.160 | 3.307 | +19.7% | +4.6% |
| Florida, days 5–7 | 1.771 | 2.950 | 2.765 | +56.1% | −6.3% |
| World, days 1–7 | 12.533 | 9.743 | 9.484 | −24.3% | −2.7% |
| World, days 5–7 | 10.750 | 8.026 | 8.226 | −23.5% | +2.5% |

The two 7.0 builds produced matching daily population hashes, exposed site counts, traffic counts, next risk and crossings. Florida still costs more than 6.4.0 in this workload. The search improvement does not translate to a consistent improvement in the total cost of all simulation systems.

A separate [four-trial Florida comparison](quiet701.txt) ran after other local test jobs stopped. The 7.0.0 and 7.0.1 averages were 3.331 and 3.441 ms per tick (+3.3%). Individual trial changes ranged from −0.8% to +9.1%. Days 5–7 were 20.1% slower in this repeat, reversing the direction of the three-way sample. The patch should not be treated as a general Florida simulation speedup. [Repeat script](florida701.sh)

Three trials covered each map for seven days in three releases. The first build rotated each day and trial. Florida used 10,000 zombies at Miami, while World started with one million at 50 hubs under Hidden carriers. The clock advanced two ticks before each map statistics refresh. Some host checks ran concurrently. Timing varies with host load, JIT compilation and the simulated events. Separate 6.4 and 7.0 outcomes mean their workloads differ.

[All daily observations](three-way.txt) · [Test runner](compare701.sh) · [Driver](Compare701.java) · [Verification](summary701.py)

## Reproduce the extra tests

On a machine with Bash, Python 3 and JDK 17 or newer, extract the three release sources to separate directories. Change to the 7.0.1 project. Set the paths below to the release branch's launch folder and the two older projects. Allow local build files in each project.

```sh
kit=/path/to/launch
v64=/path/to/6.4.0
v70=/path/to/7.0.0
bash test.sh
java -Xmx128m -cp build/test com.instantaxtion.zombiesandbox.BalanceTest full
bash "$kit/verify701.sh"
bash "$kit/compare701.sh" "$v64" "$v70" > three-way.txt
bash "$kit/florida701.sh" "$v70" > quiet701.txt
cp "$kit/summary701.py" .
python3 summary701.py
```

The verification script checks [search equivalence](Check.java) against the [7.0.0 algorithm](OriginalRoutes.java), [manual placement](Manual701.java), all openings and a 30-day save exercise on both maps. It compares the latter two outputs with the reference logs in the kit.
