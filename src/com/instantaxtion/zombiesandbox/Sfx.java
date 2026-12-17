package com.instantaxtion.zombiesandbox;

/**
 * Sound effect ids shared by the simulation (which emits them) and {@link Sound} (which plays them), and what the
 * mixer needs to know about each: ((13.4) how many takes of it there are, how much it matters when there are more
 * sounds than voices, how many may play at once, how far it carries and how much of it echoes round the streets).
 */
final class Sfx {
    static final int PISTOL = 0, RIFLE = 1, EXPLOSION = 2, BITE = 3, GROAN = 4, GROAN_DEEP = 5, SCREAM = 6,
            CLICK = 7, RADIO = 8, PHONE = 9, SHRIEK = 10, THUD = 11, SIREN = 12, ROTOR = 13, BARK = 14,
            HORN = 15, CANNON = 16, MG = 17, SNIPER = 18, COLLAPSE = 19, CRASH = 20, /* 21 was the fire hose (10.49) */ AMB_SIREN = 22, ENGINE = 23,
            JET = 24, SPIT = 25, BURST = 26, ALARM = 27, SHIELD = 28,
            // (10.24)
            SHOTGUN = 29, REVOLVER = 30, GLASS = 31, POUND = 32, HUNTING = 33,
            // ((13.4) A sound of its own for each gun, and for what goes with them.)
            SMG = 34, CARBINE = 35, DMR = 36, RELOAD = 37, DRY_FIRE = 38, RICOCHET = 39, MELEE = 40, LAUNCHER = 41,
            CLIMB = 42,
            // ((14.4) The tension under the music as things get worse: a heartbeat over a low drone.)
            HEART = 43,
            // ((19.0) The Sound Update: the streets, the radio and the menus. (19.6: the other modes' sounds went.))
            CASH = 44, CHIME = 45, STAR = 46, STING_WIN = 47, STING_LOSE = 48, STING_ALERT = 49, ERROR = 50, BUZZ = 51,
            DEBRIS = 52, WHINE = 53, SQUELCH = 54, MIL_RADIO = 55, TAP = 56, PANIC = 57,
            // ((20.0) The new tools.)
            FLARE = 58,
            // ((21.0) Razor wire, and an alpha's roar.)
            WIRE = 59, ROAR = 60,
            // ((1.0) Doors, a mine arming, a train's horn, a horde's feet.)
            DOOR = 61, MINE_BEEP = 62, TRAIN_HORN = 63, SHUFFLE = 64,
            // ((1.0) The music's turns: a hit of dread as a fight breaks out, a chord of relief when it's over.)
            STING_DREAD = 65, STING_RELIEF = 66,
            // ((1.0) A church bell rung by those holed up inside.)
            BELL = 67,
            // ((1.1) The civil-defence sirens.)
            RAID_SIREN = 68;
    static final int COUNT = 69;

    /** ((19.0) The mixer's groups, each with its own level: the guns, blasts, the voices of the living and the dead,
     * vehicles, everything else in the world, the radio, the menus and stings. */
    static final int BUS_GUNS = 0, BUS_BLASTS = 1, BUS_VOICES = 2, BUS_VEHICLES = 3, BUS_WORLD = 4, BUS_RADIO = 5, BUS_UI = 6;
    static final int BUSES = 7;
    static final int[] BUS = new int[COUNT];

    /** ((19.0) The looping beds of ambience, mixed under everything: each follows what's on the screen. */
    static final int LOOP_CITY = 0, LOOP_WIND = 1, LOOP_BIRDS = 2, LOOP_CROWD = 3, LOOP_WATER = 4, LOOP_TENSION = 5;
    /** ((1.0) The recorded beds (see Recorded): fire, a helicopter's rotor, traffic, a boat. */
    static final int LOOP_FIRE = 6, LOOP_ROTOR = 7, LOOP_ENGINE = 8, LOOP_BOAT = 9;
    /** The beds made in code come first; the rest are recordings. */
    static final int SYNTH_LOOPS = 6, LOOPS = 10;
    static final String[] LOOP_NAMES = {"City", "Wind", "Birds", "Crowd", "Water", "Tension", "Fire", "Rotor", "Traffic", "Boat"};
    static final int[] LOOP_RES = {0, 0, 0, 0, 0, 0, R.raw.amb_fire, R.raw.amb_rotor, R.raw.amb_engine, R.raw.amb_boat};

