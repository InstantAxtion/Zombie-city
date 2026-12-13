package com.instantaxtion.zombiesandbox;

import java.util.ArrayList;
import java.util.HashMap;

/**
 * ((1.0) Life stories.
 *
 * Every named person who lives through something worth telling keeps a few lines of it: their first kill, the roof
 * they waited on, the caravan they walked with, the bite they hid, how it ended. The Survivors page (Info) shows the
 * most remarkable of them. Nothing is scored.
 */
final class Stories {
    static final int ALIVE = 0, DIED = 1, TURNED = 2, GOT_OUT = 3;
    static final String[] STATUS = {"Alive", "Died", "Turned", "Got out"};

    static final class Story {
        final int seed, type;
        final ArrayList<String> lines = new ArrayList<String>();
        int status, kills;

        Story(int seed, int type) {
            this.seed = seed;
            this.type = type;
        }
    }

    /** A copy for the screen (the view only reads it): name, what they were, how it ended, the lines. */
    static final class Shown {
        String name, what, status;
        String[] lines;
    }

    private final World w;
    private final HashMap<Integer, Story> map = new HashMap<Integer, Story>();
    volatile Shown[] top = new Shown[0];
    private float tick;

    Stories(World w) {
        this.w = w;
    }

    private Story of(Entity e) {
        if (e == null || e.isUndead() || e.type == Entity.DOG) return null;
        Story s = map.get(e.nameSeed);
        if (s == null) {
            if (map.size() >= 3000) return null;
            s = new Story(e.nameSeed, e.type);
            map.put(e.nameSeed, s);
        }
        return s;
    }

    void note(Entity e, String line) {
        Story s = of(e);
        if (s == null) return;
        String when = w.climate.cycle ? w.climate.timeOfDay() : World.clock((int) w.time);
        if (s.lines.size() >= 6) s.lines.remove(1);
        s.lines.add(when + "  " + line);
    }

    void kill(Entity e) {
        if (e.isZombie()) return;
        int k = e.kills;
        if (k == 1) note(e, "Killed their first zombie, at " + w.city.placeName(e.x, e.y));
        else if (k == 10 || k == 25 || k == 50 || k == 100 || k == 250) note(e, "Reached " + k + " kills");
        Story s = map.get(e.nameSeed);
        if (s != null) s.kills = k;
    }

    void died(Entity e) {
        Story s = map.get(e.nameSeed);
        if (s == null || e.isUndead()) return;
        note(e, "Died at " + w.city.placeName(e.x, e.y));
        s.status = DIED;
    }

    void turned(int seed, float x, float y) {
        Story s = map.get(seed);
        if (s == null) return;
        if (s.lines.size() >= 6) s.lines.remove(1);
        s.lines.add((w.climate.cycle ? w.climate.timeOfDay() : World.clock((int) w.time)) + "  Got back up as one of them");
        s.status = TURNED;
    }

    void gotOut(Entity e) {
        Story s = map.get(e.nameSeed);
        if (s == null) return;
        note(e, "Got out of the city");
        s.status = GOT_OUT;
    }

    /** Every few seconds: the most remarkable, copied for the Survivors page. */
    void update(float dt) {
        tick -= dt;
        if (tick > 0) return;
        tick = 5;
        ArrayList<Story> all = new ArrayList<Story>(map.values());
        java.util.Collections.sort(all, new java.util.Comparator<Story>() {
            @Override
            public int compare(Story a, Story b) {
                return score(b) - score(a);
            }
        });
        int n = Math.min(14, all.size());
        Shown[] out = new Shown[n];
        for (int i = 0; i < n; i++) {
            Story s = all.get(i);
            Shown sh = new Shown();
            sh.name = Names.person(s.seed);
            sh.what = s.type == Entity.COP ? "Police" : s.type == Entity.SOLDIER ? "Soldier" : "Civilian";
            sh.status = STATUS[s.status] + (s.kills > 0 ? " - " + s.kills + (s.kills == 1 ? " kill" : " kills") : "");
            sh.lines = s.lines.toArray(new String[0]);
            out[i] = sh;
        }
        top = out;
    }

    private static int score(Story s) {
        return s.lines.size() * 4 + Math.min(40, s.kills / 3) + (s.status == ALIVE || s.status == GOT_OUT ? 3 : 0);
    }
}
