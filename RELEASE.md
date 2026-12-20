## Smooth Zoom

Install **ZombieCity-3.3.1.apk** over Android 3.3.0. This update addresses map texture seams during zoom and simulation delays in very large cities.

- Map previews keep a consistent scale at fractional camera positions. While pinching, the game waits for a complete visible layer before changing detail. A temporarily softer view is expected while new tiles load.
- Close-ups include neighbouring pixels around each edge. Raised roofs use the same alignment as the ground. Small changes in pinch distance near a threshold no longer repeatedly flip between resolutions.
- Patrol officers use the responder list when looking for partners. Civilians rank possible defenders before checking lines of sight. Off-screen civilians can briefly keep a clear escape route, and movement updates account for elapsed simulation time.
- The game can use up to 80 ms of elapsed time on slow frames in cities with at least 50,000 active units. The camera retains its own smoothing.

**New Game → 105K** remains experimental. Outbreaks with thousands of zombies can still run slowly. All new cities start without zombies. The manual brush and bites remain the only sources of infection.

The source archive includes camera tests and the APK comparison driver. The automated zoom check samples the map on a software Canvas. Hardware-specific display artifacts still need physical-device testing.
