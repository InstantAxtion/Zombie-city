package com.instantaxtion.zombiesandbox;

import java.util.ArrayList;

/**
 * ((1.0) Buildings on fire.
 *
 * A blast can set a building alight. The fire grows (rain holds it back), eats the building down until it falls, drives
 * out whoever is sheltering inside, and spreads to the buildings close by. Its roar and smoke draw the dead from all
 * round. The fire stations send engines: the crew hoses it down - if the dead let them.
 */
final class Fires {
    static final class Fire {
        final City.Building b;
        float heat = 0.25f, noiseT;
        final String place;

        Fire(City.Building b, String place) {
            this.b = b;
            this.place = place;
        }
    }

    static final int MAX = 24, ENGINES = 2;
    private final World w;
    final ArrayList<Fire> list = new ArrayList<Fire>();
    /** For the screen (made fresh each update; the view only reads it): {middle x, y, heat, x0, y0, x1, y1} a fire. */
    volatile float[][] shown = new float[0][];
    private float tick;

    Fires(World w) {
        this.w = w;
    }

    Fire at(City.Building b) {
        for (int i = 0, n = list.size(); i < n; i++) if (list.get(i).b == b) return list.get(i);
        return null;
    }

    void ignite(City.Building b) {
        if (b == null || b.collapsed || list.size() >= MAX || at(b) != null) return;
        if (b.kind == City.TOWER || b.kind == City.KIOSK) return;
        float cx = (b.x0 + b.x1) / 2, cy = (b.y0 + b.y1) / 2;
        Fire f = new Fire(b, w.city.placeName(cx, cy));
        list.add(f);
        if (list.size() == 1 || w.rnd.nextFloat() < 0.4f) {
            w.dispatch.say(Dispatch.WHO_911, null, "\"There's a fire - " + f.place + " is burning!\"", cx, cy);
            w.timeline("A fire broke out at " + f.place, cx, cy);
        }
    }

    /** A fire crew's hose at (x, y): the nearest fire close by cools. The fire it's on, or null. */
    Fire douse(float x, float y, float amount) {
        Fire best = null;
        float bd = 90;
        for (int i = 0, n = list.size(); i < n; i++) {
            Fire f = list.get(i);
            City.Building b = f.b;
            float nx = Math.max(b.x0, Math.min(x, b.x1)), ny = Math.max(b.y0, Math.min(y, b.y1));
            float d = (float) World.hypot(nx - x, ny - y);
            if (d < bd) {
                bd = d;
                best = f;
            }
        }
        if (best != null) best.heat -= amount;
        return best;
    }

    void update(float dt) {
        tick -= dt;
        if (tick > 0) return;
        float step = 0.5f - tick;
        tick = 0.5f;
        if (list.isEmpty()) {
            if (shown.length > 0) shown = new float[0][];
            return;
        }
        float rain = w.climate.rain;
        for (int i = list.size() - 1; i >= 0; i--) {
            Fire f = list.get(i);
            City.Building b = f.b;
            float cx = (b.x0 + b.x1) / 2, cy = (b.y0 + b.y1) / 2;
            if (b.collapsed) {
                list.remove(i);
                continue;
            }
            f.heat += step * (0.018f - rain * 0.04f);
            if (f.heat > 1) f.heat = 1;
            if (f.heat <= 0) {
                list.remove(i);
                w.dispatch.say(Dispatch.WHO_INFO, null, "The fire at " + f.place + " is out.", cx, cy);
                continue;
            }
            b.hp -= b.maxHp * 0.005f * f.heat * step;
            if (b.hp <= 0) {
                w.timeline(f.place + " burnt down", cx, cy);
                w.collapseBuilding(b);
                list.remove(i);
                continue;
            }
            // Smoked out: those sheltering inside run for it.
            if (f.heat > 0.4f && !b.occupants.isEmpty()) {
                for (int k = b.occupants.size() - 1; k >= 0; k--) {
                    if (k >= b.occupants.size()) continue;
                    Entity o = b.occupants.get(k);
                    if (!o.isZombie()) {
                        w.indoors.leaveBuilding(o, b, true);
                        w.stories.note(o, "Smoked out of " + f.place + " by the fire");
                    }
                }
            }
            // The roar and the smoke: the dead come to it.
            f.noiseT -= step;
            if (f.noiseT <= 0) {
                f.noiseT = 4;
                w.noise(cx, cy, 120 + 180 * f.heat);
            }
            // It spreads.
            if (f.heat > 0.6f && w.rnd.nextFloat() < 0.025f * step * (1 - rain)) {
                City.Building next = neighbour(b);
                if (next != null) ignite(next);
            }
        }
        sendEngines();
        float[][] s = new float[list.size()][];
        for (int i = 0; i < s.length; i++) {
            Fire f = list.get(i);
            City.Building b = f.b;
            s[i] = new float[]{(b.x0 + b.x1) / 2, (b.y0 + b.y1) / 2, f.heat, b.x0, b.y0, b.x1, b.y1};
        }
        shown = s;
    }

    private City.Building neighbour(City.Building b) {
        java.util.List<City.Building> bs = w.city.buildings;
        int start = w.rnd.nextInt(Math.max(1, bs.size()));
        for (int k = 0, n = bs.size(); k < n; k++) {
            City.Building o = bs.get((start + k) % n);
            if (o == b || o.collapsed) continue;
            if (o.x0 > b.x1 + 16 || o.x1 < b.x0 - 16 || o.y0 > b.y1 + 16 || o.y1 < b.y0 - 16) continue;
            return o;
        }
        return null;
    }

    /** The fire stations send an engine to each fire without one, two out at a time. */
    private void sendEngines() {
        if (w.city.nearestFacility(City.FACILITY_FIRE, 0, 0) == null) return;
        int out = 0;
        for (int i = 0, n = w.fleet.vehicles.size(); i < n; i++) {
            Fleet.Vehicle v = w.fleet.vehicles.get(i);
            if (v.kind == Fleet.K_FIRE_ENGINE && !v.broken) out++;
        }
        if (out >= ENGINES) return;
        for (int i = 0, n = list.size(); i < n; i++) {
            Fire f = list.get(i);
            if (f.heat < 0.3f) continue;
            City.Building b = f.b;
            boolean covered = false;
            for (int k = 0, m = w.fleet.vehicles.size(); k < m && !covered; k++) {
                Fleet.Vehicle v = w.fleet.vehicles.get(k);
                if (v.kind == Fleet.K_FIRE_ENGINE && !v.broken && v.state != Fleet.RETURN
                        && World.hypot(v.tx - b.doorX, v.ty - b.doorY) < 140) covered = true;
            }
            if (covered) continue;
            if (w.fleet.ambulances.sendFireEngine(b.doorX, b.doorY)) {
                w.dispatch.say(Dispatch.WHO_POLICE, null, "Fire: Engine responding to " + f.place + ".", b.doorX, b.doorY);
                return;
            }
        }
    }
}