    /** Shortest gap between two plays of the same sound, in seconds, so crowds don't turn into noise. */
    static final float[] MIN_GAP = {0.05f, 0.04f, 0.08f, 0.09f, 0.9f, 1.4f, 0.8f, 0f, 2f, 2f, 2f, 0.1f, 4f, 1.2f, 0.8f,
            4f, 0.3f, 0.06f, 0.3f, 1f, 0.2f, 1.5f, 4f, 2.5f,
            4f, 0.3f, 0.2f, 8f, 0.15f,
            0.08f, 0.06f, 0.6f, 0.9f, 0.2f,
            0.05f, 0.05f, 0.12f, 0.25f, 0.3f, 0.12f, 0.1f, 0.3f, 0.5f, 1.6f,
            // (19.0)
            0.08f, 0.1f, 0.12f, 1f, 1f, 1f, 0.15f, 1f, 0.4f, 3f, 0.3f, 0.5f, 0.04f, 2f, 0.5f, 0.6f, 3f,
            // (1.0)
            0.35f, 0.25f, 5f, 1.6f, 20f, 20f, 3f,
            // (1.1)
            5f};
    /** Background sounds that get on the nerves when they loop; these fade and space out with repetition. */
    static final boolean[] REPEATS = new boolean[COUNT];

    /** ((13.4) Takes of each sound, made a little differently, picked at random so a firefight isn't one sample. */
    static final int[] VARIANTS = new int[COUNT];
    /** ((13.4) How much it matters, 0 to 9: with every voice busy, a new sound takes the place of a lesser one. */
    static final int[] PRIORITY = new int[COUNT];
    /** ((13.4) How many of it may sound at once: the oldest makes way. */
    static final int[] MAX_VOICES = new int[COUNT];
    /** ((13.4) How much of it echoes back off the buildings, 0 to 1. */
    static final float[] ECHO = new float[COUNT];

