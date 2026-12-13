package com.instantaxtion.zombiesandbox;

/**
 * ((1.0) Each district's power, phones and water.
 *
 * A district the dead overrun loses its substation and goes dark (its streetlights and windows go out at night); the
 * pumps stop soon after, and the taps run dry. When too many 911 calls come from one place at once, the phone masts
 * there overload and calls stop getting through. Once a district is quiet again, repair crews bring it all back.
 * (The power station itself going down blacks out the whole city - see War.)
 */
final class Utilities {
    private final World w;
    private boolean[] powerOut, phoneOut, waterOut;
    private float[] outFor, phoneFor, calls;
    private int[] dead, living;
    private float tick;

    Utilities(World w) {
        this.w = w;
    }

    private boolean ready() {
        int n = w.city.districts.size();
        if (n == 0) return false;
        if (powerOut == null || powerOut.length != n) {
            powerOut = new boolean[n];
            phoneOut = new boolean[n];
            waterOut = new boolean[n];
            outFor = new float[n];
            phoneFor = new float[n];
            calls = new float[n];
            dead = new int[n];
            living = new int[n];
        }
        return true;
    }

    private int at(float x, float y) {
        if (powerOut == null) return -1;
        int d = w.city.districtIndex(x, y);
        return d >= 0 && d < powerOut.length ? d : -1;
    }

    /** The lights are on here. */
    boolean powered(float x, float y) {
        if (w.blackout) return false;
        int d = at(x, y);
        return d < 0 || !powerOut[d];
    }

    /** A phone call from here gets through. */
    boolean phones(float x, float y) {
        int d = at(x, y);
        return d < 0 || !phoneOut[d];
    }

    boolean water(float x, float y) {
        int d = at(x, y);
        return d < 0 || !waterOut[d];
    }

    /** A 911 call made from here (counted towards the masts overloading). */
    void called(float x, float y) {
        int d = at(x, y);
        if (d >= 0) calls[d] += 1;
    }

    void update(float dt) {
        tick -= dt;
        if (tick > 0) return;
        float step = 3 - tick;
        tick = 3;
        if (!ready()) return;
        int n = powerOut.length;
        java.util.Arrays.fill(dead, 0);
        java.util.Arrays.fill(living, 0);
        for (int i = 0, m = w.entities.size(); i < m; i++) {
            Entity e = w.entities.get(i);
            if (e.dead) continue;
            int d = w.city.districtIndex(e.x, e.y);
            if (d < 0 || d >= n) continue;
            if (e.isZombie()) dead[d]++;
            else living[d]++;
        }
        for (int d = 0; d < n; d++) {
            City.District ds = w.city.districts.get(d);
            String name = ds.name != null ? ds.name : "one district";
            if (!powerOut[d]) {
                if (dead[d] >= 12 && dead[d] > living[d] * 1.5f && w.rnd.nextFloat() < 0.12f) {
                    powerOut[d] = true;
                    outFor[d] = 0;
                    w.dispatch.say(Dispatch.WHO_INFO, null, "A substation in " + name + " has gone down. The whole district is dark.", ds.cx, ds.cy);
                    w.timeline("The power failed in " + name, ds.cx, ds.cy);
                    w.emit(Sfx.EXPLOSION, ds.cx, ds.cy);
                }
            } else {
                outFor[d] += step;
                if (!waterOut[d] && outFor[d] > 120) {
                    waterOut[d] = true;
                    w.dispatch.say(Dispatch.WHO_INFO, null, "No power for the pumps in " + name + ": the taps have run dry. People there are heading out to find water.", ds.cx, ds.cy);
                }
                if (outFor[d] > 90 && dead[d] <= 2 && !w.worksLost && w.rnd.nextFloat() < 0.15f) {
                    powerOut[d] = false;
                    waterOut[d] = false;
                    w.dispatch.say(Dispatch.WHO_INFO, null, "Public works crews have the power back on in " + name + ".", ds.cx, ds.cy);
                    w.timeline("Power restored in " + name, ds.cx, ds.cy);
                }
            }
            if (!phoneOut[d]) {
                if (calls[d] >= 7) {
                    phoneOut[d] = true;
                    phoneFor[d] = 0;
                    w.dispatch.say(Dispatch.WHO_INFO, null, "The phone masts in " + name + " are overloaded. 911 calls from there aren't getting through.", ds.cx, ds.cy);
                }
            } else {
                phoneFor[d] += step;
                if (phoneFor[d] > (w.worksLost ? 180 : 60) && calls[d] < 2 && (!powerOut[d] || phoneFor[d] > 240)) {
                    phoneOut[d] = false;
                    w.dispatch.say(Dispatch.WHO_INFO, null, "Phones are working again in " + name + ".", ds.cx, ds.cy);
                }
            }
            calls[d] *= 0.6f;
        }
    }
}
