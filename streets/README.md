# Zombie City Streets 8.0.0

**Android 8 and newer · Native Java · Portrait · Sandbox**

Streets installs alongside Zombie City Atlas and Classic. One handcrafted Florida neighborhood has nine connected intersections and three starting locations. Solid buildings, daytime light, manual placements and bites. All controls work offline except the optional update checks.

## Play

Tap **Place 14 walkers** for the diner rescue. The game stages an opening shot and pauses. Press the triangle to start and tap 1× to speed up. Touch the time to open the street menu. For a different setup, tap the location above the start button to change the group size, behavior or starting crossing. **Start quiet** leaves the town uninfected.

Pan with one finger and pinch with two. Tap residents for their current activity, then their card for history, contacts and a one-time camera jump. Close the card with × to reveal **Add zombies**. Tap pavement or drag it under the target, choose the group size and tap **Place here**. You can add several groups before pressing Play. Groups spread out and walkers near buildings move to pavement. Rescues, traffic, police and military support run autonomously.

Try placing fast walkers south of the diner or using armored walkers at Ocean Drive. The 14-walker diner start favors a successful defense. The people directory highlights the opening cast and people involved in events. The report tracks each turn, rescue and neutralization. Save and exit or leave the app to save. Continue loads one neighborhood and starts paused. Starting over replaces the save after confirmation.

## Build and test

Use JDK 17 or 21 with Android platform 36 and build-tools 35.0.0. Set ANDROID_SDK_ROOT to the SDK path. BUILD_TOOLS and ANDROID_JAR can override individual locations. On Linux, run `bash test.sh` for simulation checks and `bash build.sh` to build a local APK. Without release environment variables the script creates a local Android debug key. Use your own KEYSTORE, KEY_ALIAS and KS_PASS for signing. Private release keys are excluded. The package is com.instantaxtion.zombiesandbox.streets.

The GitHub release branch runs tools/playtest.sh in a fresh Android 15 emulator on an ephemeral Linux runner. This script is intended for CI. Its Android user home and emulator belong to that test. It checks real controls and saves screenshots, a short gfxinfo sample and a cold load.

## Implementation

The street simulation adapts the Classic spatial bucket approach for independent actors. Streets uses a fixed 30 Hz step and a native Canvas renderer with view culling, contact-depth buckets, cropped sprite poses, ground shadows, lights and effects. The street art is assembled from reusable lots. The update verifier, accessibility provider and scrollable panels build on Atlas. Only manually confirmed updates use Android's installer. Old saves belong to their original apps.

Pixel artwork and original game sound assets were created for this project using OpenAI image and Sound tools. The backgrounds contain no actors or vehicles. Android loads each sprite sheet once. Look in src/Neighborhood.java, PeopleArt.java and Cars.java for the on-screen composition. The world contains about a hundred residents, and character looks and some buildings repeat. This version does not import the Atlas world or every legacy Classic tool.
