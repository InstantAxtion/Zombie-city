# Zombie City Streets 8.0.0 playtest

[Android workflow and logs](https://github.com/InstantAxtion/Zombie-city/actions/runs/51498382348) · [Release](https://github.com/InstantAxtion/Zombie-city/releases/tag/zcs-v8.0.0) · [Trial results in CSV](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v8.0.0/openings.csv)

## What changes the outcome?

For a quiet neighborhood, use **Start quiet**. With nobody placed, the city stays uninfected. For the diner rescue, leave the settings on Mixed and 14. For a much more dangerous opening, try 100 at Market Square. You can also add separate groups behind the police line.

The table counts **outbreaks contained by two simulated minutes** at the crossing of your choice. Containment means no active walkers and no pending bites across the neighborhood. It does not mean that everyone escaped. No extra walkers were placed during these tests.

| Opening size | Mixed | Fast | Armored | People who turned across individual trials |
| ---: | ---: | ---: | ---: | ---: |
| 1 | 6 of 6 | 6 of 6 | 6 of 6 | 0 |
| 14 | 6 of 6 | 6 of 6 | 5 of 6 | 3–15 |
| 36 | 6 of 6 | 6 of 6 | 6 of 6 | 1–16 |
| 100 | 0 of 6 | 0 of 6 | 0 of 6 | 6–62 |

For each setting, seeds 80 through 85 rotated through the diner, market and beach twice. In the CSV the mode values 0, 1 and 2 correspond to Mixed, Fast and Armored. The district values 0, 1 and 2 correspond to diner, market and beach. Larger initial groups draw earlier military support. A group of 36 sometimes cleared faster than a smaller outbreak. Each cell contains just six observations. Outcomes beyond two minutes are unknown in unfinished trials.

## Simulation and persistence

* Three different ten-minute sessions each saved and restored ten times. They began with a quiet minute and had 194 manual placements spread across three groups. Identity, positions, counts, relationships, and ammunition were checked. In a separate test a mid-rescue save and its original simulation continued to matching states.
* The dense save test restored a cycle of 10,112 linked actors on a 96 MiB Java heap. This checks serialization depth and reference integrity. It tells us nothing about rendering that many people smoothly on a phone.
* An isolated host JVM measured 600 steps per group after warmup. With 14, 150 and 1,000 initial walkers the respective means were 0.031, 0.101 and 0.561 ms. The 95th percentiles were 0.020, 0.101 and 2.290 ms. The default step rate is 30 per second of simulation. Hardware, startup and scene differences affect these numbers.
* Running `bash test.sh` in the source directory repeats the simulation suite and writes `build/openings.csv`. A clean local APK rebuild from the source archive matched all 22 packaged files outside the signature data, including classes.dex and the art and audio resources.

## Android playback

The test runs on an Android 15 virtual Pixel 5 at 1080 × 2340 with two CPU cores, 3 GiB RAM and software graphics. The performance window excludes screen recording and screenshot readbacks. Frame count divided by sample length is an approximate display rate. It is separate from simulation timing.

The 14-walker rescue rendered 134 frames in a roughly 12-second sample, about **11.16 fps**. Android classified 96.27% of the frames as janky. Process memory (PSS) was 68.3 MiB at the sample. Playback on software graphics was choppy. This is a single virtual device run.

The Android check exercised the main menu and settings, started the diner crossing, opened Maya's story, used the brush to add 50 zombies, checked the run report and restored a nonzero simulation time after a forced process stop. It also visited Ocean Drive and Market Square, opened the overview, changed starting settings and confirmed the quiet opening had zero placed zombies.

## Release scope

The 8.0.0 APK installs as `com.instantaxtion.zombiesandbox.streets`. There is one daylight neighborhood with nine crossings, three choices of starting location and one local save. Repeated characters and storefronts use shared sprites. Ambulances take people to safety beyond the north map boundary. The simulation uses solid buildings. The menus and reports use native Android controls with a custom game view.

Physical phone performance, battery life, thermal throttling, hardware speaker output and future update installation were not tested. A new phone or tablet may show a different amount of each street. No minimum device frame rate is promised.
