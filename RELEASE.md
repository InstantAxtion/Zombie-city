# Zombie City Sandbox 2.2 · Android

This release continues the original Java game from 2.1. It opens on the live main menu. All 12 city presets, the full simulation, interiors, sandbox tools and touch controls come from that game.

Install **ZombieCity-2.2.apk** on Android 5 or newer. This privately signed app installs alongside the old debug-signed 2.1 game. It starts with fresh local data. Keep your previous install to retain its saves.

- District generation filters distant centres in groups of 32 tiles.
- Drivers read the four available road directions together and skip hazard checks on routes already ruled out. Kerb searches allocate fewer temporary arrays.
- Infection heat, civilian risk and emergency coverage use occupied grid cells. The danger layer resets on changing cities.
- Settings → Show FPS now separates time spent simulating from time spent preparing each frame. Drawing time excludes GPU completion.
- Open the update log on the main menu for the changes.

Across 12 fixed map seeds, roads, terrain, district boundaries, label positions and sampled building data matched 2.1. Two scripted outbreaks matched all 50 recorded behavior measures. Average simulation step times improved by about 1.5% in this small JVM sample, within run-to-run variation. Phone FPS and battery life remain unmeasured.

Use the attached ZombieCitySandbox-2.2-source.zip for the Android project.
