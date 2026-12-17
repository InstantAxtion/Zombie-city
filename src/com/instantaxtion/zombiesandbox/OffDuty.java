package com.instantaxtion.zombiesandbox;

import java.util.ArrayList;

/**
 * ((1.9) Off-duty police. Only a third of a city's sworn officers are on shift; the rest are at home, living among
 * everyone else. Once word of the outbreak is out they're called in: each sets off, running, for the nearest police
 * station that isn't in among the dead, and there gears up and turns out in uniform. A station with the dead round it
 * is passed over for one further off; with every station overrun they stay put and keep their heads down like anyone.)
 */
final class OffDuty {
    private final World w;
    /** How long after word gets out each one hears (their phone, the radio, a neighbour), seconds: least and spread. */
    static final float CALL_MIN = 15, CALL_SPREAD = 120;
    /** A station counts as among the dead with this many of them within STATION_CLEAR of it, or an infection zone over it. */
    static final int STATION_DEAD = 3;
    static final float STATION_CLEAR = 350, ZONE_MARGIN = 300;
    /** Close enough to the dead that they deal with that first (run, fight), and the plan waits. */
    static final float THREAT_NEAR = 60;

    /** Officers reported in at each station since it last said so, for one message a station, not one a person. */
    private final ArrayList<City.Facility> reportedAt = new ArrayList<City.Facility>();
    private final ArrayList<int[]> reportedN = new ArrayList<int[]>();
    private float sayCd, checkCd;
    /** How many have geared up this game. */
    int geared;

    OffDuty(World w) {
        this.w = w;
    }

    /** At the start: the officers not on shift, picked from among the grown-up residents. */
    void assign() {
        if (!CityConfig.REALISM || w.city.nearestFacility(City.FACILITY_POLICE, 0, 0) == null) return;
        int sworn = Math.round(w.city.totalResidents * CityConfig.SWORN_PER_1000 / 1000f);
        int off = Math.round(sworn * (1 - CityConfig.ON_DUTY));
        ArrayList<Entity> pool = new ArrayList<Entity>();
        for (int i = 0, n = w.entities.size(); i < n; i++) {
            Entity e = w.entities.get(i);
            if (!e.dead && e.type == Entity.CIVILIAN && !e.outsider && !e.hasGun && e.home != null) pool.add(e);
        }
        // (The game simulates fewer people than live there on the biggest maps: the same share of those who are.)
        off = Math.min(off, Math.round(pool.size() * sworn / (float) Math.max(1, w.city.totalResidents) * (1 - CityConfig.ON_DUTY)) + 1);
        for (int k = 0; k < off && !pool.isEmpty(); k++) pool.remove(w.rnd.nextInt(pool.size())).offDutyCop = true;
    }

    /** The messages, a few seconds apart. */
    void update(float dt) {
        if ((sayCd -= dt) > 0 || reportedAt.isEmpty()) return;
        sayCd = 8;
        for (int i = 0; i < reportedAt.size(); i++) {
            City.Facility f = reportedAt.get(i);
            int n = reportedN.get(i)[0];
            w.dispatch.say(Dispatch.WHO_POLICE, null, "Dispatch: " + (n == 1 ? "An off-duty officer has" : n + " off-duty officers have")
                    + " reported in at " + f.name + ", geared up and ready.", f.x, f.y);
        }
        reportedAt.clear();
        reportedN.clear();
    }

    /** A civilian's step, if they're an off-duty officer who has been called in: on their way to gear up. True if it was. */
    boolean step(Entity e, Entity threat, float threatDist) {
        if (!e.offDutyCop || w.alert == 0 || !w.outbreak || threatDist < THREAT_NEAR || e.ride != null) return false;
        if (e.callAt <= 0) e.callAt = w.time + CALL_MIN + w.rnd.nextFloat() * CALL_SPREAD * (w.alert >= 2 ? 0.5f : 1);
        if (w.time < e.callAt) return false;
        // (Where to: looked at again every few seconds, as the dead move.)
        if (e.gearAt == null || e.gearAt.fallen || w.time >= e.gearCheck) {
            e.gearCheck = w.time + 4 + w.rnd.nextFloat() * 2;
            e.gearAt = safestStation(e.x, e.y);
        }
        City.Facility f = e.gearAt;
        if (f == null) return false;
        float gx = f.gateX > 0 ? f.gateX : f.x, gy = f.gateY > 0 ? f.gateY : f.y;
        if (World.hypot(f.x - e.x, f.y - e.y) < Math.max(30, f.r * 0.7f) || World.hypot(gx - e.x, gy - e.y) < 20) {
            gearUp(e, f);
            return true;
        }
        e.task = Dispatch.T_NONE;
        w.wilds.walkToSpot(e, gx, gy, e.runSpeed * 0.8f);
        return true;
    }

    /** The nearest police station (not the FBI's) with none of the dead round it, or null. */
    City.Facility safestStation(float x, float y) {
        City.Facility best = null;
        float bd = Float.MAX_VALUE;
        for (City.Facility f : w.city.facilities) {
            if (f.kind != City.FACILITY_POLICE || f.fed || f.fallen) continue;
            if (amongTheDead(f)) continue;
            float d = (float) World.hypot(f.x - x, f.y - y);
            if (d < bd) {
                bd = d;
                best = f;
            }
        }
        return best;
    }

    boolean amongTheDead(City.Facility f) {
        if (w.countZombiesNear(f.x, f.y, STATION_CLEAR) >= STATION_DEAD) return true;
        for (int i = 0, n = w.infection.size(); i < n; i++) {
            World.InfectionZone z = w.infection.get(i);
            if (World.hypot(z.x - f.x, z.y - f.y) < z.r + ZONE_MARGIN) return true;
        }
        return false;
    }

    /** At the station: into uniform and kit, and out as one of the force. */
    void gearUp(Entity e, City.Facility f) {
        Entity cop = w.spawnCop(Entity.ROLE_RIFLE, e.x, e.y);
        if (cop == null) return;
        // (The same person: their name, their home, and whether they were bitten on the way.)
        cop.nameSeed = e.nameSeed;
        cop.home = e.home;
        cop.homeChecked = e.homeChecked;
        if (e.infected) {
            cop.infected = true;
            cop.infectTimer = e.infectTimer;
        }
        cop.aware = true;
        e.offDutyCop = false;
        e.dead = true;
        e.removed = true;
        geared++;
        int i = reportedAt.indexOf(f);
        if (i < 0) {
            reportedAt.add(f);
            reportedN.add(new int[]{1});
        } else reportedN.get(i)[0]++;
    }
}
