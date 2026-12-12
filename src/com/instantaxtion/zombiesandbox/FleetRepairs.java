package com.instantaxtion.zombiesandbox;

import static com.instantaxtion.zombiesandbox.Fleet.*;

/**
 * ((27.5) Part of the vehicle code; ((31.4) what was left of FleetMedevac.) Police cars badly knocked about go back to
 * the station and are repaired there; anything of the police's or the army's parked at home is mended over time, and
 * nothing below REPAIR_BELOW is sent out until it is.
 */
final class FleetRepairs {
    final Fleet fleet;
    final World w;

    /** Police cars and army vehicles below this much of their hp aren't sent out; seconds to mend one from nothing. */
    static final float REPAIR_BELOW = 0.45f, REPAIR_TIME = 60;

    /** Vehicles mended and back in service. */
    int repaired;
    private float tick;

    FleetRepairs(Fleet fleet) {
        this.fleet = fleet;
        this.w = fleet.w;
    }

    /** Whether a vehicle's too knocked about to be sent anywhere until it's mended. */
    static boolean needsRepair(Vehicle v) {
        return !v.broken && v.maxHp > 0 && v.hp < v.maxHp * REPAIR_BELOW;
    }

    /** Twice a second: damaged cars sent in, parked ones mended. */
    void update(float dt) {
        if ((tick -= dt) > 0) return;
        float step = 0.5f - tick;
        tick = 0.5f;
        repairs(step);
    }

    /**
     * Police cars on their rounds badly knocked about go back to the station; police and army vehicles parked at home
     * are mended there, a little at a time.
     */
    private void repairs(float dt) {
        for (int i = 0, n = fleet.vehicles.size(); i < n; i++) {
            Vehicle v = fleet.vehicles.get(i);
            if (v.broken || v.player != null || v.maxHp <= 0) continue;
            if (v.type != CRUISER && v.type != TRUCK) continue;
            if (v.type == CRUISER && v.patrol && v.state == PATROL && v.incident == null && !v.crew.isEmpty() && needsRepair(v) && v.kind != K_BIKE) {
                // (In to the station for repairs, the crew in it.)
                v.squad.clear();
                v.pickup = true;
                if (fleet.service.headHome(v)) {
                    v.patrol = false;
                    w.dispatch.chatter(Dispatch.WHO_POLICE, v.crew.isEmpty() ? null : v.crew.get(0), fleet.patrols.callsign(v) + ", the car's in a bad way. Bringing it in for repairs.", v.x, v.y);
                } else v.pickup = false;
                continue;
            }
            if (v.hp >= v.maxHp || !atHome(v)) continue;
            boolean was = v.hp < v.maxHp * 0.95f;
            v.hp = Math.min(v.maxHp, v.hp + v.maxHp * dt / REPAIR_TIME);
            if (was && v.hp >= v.maxHp * 0.95f) {
                v.hp = v.maxHp;
                repaired++;
            }
        }
    }

    /** Parked in the yard at its station or base (or, a command truck, parked at home). */
    static boolean atHome(Vehicle v) {
        if (isPost(v)) return v.state == WAIT;
        return v.standby || (v.parked && v.depot != null && World.hypot(v.x - v.depot.x, v.y - v.depot.y) < v.depot.r + 300);
    }

    /** "Repairing, 70%" for a vehicle being mended at home; null otherwise. */
    static String repairing(Vehicle v) {
        if (v.broken || v.maxHp <= 0 || v.hp >= v.maxHp * 0.95f || !atHome(v)) return null;
        if (v.type != CRUISER && v.type != TRUCK) return null;
        return "Repairing, " + (int) (100 * v.hp / v.maxHp) + "%";
    }
}
