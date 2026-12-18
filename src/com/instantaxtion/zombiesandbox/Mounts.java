package com.instantaxtion.zombiesandbox;

/**
 * ((2.0) Crews and their vehicles in a fight, for every police car, truck and armoured vehicle on the ground, whatever
 * part drives it: one place that decides when it's safe to let a crew out, which side they get out on, and gets a
 * stopped vehicle with people in it out from under a crowd of the dead.
 *
 * Before, each kind of vehicle let its crew out its own way the moment it arrived - into the middle of a pack, a dozen
 * times in a couple of minutes of a big outbreak - and one that stopped among them with people aboard sat there while
 * they clawed at it.
 */
final class Mounts {
    private final World w;
    private final Fleet fleet;
    private final City city;

    /** How many of the dead within LETOUT_R of a vehicle make it too hot to let its crew out. */
    static final int HOT = 4;
    static final float HOT_R = 55;
    /** Stopped with people aboard and this many of the dead within MOBBED_R for MOBBED_T seconds: it gets out. */
    static final int MOBBED = 5;
    static final float MOBBED_R = 50, MOBBED_T = 1.2f;
    /** How long it pushes or backs out for, and at what speed. */
    static final float ESCAPE_T = 2.2f, ESCAPE_SPEED = 16;

    /** Crews held aboard, and vehicles that pushed out from under a crowd (for the tests and the probes). */
    int held, escaped;

    Mounts(World w, Fleet fleet) {
        this.w = w;
        this.fleet = fleet;
        this.city = fleet.city;
    }

    /** The vehicles this looks after: on the ground, driven by the game, in one piece. */
    static boolean minds(Fleet.Vehicle v) {
        return v.player == null && !Fleet.airborne(v) && v.type != Fleet.TRAIN && v.type != Fleet.BOAT && v.type != Fleet.HELI
                && v.type != Fleet.JET && !v.broken && !v.parked && !v.removedFromFleet;
    }

    /** Too many of the dead right round it to let anyone out. */
    boolean hot(Fleet.Vehicle v) {
        return w.zombies > 0 && w.countZombiesNear(v.x, v.y, HOT_R) >= HOT;
    }

    /**
     * Asked by FleetCrews.crewOut before the crew get out at a scene: false (and the drop held, see step) when it's too
     * hot. Going off duty, or out of a wreck, they always get out.
     */
    boolean mayLetOut(Fleet.Vehicle v, boolean offDuty) {
        if (offDuty || !minds(v) || v.hp < v.maxHp * 0.3f || !hot(v)) return true;
        if (!v.holdOut) {
            v.holdOut = true;
            v.holdState = v.state;
            v.holdUntil = w.time + 25;
            held++;
        }
        return false;
    }

    /**
     * Each step, before the part that drives it: a held drop made once it's clear (or given up on when the vehicle has
     * moved on to something else), and a vehicle stuck under a crowd with people aboard pushed out. True while it's
     * doing that - the rest of its driving waits.
     */
    boolean step(Fleet.Vehicle v, float dt) {
        if (!minds(v)) {
            v.mobbedT = 0;
            v.escapeT = 0;
            return false;
        }
        if (v.holdOut) {
            if (v.state != v.holdState || w.time > v.holdUntil || v.crew.isEmpty()) v.holdOut = false;
            else if (!hot(v) && Math.abs(v.speed) < 6) {
                v.holdOut = false;
                fleet.crews.crewOut(v, false);
            }
        }
        if (v.escapeT > 0) {
            v.escapeT -= dt;
            if (!push(v, dt)) v.escapeT = 0;
            if (v.escapeT <= 0) {
                v.mobbedT = 0;
                // (Its way from here is worked out again.)
                v.rerouteCd = 0;
                v.stuckTimer = 0;
            }
            return v.escapeT > 0;
        }
        boolean aboard = !v.crew.isEmpty() || !v.riders.isEmpty() || (v.driver != null && v.realDriver);
        if (!aboard || Math.abs(v.speed) > 6 || w.zombies == 0) {
            v.mobbedT = 0;
            return false;
        }
        if (w.countZombiesNear(v.x, v.y, MOBBED_R) < MOBBED) {
            v.mobbedT = 0;
            return false;
        }
        v.mobbedT += dt;
        if (v.mobbedT < MOBBED_T) return false;
        // Which way is clear of them: ahead or behind, whichever has fewer.
        float fx = (float) Math.cos(v.angle), fy = (float) Math.sin(v.angle), len = v.length() * 0.5f + 30;
        int ahead = w.countZombiesNear(v.x + fx * len, v.y + fy * len, 34), behind = w.countZombiesNear(v.x - fx * len, v.y - fy * len, 34);
        boolean fwd = ahead <= behind;
        if (!open(v, fwd ? 1 : -1)) fwd = !fwd;
        if (!open(v, fwd ? 1 : -1)) {
            v.mobbedT = 0;
            return false;
        }
        v.escapeDir = fwd ? 1 : -1;
        v.escapeT = ESCAPE_T;
        escaped++;
        return true;
    }

    /** Pushes on (or backs) through them at a crawl; false when the way is shut. */
    private boolean push(Fleet.Vehicle v, float dt) {
        if (!open(v, v.escapeDir)) return false;
        float want = ESCAPE_SPEED * v.escapeDir;
        v.speed += (want - v.speed) * Math.min(1, dt * 4);
        v.x += (float) Math.cos(v.angle) * v.speed * dt;
        v.y += (float) Math.sin(v.angle) * v.speed * dt;
        return true;
    }

    /** Room to move a little way forward (dir 1) or back (-1): no wall, water or vehicle there. */
    private boolean open(Fleet.Vehicle v, int dir) {
        float fx = (float) Math.cos(v.angle) * dir, fy = (float) Math.sin(v.angle) * dir, reach = v.length() * 0.5f + 8;
        float px = v.x + fx * reach, py = v.y + fy * reach;
        if (city.solidAt(px, py) || !(city.drivable(px, py) || city.rough(px, py))) return false;
        for (int i = 0, n = fleet.vehicles.size(); i < n; i++) {
            Fleet.Vehicle o = fleet.vehicles.get(i);
            if (o == v || o.removedFromFleet || Fleet.airborne(o)) continue;
            float dx = o.x - v.x, dy = o.y - v.y, along = dx * fx + dy * fy, side = Math.abs(dx * -fy + dy * fx);
            if (along > 0 && along < reach + o.length() * 0.5f && side < 9) return false;
        }
        return true;
    }

    /** Which side of v its crew climb out on: away from the dead (1 left, -1 right of its heading), else either. */
    int safeSide(Fleet.Vehicle v) {
        if (w.zombies == 0) return 0;
        int n = w.spatial.gatherZ(v.x, v.y, 160);
        if (n == 0) return 0;
        float sx = 0, sy = 0;
        for (int k = 0; k < Math.min(n, 30); k++) {
            Entity z = w.gathered[k];
            sx += z.x - v.x;
            sy += z.y - v.y;
        }
        // (The left of its heading is (sin, -cos) turned: the same rule as crewOut's +1.57.)
        float lx = (float) Math.cos(v.angle + 1.57f), ly = (float) Math.sin(v.angle + 1.57f);
        return sx * lx + sy * ly > 0 ? -1 : 1;
    }
}
