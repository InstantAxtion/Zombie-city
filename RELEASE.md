## Android 2.4.1 · Safer Spawning

This maintenance patch addresses a crash when dragging a unit brush close to Android’s heap limit. It includes the 2.4 camera and driving changes.

- When memory is low, the brush stops and displays a warning. A refused unit stroke preserves the previous Undo.
- Lift your finger, undo or clear units, then start another stroke once memory has recovered.
- Shrinking crowds release old unit references from the spatial index. Population limits stop a stroke without retrying every placement.

Download **ZombieCity-2.4.1.apk** below. The source ZIP includes the test report. The pressure test passed on a host JVM with about 2 MiB remaining on a 512 MiB heap. The Android release check upgrades from 2.4 on Android 15. The original Samsung Android 17 device has not been tested.

