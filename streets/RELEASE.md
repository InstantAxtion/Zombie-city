# Zombie City Streets 8.1.0

[Download the signed Android APK](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v8.1.0/ZombieCity-8.1.0.apk) · [Game source and assets](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v8.1.0/ZombieCitySandbox-8.1.0-source.zip)

**Coming from Atlas 7.1?** Open the APK link above in your browser and then open the downloaded file. Atlas can report “update not installed” because its updater checks for the Atlas app ID. Android adds a separate **Zombie City Streets** icon. Keep Atlas installed to keep playing that save. You can turn off daily checks in Atlas under Settings → Updates.

**Already on Streets 8.0?** Open this APK to update in place. The larger city starts a fresh save. The 8.0 save stays on disk and cannot be resumed in 8.1. Android 8 or later is required.

[Gameplay clip](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v8.1.0/opening.mp4) · [Diner rescue](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v8.1.0/diner.png) · [Firehouse Plaza](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v8.1.0/fire.png) · [Pelican Pier](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v8.1.0/pier.png) · [City overview](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v8.1.0/overview.png) · [Test results](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v8.1.0/QA.md)

### Across town

* **81 crossings** replace the original nine. Choose from nine starting landmarks with picture previews. The six additions are Firehouse Plaza, Banyan Grove, Freight Yard, Guard Post, Pelican Pier and Coral Court. The map reuses 36 illustrated street corners.
* **753 civilians and 55 initial responders.** The cast has 24 base designs, new outfits, names, occupations and personal details. Tap a resident, star their card and return through the clock → Find someone. Pins persist after you close the app.
* **Nine local responses.** Ambulances and police cover separate districts. Civilians check for walkers on evacuation routes. Friends can reunite in an ambulance and a field medic stays behind to treat bites. Police build barricades, walkers try to flank them and up to four Guard teams drive from their post to threatened crossings.
* **Playback settings.** A dedicated drawing thread reuses the street background when the camera is still. Smaller sprites and a single background image reduce drawing work at city scale. Choose Light, Balanced or Detail under Settings → Performance. The same simulation runs at each setting.

### Try a rescue

Choose **Place 14 walkers**, press Play and star Maya. Watch her route to the ambulance. For a second incident, pause and use the clock → Jump to a block → Pelican Pier. Close any open resident card, select **Add zombies**, position the ring and press **Place here**. Play again and see which crews can reach both scenes. Pinch to zoom or double-tap to return to street level.

Only player placements and bites create zombies. Start quiet for a peaceful city. The camera stays under your control. No waves or direct squad orders.

[Trial data](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v8.1.0/openings.csv) · [Checksums](https://github.com/InstantAxtion/Zombie-city/releases/download/zcs-v8.1.0/SHA256SUMS.txt)


On one Android 15 emulator the diner rescue rose from 12.3 to 19.9 FPS. With 250 more walkers, 8.1 averaged 14.9 FPS. Process memory at the opening increased from 65.6 to 111.8 MiB. Physical phone results are unknown. Buildings and outfits repeat across the city.