    static {
        for (int id : new int[] {GROAN, GROAN_DEEP, SCREAM, RADIO, PHONE, SHRIEK, SIREN, ROTOR, BARK, HORN,
                AMB_SIREN, ENGINE, JET, SPIT, ALARM, COLLAPSE, POUND, CLIMB}) REPEATS[id] = true;
        java.util.Arrays.fill(VARIANTS, 2);
        java.util.Arrays.fill(PRIORITY, 4);
        java.util.Arrays.fill(MAX_VOICES, 3);
        java.util.Arrays.fill(ECHO, 0.15f);
        for (int id = 0; id < COUNT; id++)
            if (gun(id)) {
                VARIANTS[id] = 4;
                PRIORITY[id] = 6;
                MAX_VOICES[id] = 5;
                ECHO[id] = 0.45f;
            }
        for (int id : new int[] {GROAN, GROAN_DEEP, SCREAM, BITE}) {
            VARIANTS[id] = 4;
            MAX_VOICES[id] = 4;
            ECHO[id] = 0.1f;
        }
        for (int id : new int[] {EXPLOSION, CANNON, COLLAPSE}) {
            VARIANTS[id] = 3;
            PRIORITY[id] = 9;
            MAX_VOICES[id] = 3;
            ECHO[id] = 0.6f;
        }
        for (int id : new int[] {SIREN, AMB_SIREN, ALARM, PHONE, HORN}) {
            VARIANTS[id] = 1;
            MAX_VOICES[id] = 1;
            ECHO[id] = 0.25f;
        }
        for (int id : new int[] {RADIO, CLICK}) {
            VARIANTS[id] = 1;
            PRIORITY[id] = 8;
            MAX_VOICES[id] = 2;
            ECHO[id] = 0;
        }
        for (int id : new int[] {ROTOR, JET, ENGINE}) {
            VARIANTS[id] = 1;
            MAX_VOICES[id] = 2;
        }
        for (int id : new int[] {RELOAD, DRY_FIRE, RICOCHET, MELEE, CLIMB}) {
            VARIANTS[id] = 3;
            PRIORITY[id] = 3;
            ECHO[id] = 0.1f;
        }
        PRIORITY[RICOCHET] = 2;
        MAX_VOICES[RICOCHET] = 2;
        MAX_VOICES[CLIMB] = 2;
        VARIANTS[HEART] = 1;
        PRIORITY[HEART] = 1;
        MAX_VOICES[HEART] = 1;
        ECHO[HEART] = 0;
        PRIORITY[LAUNCHER] = 7;
        ECHO[LAUNCHER] = 0.35f;
        PRIORITY[SCREAM] = 5;
        PRIORITY[THUD] = 2;
        PRIORITY[GROAN] = PRIORITY[GROAN_DEEP] = 3;
        // ((19.0) The new sounds.)
        for (int id : new int[] {CASH, CHIME, STAR, STING_WIN, STING_LOSE, STING_ALERT, ERROR, TAP, SQUELCH, MIL_RADIO, WHINE}) {
            VARIANTS[id] = 1;
            PRIORITY[id] = 8;
            MAX_VOICES[id] = 2;
            ECHO[id] = 0.05f;
        }
        MAX_VOICES[STAR] = 3;
        PRIORITY[WHINE] = 9;
        for (int id : new int[] {PANIC}) {
            VARIANTS[id] = 3;
            PRIORITY[id] = 5;
            MAX_VOICES[id] = 2;
            ECHO[id] = 0.3f;
            REPEATS[id] = true;
        }
        VARIANTS[DEBRIS] = 3;
        PRIORITY[DEBRIS] = 5;
        ECHO[DEBRIS] = 0.4f;
        VARIANTS[FLARE] = 2;
        PRIORITY[FLARE] = 6;
        VARIANTS[WIRE] = 3;
        PRIORITY[WIRE] = 3;
        MAX_VOICES[WIRE] = 2;
        VARIANTS[ROAR] = 2;
        PRIORITY[ROAR] = 8;
        MAX_VOICES[ROAR] = 2;
        ECHO[ROAR] = 0.5f;
        // ((1.0))
        VARIANTS[DOOR] = 3;
        PRIORITY[DOOR] = 2;
        MAX_VOICES[DOOR] = 2;
        REPEATS[DOOR] = true;
        VARIANTS[MINE_BEEP] = 1;
        PRIORITY[MINE_BEEP] = 5;
        MAX_VOICES[MINE_BEEP] = 1;
        ECHO[MINE_BEEP] = 0.05f;
        VARIANTS[TRAIN_HORN] = 1;
        PRIORITY[TRAIN_HORN] = 7;
        MAX_VOICES[TRAIN_HORN] = 1;
        ECHO[TRAIN_HORN] = 0.6f;
        VARIANTS[SHUFFLE] = 3;
        PRIORITY[SHUFFLE] = 1;
        MAX_VOICES[SHUFFLE] = 2;
        REPEATS[SHUFFLE] = true;
        for (int id : new int[] {STING_DREAD, STING_RELIEF}) {
            VARIANTS[id] = 2;
            PRIORITY[id] = 8;
            MAX_VOICES[id] = 1;
            ECHO[id] = 0;
        }
        VARIANTS[BELL] = 2;
        PRIORITY[BELL] = 6;
        MAX_VOICES[BELL] = 2;
        ECHO[BELL] = 0.45f;
        VARIANTS[RAID_SIREN] = 1;
        PRIORITY[RAID_SIREN] = 7;
        MAX_VOICES[RAID_SIREN] = 3;
        ECHO[RAID_SIREN] = 0.6f;
        VARIANTS[BUZZ] = 1;
        MAX_VOICES[BUZZ] = 1;
        REPEATS[BUZZ] = true;
        // The groups.
        java.util.Arrays.fill(BUS, BUS_WORLD);
        for (int id = 0; id < COUNT; id++) if (gun(id)) BUS[id] = BUS_GUNS;
        for (int id : new int[] {EXPLOSION, CANNON, COLLAPSE, LAUNCHER, DEBRIS, CRASH}) BUS[id] = BUS_BLASTS;
        for (int id : new int[] {BITE, GROAN, GROAN_DEEP, SCREAM, SHRIEK, SPIT, BARK, PANIC, ROAR, SHUFFLE}) BUS[id] = BUS_VOICES;
        for (int id : new int[] {SIREN, AMB_SIREN, ROTOR, ENGINE, JET, HORN, BUZZ, TRAIN_HORN, RAID_SIREN}) BUS[id] = BUS_VEHICLES;
        for (int id : new int[] {RADIO, PHONE, SQUELCH, MIL_RADIO}) BUS[id] = BUS_RADIO;
        for (int id : new int[] {CLICK, CASH, CHIME, STAR, STING_WIN, STING_LOSE, STING_ALERT, ERROR, TAP, WHINE, STING_DREAD, STING_RELIEF}) BUS[id] = BUS_UI;
    }

