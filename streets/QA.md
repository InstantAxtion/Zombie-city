# Zombie City Streets 8.1.0 Android playtest

[Android verification](https://github.com/InstantAxtion/Zombie-city/actions/runs/51503380745) · [Release](https://github.com/InstantAxtion/Zombie-city/releases/tag/zcs-v8.1.0) · [All simulation results](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v8.1.0/openings.csv)

## Install and save data

The Android test uses an Android 15 Pixel 5 virtual device, 1080 × 2340, two CPU cores, 3 GiB RAM and software graphics. It installs Atlas 7.1 and Streets 8.0, saves a running 8.0 street, upgrades the Streets APK in place and checks that Android still has Atlas installed. Streets 8.1 starts a fresh neighborhood. Launch the new app through its own icon. The Atlas 7.1 updater cannot install this Android package. The installation test uses Android Debug Bridge. It does not exercise browser permissions or the in-game network installer.

A local clean rebuild of the attached source archive reproduced all 35 APK payload entries byte for byte including classes.dex, resources, artwork and audio. Android signing metadata is excluded from this comparison. Use SHA256SUMS.txt to check the signed download.

## What to expect in the first two minutes

Each table cell counts outbreaks with **no walkers or pending bites** by 120 seconds of simulated play. One run per landmark and setting, 108 total. Seed 80 corresponds to Palm Diner, 81 to Market Square and so on in the order shown in setup, ending at Coral Court with seed 88. The three modes are 0 for Mixed, 1 for Fast and 2 for Armored. The test places each opening group once and stops at containment or the time limit. The same seeds reproduced the results on a second run.

| Starting walkers | Mixed | Fast | Armored | People who turned in a run |
| ---: | ---: | ---: | ---: | ---: |
| 1 | 9 of 9 | 9 of 9 | 9 of 9 | 0 |
| 14 | 9 of 9 | 9 of 9 | 8 of 9 | 0–2 |
| 36 | 9 of 9 | 7 of 9 | 7 of 9 | 0–4 |
| 100 | 5 of 9 | 4 of 9 | 0 of 9 | 1–12 |

The medics treated 41 bites across these runs. With one walker the defense was consistently successful. For a more dangerous opening, try 100 armored walkers. Outcomes after the two-minute limit are unknown. Nine samples per setting are too few to estimate a player's odds. Each landmark uses a different seed, so these trials cannot isolate the effect of geography.

## Simulation cost

I compiled the Java simulations from both release archives and ran the same Palm Diner placements on one Linux host. Each measurement covers seeds 0 to 4, with 150 warmup steps followed by 900 timed steps per seed at 30 simulation steps per game second. I first ran the 14 and 1,000 walker cases as JVM warmup. Timing excludes graphics, device input and sound. The city itself changes from 112 to 808 initial people, so the total workload increases considerably.

| Walkers added | Streets 8.0 mean | Streets 8.1 mean | Streets 8.1 p95 |
| ---: | ---: | ---: | ---: |
| 14 | 0.025 ms | 0.153 ms | 0.308 ms |
| 250 | 0.154 ms | 0.312 ms | 1.301 ms |
| 1,000 | 0.524 ms | 0.638 ms | 2.199 ms |

The larger city costs more CPU time per step at each size. These measurements cannot predict the frame rate on a phone. The included test.sh script has separate single-seed timing checks with 600 measured steps.

## Simulation checks

* All nine districts were tested without placements and with an opening group. Quiet play created no zombies. The tests check population accounting, travel on pavement, responder appearances and 4,096 distinct generated names.
* Two simultaneous incidents triggered separate roadblocks and sirens. A remote post stayed quiet. A field medic treated a patient while the ambulance was away. The mid-incident save and original simulation continued to matching states.
* Three ten-minute simulations each included three placements totaling 194 walkers and ten save and restore cycles. A separate 10,808-person linked save restored on a 96 MiB Java heap and a 256 KiB stack. This is a serialization test only.
* I also ran a 30-minute simulation with seed 81 and 250 walkers each at Palm Diner, the Guard Post, Pelican Pier and Firehouse Plaza over the first two minutes. The test restored the save every simulated minute and checked actor positions, ambulance occupancy, health, ammunition, population totals and the origin of all walkers every half second. All 30 restores succeeded. After 30 minutes 46 civilians were alive, 43 of them safely evacuated. No responders remained on duty. This was a simulation stress test without rendering.

## Android playback

The test opened the main menu, changed graphics quality and returned to Balanced. It started the diner rescue, pinned Maya Ortiz, opened her history, placed a group of 250, checked the report, saved, force-stopped the process and restored the active game. The saved directory still showed Maya as pinned. The test visited all nine landmarks, opened the whole-city view, changed the starting options and verified zero zombies placed at the quiet start. The run captured 24 images and an 11-second clip. No game crash or Android application unresponsive error was observed.

Each sample used the corresponding Android SurfaceFlinger layer frame count divided by the elapsed time. Samples lasted approximately 12 seconds and excluded recording, screen captures and UI inspection. PSS is the process memory reported by Android after each sample, including its share of shared pages.

| Test at Palm Diner | Layer frames | Playback FPS | Process PSS |
| --- | ---: | ---: | ---: |
| 8.0 with 14 placed | 148 | 12.3 | 65.6 MiB |
| 8.1 with 14 placed | 239 | 19.9 | 111.8 MiB |
| 8.1 after adding 250 more | 179 | 14.9 | 110.1 MiB |

8.1 presented about 61% more frames in the opening at the cost of about 46 MiB of additional memory. The 8.1 Balanced setting draws to an 864 × 1872 surface on this device. The previous release drew at screen resolution. Both openings played at 1× with the same camera location and group size. The worlds use time-based seeds and different populations. Four adjacent internal playback samples showed near-real-time simulation at both 8.1 crowd sizes.

## Limits

This is one software-rendered emulator run. Crowds can overlap and motion still looks choppy below 20 fps. Some repeated storefronts, abruptly ending wires and hedge seams are visible. The report can show “1 assists” for a single reunion. Mobile GPU performance, battery life, thermals, Android 17, actual phone speaker output and the system installer on a physical device were not tested.
