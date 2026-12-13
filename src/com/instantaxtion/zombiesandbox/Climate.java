package com.instantaxtion.zombiesandbox;

/**
 * ((1.0) The time of day and the weather over the city.
 *
 * A day passes in 24 minutes of game time. At night the dead see less (and hear a little more), most people are home
 * asleep in the small hours, the streetlights come on and the windows light up - all but a district whose power is out.
 * The weather comes and goes on its own: rain (which deadens noise and cuts how far anyone sees), storms with thunder,
 * fog that closes everything in. Both can be turned off in Settings (always day, no weather).
 */
final class Climate {
    /** Seconds of game time in a day. */
    static final float DAY_SECONDS = 1440;
    static final int CLEAR = 0, RAIN = 1, STORM = 2, FOG = 3, HEAT = 4;
    static final String[] WEATHER_NAMES = {"Clear", "Rain", "Storm", "Fog", "Heatwave"};

    private final World w;
    /** The hour, 0 to 24. */
    float hour = 8.5f;
    /** From the settings, each frame: the clock runs (or it stays a bright afternoon); the weather changes (or stays clear). */
    volatile boolean cycle = true, weatherOn = true;
    int weather = CLEAR;
    /** Seconds until the weather next turns. */
    float weatherT = 240;
    /** How much it's raining, how foggy, 0 to 1, easing in and out. */
    float rain, fog;
    private float thunderT = 8;
    private int lastPart = -1;

    Climate(World w) {
        this.w = w;
    }

    /** How dark it is: 0 in daylight, 1 in the dead of night, easing through dusk and dawn. */
    float dark() {
        if (!cycle) return 0;
        float h = hour;
        if (h >= 7 && h <= 18) return 0;
        if (h > 18 && h < 21) return smooth((h - 18) / 3);
        if (h > 5 && h < 7) return 1 - smooth((h - 5) / 2);
        return 1;
    }

    private static float smooth(float t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    /** Most people are home asleep. */
    boolean smallHours() {
        return cycle && (hour >= 23 || hour < 5.5f);
    }

    /** How far the dead (and lookouts) see, compared with a clear day. */
    float sightMul() {
        return (1 - 0.35f * dark()) * (1 - 0.45f * fog) * (1 - 0.15f * rain);
    }

    /** ((1.0) In a heatwave, by day, running wears everyone out faster. */
    float tireMul() {
        return weather == HEAT && dark() < 0.5f ? 1.6f : 1;
    }

    /** How far a noise carries, compared with a still day: further at night, deadened by the rain. */
    float hearMul() {
        return (1 + 0.15f * dark()) * (1 - 0.3f * rain);
    }

    /** Once a second (or so), from the world. */
    void update(float dt) {
        if (cycle) {
            hour += dt * 24 / DAY_SECONDS;
            if (hour >= 24) hour -= 24;
        } else hour = 13;
        // Dusk, night, dawn and day said on the radio as they come.
        int part = !cycle ? 0 : hour >= 6 && hour < 18 ? 0 : hour >= 18 && hour < 21 ? 1 : hour >= 21 || hour < 5 ? 2 : 3;
        if (part != lastPart) {
            if (lastPart >= 0 && w.dispatch != null) {
                String msg = part == 1 ? "The sun's going down. Streetlights coming on across the city."
                        : part == 2 ? "Night has fallen. The dead see less in the dark - but so do we."
                        : part == 3 ? "First light. Dawn's breaking over the city." : "Full daylight now.";
                w.dispatch.say(Dispatch.WHO_INFO, null, msg, w.city.worldW() / 2, w.city.worldH() / 2);
            }
            lastPart = part;
        }
        // The weather.
        if (!weatherOn) weather = CLEAR;
        else {
            weatherT -= dt;
            if (weatherT <= 0) {
                int was = weather;
                float r = w.rnd.nextFloat();
                weather = was != CLEAR ? (r < 0.75f ? CLEAR : r < 0.9f ? RAIN : FOG)
                        : r < 0.45f ? CLEAR : r < 0.7f ? RAIN : r < 0.8f ? STORM : r < 0.9f ? FOG : HEAT;
                weatherT = (weather == CLEAR ? 300 : 150) + w.rnd.nextFloat() * 240;
                if (weather != was && w.dispatch != null) {
                    String msg = weather == RAIN ? "Weather: rain moving in. It'll deaden the noise - and the dead won't see as far."
                            : weather == STORM ? "Weather: a storm's coming in. Thunder and heavy rain."
                            : weather == FOG ? "Weather: fog rolling in off the water. Visibility's dropping fast."
                            : weather == HEAT ? "Weather: a heatwave. Anyone running out there will tire fast."
                            : was == FOG ? "Weather: the fog's lifting." : was == HEAT ? "Weather: the heat's breaking."
                            : "Weather: the rain's passing over.";
                    w.dispatch.say(Dispatch.WHO_INFO, null, msg, w.city.worldW() / 2, w.city.worldH() / 2);
                }
            }
        }
        float rainTo = weather == RAIN ? 0.7f : weather == STORM ? 1 : 0, fogTo = weather == FOG ? 1 : 0;
        rain += (rainTo - rain) * Math.min(1, dt * 0.05f);
        fog += (fogTo - fog) * Math.min(1, dt * 0.04f);
        if (rain < 0.002f) rain = 0;
        if (fog < 0.002f) fog = 0;
        if (weather == STORM && rain > 0.6f) {
            thunderT -= dt;
            if (thunderT <= 0) {
                thunderT = 9 + w.rnd.nextFloat() * 20;
                float x = w.rnd.nextFloat() * w.city.worldW(), y = w.rnd.nextFloat() * w.city.worldH();
                w.emit(Sfx.THUNDER, x, y);
                lightning = 1;
            }
        }
    }

    /** A lightning flash, for the screen (the view takes it and clears it). */
    volatile float lightning;

    /** ((1.0) For the HUD: the time of day and any weather (or, with the clock off, the time played). */
    String label(int played) {
        String wx = weather == CLEAR ? "" : " " + WEATHER_NAMES[weather];
        if (!cycle) return (played >= 0 ? World.clock(played) : "") + wx;
        return timeOfDay() + wx;
    }

    /** The clock as a time of day, e.g. "21:40". */
    String timeOfDay() {
        int m = (int) (hour * 60) % (24 * 60);
        return (m / 60 < 10 ? "0" : "") + m / 60 + ":" + (m % 60 < 10 ? "0" : "") + m % 60;
    }
}
