# Zombie City Atlas · Android launch kit

[Release guide and seven-day test](Changes.md) · [How to watch a city and measure performance](Playback.md)

[Play 7.1.0](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v7.1.0/ZombieCity-7.1.0.apk) · [Simulation trials](Balance.md) · [Source archive](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v7.1.0/ZombieCitySandbox-7.1.0-source.zip)

[7.1 defense guide and survival tests](LastStand.md) · [7.0 guide](FaultLines.md)

## Draft store listing

**Zombie City Atlas**

Place one zombie or a million. Watch the world respond.

How long would Miami hold out? Drop zombies into a neighborhood, press Play and watch the first ambulance arrive. As hospitals fill, crews divert to other towns. Police call for help. Families flee along roads that could carry the outbreak with them.

Start in Florida or zoom out to the world. Follow a single city's changing fortunes, trace an outbreak across borders or watch the last evacuation route come under pressure. You decide where it begins. Everyone on the map acts on their own.

Try Story pace to speed through quiet stretches and pause on a headline yourself. Open City dispatches to see who made it out and which neighborhoods recovered.

Wonder how much difference travel makes? Open Parallel Worlds and compare two versions of the next 48 hours without losing your place. Share the story of the run with a friend.

A single-player sandbox with no scripted waves. Populations, transport and emergency services are simulated. Results are fictional.

## Capture plan

Record a real phone in the game's native orientation. Capture several uninterrupted Miami runs with the same starting quantity. Save one where the city holds and another where the outbreak leaves the district. Keep the clock visible and label edits between runs.

| Seconds | Footage | Caption |
|---|---|---|
| 0–3 | Cut between the two outcomes | Same city. Same 3,250 zombies. |
| 3–7 | Select Miami, enter the quantity and start | Where would you start? |
| 7–13 | Follow a dispatched crew and show its destination | Help is on the way |
| 13–18 | Show the first spread into a second district | Too late? |
| 18–24 | Show the two outcomes in separate runs with elapsed times | Miami held / Miami fell |
| 24–30 | Pull back to World and reveal the title | Try your hometown |

Use actual outcomes for captions. Replace the final invitation with “Choose your starting point” where local coverage is sparse. Capture stills of the two outcomes, a readable hospital report, a World route and Parallel Worlds. Avoid debug overlays and invented graphics.

## First player test

Recruit 20 new Android players with a mix of older and current phones. Let each start unaided. Ask “What happened to the first city?” and “What would you try next?” after five minutes. With consent, record time to first placement, whether they can explain an important event and whether they voluntarily try a second run. Ask again the next day whether they returned. Collect no device identifiers.

Treat fewer than 16 starts within one minute as a reason to revise onboarding. If fewer than half try another run, test a clearer end report and a one-tap retry before expanding the map again. These are proposed decisions for a small pilot, not industry benchmarks. Repeat with fresh players and check real phone memory, heat, battery, frame pacing and save recovery before buying ads.

The GitHub game is already free. Test demand for a distinctly described supporter edition against a free listing mockup before setting a price. Show exactly what is included and never take payment in a concept test. Measure actual purchases and refunds in a limited launch before estimating sales.

## Prepare a separate offline project

Extract the 7.1.0 source archive. Use its directory containing AndroidManifest.xml as the first argument and a new sibling directory as the second. Use Python 3, JDK 17 and Android SDK 36.

```sh
python3 prepare_play.py extracted-source atlas-offline
cd atlas-offline
bash test.sh
./gradlew bundleRelease
```

The generator removes GitHub update checks, installer code, provider and manifest permissions. Credits replace the update button. The normal GitHub release keeps its updater. Supply UPLOAD_KEYSTORE, UPLOAD_KS_PASS, UPLOAD_KEY_ALIAS and UPLOAD_KEY_PASS privately for upload signing. Without credentials the bundle is unsigned. Never commit credentials.

The generated project retains the Atlas application ID. Check package ownership, version codes and signing continuity before choosing a distribution channel. Review asset and data licensing, privacy disclosures, age rating, Play requirements and device tests. Verify the final merged manifest and test the signed bundle through an internal track before release. This kit does not publish a store listing.
