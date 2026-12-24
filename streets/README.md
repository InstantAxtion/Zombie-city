# Zombie City Streets 8.1.0

**Android 8 and newer · Native Java · Portrait sandbox**

[Download the signed APK](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v8.1.0/ZombieCity-8.1.0.apk) · [Release notes](https://github.com/InstantAxtion/Zombie-city/releases/tag/zcs-v8.1.0)

If Atlas 7.1 says “update not installed”, open the APK from your browser or Downloads. Android installs Streets beside Atlas and Classic. Their existing saves stay in their own apps. Users of Streets 8.0 can upgrade in place. The new city starts fresh and leaves the earlier save on disk. The game works offline, including local saves. Update checks are optional.

## Play

Tap **Place 14 walkers** for the diner rescue. The opening starts paused. Press the triangle to begin. Tap 1× to speed up. Touch the time to open the street menu. For a different setup tap the location above the start button and choose a group, behavior or starting crossing. **Start quiet** leaves the town uninfected. Zombies come from your placements and bites.

Pan with one finger and pinch with two. Double-tap to zoom. **Jump to a block** has nine landmark previews and a whole-city view. Touch a street in that view to return to ground level. Tap residents for their activity, star a card to pin it in **Find someone** or tap the name to read a history. Close the card with × to reveal **Add zombies**. Choose a group size and tap pavement or drag the map under the target. **Place here** drops that group. You can add more before pressing Play.

Try an outbreak in two districts. Check who makes it into the ambulances and whether field medics reach bitten residents in time. Responders organize independently. Save and exit or leave the app to save. Continue reopens the city paused. Starting over replaces the current 8.1 save after confirmation.

## Build and test

Use JDK 17 or 21 with Android platform 36 and build-tools 35.0.0. Set ANDROID_SDK_ROOT to the SDK path. BUILD_TOOLS and ANDROID_JAR can override individual locations. On Linux run `bash test.sh` for simulation checks and `bash build.sh` for a local APK. The build script creates a local debug key by default. Use your own KEYSTORE, KEY_ALIAS and KS_PASS for signing. Private release keys are excluded. Android requires matching signing certificates for upgrades. The package is com.instantaxtion.zombiesandbox.streets.

The GitHub branch zcs-android-releases runs tools/playtest.sh in a fresh Android 15 emulator on a disposable Linux runner. This test expects ZombieCity-8.0.0.apk in the working directory and ZombieCity-7.1.0.apk in its parent. It installs both apps, upgrades Streets, operates real controls, captures gameplay, samples playback and tests cold restore. Use [the attached source zip](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v8.1.0/ZombieCitySandbox-8.1.0-source.zip) to build the game.

## Implementation

Street and StreetGrid simulate independent actors at 30 steps per game second. Town and Blocks compose 81 crossings from 36 reusable corners. PeopleArt and Residents provide 24 base character designs with five palettes. Outfits and buildings recur throughout the city. StreetDisplay keeps the simulation and input on the Android UI thread. A separate worker draws a sealed frame to a SurfaceView with a cached street background. The renderer uses a reduced overview, visible sprite buckets and smaller sprites at a distance. Settings → Performance changes drawing resolution and shows recent frame timing. The simulation is the same at all three quality levels.

Pixel artwork and original game audio assets were created for this project using OpenAI image and Sound tools. Streets has solid buildings, daytime lighting, autonomous responders and manual camera controls.