    /** ((13.4) Moved here from the view.) How far a sound carries, compared with the usual (most of a screen). */
    static float carry(int type) {
        switch (type) {
            case ROAR: return 2.4f;
            case TRAIN_HORN: return 3.4f;
            case BELL: return 3.6f;
            case RAID_SIREN: return 5f;
            case DOOR: case MINE_BEEP: return 0.55f;
            case SHUFFLE: return 0.8f;
            case WIRE: return 0.7f;
            case EXPLOSION: case CANNON: case COLLAPSE: return 3.2f;
            case PANIC: case DEBRIS: return 1.4f;
            case ROTOR: case JET: return 2.6f;
            case SIREN: case AMB_SIREN: case ALARM: return 2.2f;
            case MG: case RIFLE: case SHOTGUN: case SNIPER: case HUNTING: case BURST: case CARBINE: case DMR: case LAUNCHER: return 2.2f;
            case PISTOL: case REVOLVER: case SMG: return 1.6f;
            case CRASH: case HORN: return 1.4f;
            case GROAN: case GROAN_DEEP: case BITE: case SPIT: case CLIMB: return 0.7f;
            case RELOAD: case DRY_FIRE: case MELEE: case RICOCHET: return 0.6f;
            default: return 1f;
        }
    }

    /**
     * Listener fatigue: every play of an effect adds "heat" that cools by half every fifteen seconds. A hot repeating
     * sound waits longer between plays and comes in quieter, so a siren or groan that keeps firing settles into
     * the background instead of hammering the same sample.
     */
    static final class Fatigue {
        private final long[] last = new long[COUNT];
        private final float[] heat = new float[COUNT];

        Fatigue() {
            java.util.Arrays.fill(last, Long.MIN_VALUE / 2);
        }

        /** Volume multiplier for playing {@code id} at {@code now} (ms), or 0 to skip it. */
        float gain(int id, long now) {
            long since = now - last[id];
            float h = heat[id] * (float) Math.pow(0.5, since / 15000.0);
            boolean rep = REPEATS[id];
            float gap = MIN_GAP[id] * (rep ? 1 + h * 0.35f : 1);
            if (since < gap * 1000) return 0;
            last[id] = now;
            heat[id] = h + 1;
            // ((11.7) Gunfire stays loud through a long firefight: it fades a little as shots pile up, not to a patter.)
            if (gun(id)) return Math.max(0.55f, 1 / (1 + h * 0.3f));
            return rep ? Math.max(0.25f, 1 / (1 + h * 0.6f)) : Math.max(0.6f, 1 / (1 + h * 0.03f));
        }
    }

    /** ((19.0) What each sound is called, in the Sound Lab. */
    static final String[] NAMES = {"Pistol", "Rifle", "Explosion", "Bite", "Groan", "Deep groan", "Scream", "Click", "Radio", "Phone",
            "Shriek", "Thud", "Siren", "Rotor", "Bark", "Horn", "Tank gun", "Machine gun", "Sniper", "Collapse", "Crash", "(unused)",
            "Ambulance", "Engine", "Jet", "Spit", "Burst", "Alarm", "Shield", "Shotgun", "Revolver", "Glass", "Pounding", "Hunting rifle",
            "SMG", "Carbine", "Marksman rifle", "Reload", "Dry fire", "Ricochet", "Melee", "Launcher", "Climb", "Heartbeat",
            "Cash", "Objective", "Star", "Victory sting", "Defeat sting", "Alert sting", "Error", "Drone",
            "Debris", "Ringing ears", "Squelch", "Army radio", "Tap", "Crowd panic", "Flare", "Razor wire", "Alpha roar",
            "Door", "Mine armed", "Train horn", "Shuffling dead", "Dread sting", "Relief sting", "Church bell",
            // ((1.7) The civil-defence siren from 1.1 had no name here: the Sound Lab ran off the end of the list.)
            "Civil-defence siren"};

    /** ((19.0) A sound of the menus and the mission, not of the world: never placed, muffled or echoed. */
    static boolean ui(int id) {
        return BUS[id] == BUS_UI;
    }

    /** (11.7) A gunshot of any kind. */
    static boolean gun(int id) {
        return id == PISTOL || id == RIFLE || id == MG || id == SNIPER || id == BURST || id == SHOTGUN || id == REVOLVER || id == HUNTING
                || id == SMG || id == CARBINE || id == DMR;
    }

    private Sfx() {
    }
}
