# Last Stand · Zombie City Atlas 7.1.0

[Signed Android APK](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v7.1.0/ZombieCity-7.1.0.apk) · [Source archive](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v7.1.0/ZombieCitySandbox-7.1.0-source.zip) · [Android and packaged tests](https://github.com/InstantAxtion/Zombie-city/actions/runs/51485577258)

Start a new map for a full report. Previous saves retain existing positions and prior evacuation totals. The detailed breakdown begins at the upgrade. The signed Atlas app and Classic 3.8 are separate installations.

## Try the same outbreak two ways

Choose Florida and start in Miami. Place 1,000 zombies. After a simulated hour, pause and add 14,000 at the same place. Try another fresh start with 15,000 there at once. These runs give the first patrols different amounts of time to warn the rest of the city. You still choose every placement. Bites and infected passengers can spread the infection.

Tap **Reports** as the situation changes to see the selected town's readiness and ammunition. Look for an hour-long hold, a repelled attack or a remaining community in the headline strip. Tap a headline to visit the report. The camera stays where you put it.

## Who holds and who gets out

* A reported attack or incoming column can give nearby towns time to prepare. Readiness and electricity affect the time to set up. Newly attacked towns usually need longer than warned towns. Police and Guard positions consume personnel and ammunition from existing stocks.
* A staffed roadblock slows the approach. Zombies delayed on the other side stay in the simulation and may change direction. Fatigue, shortages and the size of the crowd can break the defense.
* Armed patrols can shelter civilians. Guard detachments and regional screening policies can hold infected travelers back. Their infection deadlines continue. A screening attempt can involve someone who was already refused boarding.
* **Run report** records the most zombies stopped while defending civilians, a longest stretch of fighting and the final five-minute losses. The largest simultaneous loss group supplies the location. The latest regional change expires after three simulated hours. Ending records survive the rolling history.
* **Defense and evacuations** separates healthy arrivals, infected arrivals and travelers who had turned by arrival. It also shows whether each destination remains populated. Each passenger counts once per completed trip. After groups merge, individual survival cannot be traced.

## Two placements in Miami

This test uses the placement totals from a Florida game. Its original random seed and the exact times and locations of the additional placements were unknown. Both releases use the same eight test seeds, the standard rules and the two-placement example above. Each trial stops at full containment, civilian extinction or 21 days. Game time begins at D1 00:00.

| Seed | 7.0.1 | 7.1.0 | Civilians left in 7.1.0 |
| ---: | --- | --- | ---: |
| 1 | No civilians D20 00:05 | Contained D1 08:55 | 23,331,044 |
| 2 | No civilians D19 07:30 | Contained D1 05:50 | 23,343,976 |
| 3 | No civilians D20 01:35 | Contained D1 09:45 | 23,330,986 |
| 4 | No civilians D19 03:00 | Contained D1 05:50 | 23,343,713 |
| 5 | No civilians D18 16:55 | No civilians D20 01:50 | 0 |
| 6 | No civilians D19 23:25 | Contained D1 06:50 | 23,339,804 |
| 7 | No civilians D19 18:50 | No civilians D21 03:05 | 0 |
| 8 | No civilians D19 14:35 | Contained D1 12:00 | 23,316,528 |

These eight paired trials illustrate different possible outcomes. They cannot tell you the general survival odds. Containment was often quick once defenders stopped the initial spread. Large escaping outbreaks are still dangerous.

[Old runs](71/baseline.txt) · [New runs](71/split.txt) · [Simulation driver](71/Survival71.java) · [Final loss and passenger accounting](71/finals.txt) · [Checks](71/Final71.java)

In seed 7, the final 64 turns included 19 people still traveling. Of 14,455,855 evacuation arrivals during the entire simulation, 13,932,827 were healthy, 16,046 were still infected and 506,982 had already turned. The test checked the breakdown against the evacuation count after every step, then matched the last losses to the preceding civilian total.

## One placement in five cities

Eight fresh seeds per city, 15,000 zombies placed immediately and 72 simulated hours. The table counts trials with civilians still at the specific starting site at the end. Sections of a large city can have different outcomes, and residents may have moved.

| Opening site | 7.0.1 | 7.1.0 |
| --- | ---: | ---: |
| Jacksonville | 0 / 8 | 2 / 8 |
| Tampa | 0 / 8 | 1 / 8 |
| Orlando | 0 / 8 | 2 / 8 |
| Key West | 8 / 8 | 8 / 8 |
| Miami | 0 / 8 | 2 / 8 |

[7.0.1](71/cities701.txt) · [7.1.0](71/cities.txt) · [Driver](71/Cities71.java)

## More checks

* All 298 maps ran for 24 hours before placement, then each ran a separate six-hour session from one confirmed opening. None generated a spontaneous outbreak. [Map records](71/manual.txt)
* Daily save and restore checks covered 30 days each in [Florida](71/long-S12.txt) and [World](71/long-WORLD.txt), with hourly accounting checks and a 128 MiB JVM heap. Florida contained the outbreak on the first day and continued with 23,319,992 civilians. World still had 7,036,883,219 civilians and 835,361,184 zombies after 30 days. [Endurance test](71/Endurance.java)
* [Opening book results](71/openings.txt) and [Miami balance matrix](71/miami.txt) cover alternative rules and starting sizes. All four additional [100,000-zombie openings](71/large.txt) ran to zero civilians. Late survival after widespread collapse remains difficult.

## Performance

A seven-day workload was run twice per map on a host JVM, alternating the build that ran first each day. The mean thread CPU time per tick included a map statistics update every two ticks. These timings exclude Android drawing.

| Map and opening | 7.0.1 | 7.1.0 |
| --- | ---: | ---: |
| Florida, 10,000 in Miami | 3.683 ms | 0.980 ms |
| World, 1 million across 50 hubs | 7.841 ms | 5.235 ms |

**These are different amounts of work.** In the Florida sample, the 7.1 defense contained the outbreak before the first day ended. World finished day seven with 9,434 traveling groups on 7.1.0 versus 37,882 on 7.0.1. Some local checks ran concurrently. Do not interpret the differences as a general engine speedup or a phone FPS estimate. [Raw timings](71/timings.txt) · [Workload](71/Observe.java)

### Android 15 playback

[Android test run](https://github.com/InstantAxtion/Zombie-city/actions/runs/51485577258) · [Run report](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v7.1.0/outcome.png) · [Florida front](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v7.1.0/fronts.png) · [World map](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v7.1.0/reports.png)

Both builds ran on the same virtual Pixel 5 at 1080 × 2340, two CPU cores, 3 GiB of memory and software graphics. Each 45-second sample used a fresh Florida map with 100,000 zombies in Miami at 10 simulated days per minute. Random seeds and events differed. The frame rate is the Android gfxinfo frame count divided by the sampling time.

| Metric | 7.0.1 | 7.1.0 |
| --- | ---: | ---: |
| Frames in 45 s | 542 | 547 |
| Approximate frames per second | 12.0 | 12.2 |
| Janky frames | 97.79% | 97.44% |
| Median / 95th percentile frame time | 200 / 250 ms | 200 / 200 ms |
| App memory (PSS) | 43.0 MiB | 41.2 MiB |

Playback remained choppy on the software emulator. The measurements do not establish a meaningful frame rate improvement. A longer 7.1.0 sample reached 47.6 MiB PSS. Physical phone performance, battery use and thermal throttling remain unverified.

Separate simulation timings with one million zombies over 576 measured steps averaged 0.99 ms in Florida and 1.03 ms on World. The corresponding 95th percentiles were 2.42 ms and 3.16 ms. These exclude rendering.

The in-place upgrade restored a 7.0.1 save at tick 2,184. Fresh Florida and World saves reloaded at ticks 35 and 14. Live reporting advanced from tick 19 to 23. Android automation opened Defense and evacuations and found its Run report return control. The evacuation screenshot caught the map during the transition, so it cannot confirm the panel layout.

## Repeat the checks

Use JDK 17, Python 3 and Bash. Extract 7.1.0 and 7.0.1 separately. In the 7.1.0 directory, set the directories and run the following commands. The CPU script compiles test code in each project.

```sh
kit=/path/to/launch/71
old=/path/to/7.0.1
pkg=com.instantaxtion.zombiesandbox
bash test.sh
java -Xmx128m -cp build/test "$pkg.BalanceTest" full
bash "$kit/perf71.sh" "$old"
for root in . "$old"; do
  (cd "$root"
   javac -cp build/test -d build/test "$kit"/{Survival71,Cities71}.java
   java -Xmx128m -cp build/test "$pkg.Survival71" 21 -15000 1 2 3 4 5 6 7 8
   java -Xmx128m -cp build/test "$pkg.Cities71")
done
javac -cp build/test -d build/test "$kit"/{Final71,Manual701,FirstDay,Endurance}.java
for check in Final71 Manual701 FirstDay;do
    java -Xmx128m -cp build/test "$pkg.$check"
done
for map in S12 WORLD;do
    java -Xmx128m -cp build/test "$pkg.Endurance" "$map"
done
python3 "$kit/summary71.py"
```

The last command verifies the published tables. For timings on your phone, select Settings → Performance → Measure next playback. Play a large outbreak, pause, then return to Performance.
