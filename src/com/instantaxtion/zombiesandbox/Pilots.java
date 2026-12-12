package com.instantaxtion.zombiesandbox;

/**
 * ((31.4) What was left of Recruitment.) A police or army helicopter that has lost its pilot gets a new one: an officer
 * or soldier from its station or base puts in, goes to the pad and trains there (Dispatch.T_TRAIN).
 */
final class Pilots {
    private final World w;

    Pilots(World w) {
        this.w = w;
    }

    /**
     * (14.9) An officer or soldier from the station or base whose helicopter has lost its pilot puts in to fly it:
     * the nearest one free (not its commander, a guard or anyone special), who goes to the pad and trains there.
     */
    Entity pilotApplicant(Fleet.Vehicle v) {
        boolean army = v.kind != Fleet.K_POLICE_HELI && v.kind != Fleet.K_RESCUE_HELI;
        int type = army ? Entity.SOLDIER : Entity.COP;
        Entity best = null;
        float bd = 1600;
        for (int i = 0, n = w.entities.size(); i < n; i++) {
            Entity e = w.entities.get(i);
            if (e.dead || e.type != type || e.infected || e.pilotFor != null || e == w.controlled || e.rig != null || e.ride != null) continue;
            if (e.task != Dispatch.T_NONE && e.task != Dispatch.T_POST) continue;
            if (e.role != Entity.ROLE_RIFLE || e.agency != 0 || e.scout || e.hp < e.maxHp * 0.5f) continue;
            float d = (float) World.hypot(e.x - v.padAt[0], e.y - v.padAt[1]);
            if (d < bd) {
                bd = d;
                best = e;
            }
        }
        return best;
    }

    /** (11.0) Someone to fly v, its pilot lost: one of its own officers or soldiers, who trains at the pad; null if none. */
    Entity callReservePilot(Fleet.Vehicle v) {
        if (v.padAt == null) return null;
        // ((14.9) First, one of its own officers or soldiers puts in for it.)
        Entity own = pilotApplicant(v);
        if (own != null) {
            w.dispatch.releaseForResupply(own);
            own.pilotFor = v;
            own.task = Dispatch.T_TRAIN;
            own.trainT = 0;
            boolean army = own.type == Entity.SOLDIER;
            String air = v.kind == Fleet.K_RESCUE_HELI ? "the rescue helicopter" : v.kind == Fleet.K_POLICE_HELI ? "the police helicopter" : "Air " + Math.max(1, v.number);
            w.dispatch.say(army ? Dispatch.WHO_MILITARY : Dispatch.WHO_POLICE, own, (army ? Names.soldierRank(own) : Names.copRank(own)) + " " + Names.person(own.nameSeed)
                    + " has put in to fly " + air + ". Heading to the pad to train.", v.padAt[0], v.padAt[1]);
            return own;
        }
        return null;
    }

    /**
     * (14.9) An officer or soldier training to fly their station's helicopter: to the pad, then lessons there for a
     * while (they'll still shoot at the dead that come close), and then they're its pilot. False if it's off - the
     * helicopter's gone, or someone else has turned up to fly it - and they go back to their duties.
     */
    boolean trainStep(Entity e, float dt) {
        Fleet.Vehicle v = e.pilotFor;
        if (v == null || v.padAt == null || !w.fleet.vehicles.contains(v) || w.fleet.livePilot(v) != null) {
            e.pilotFor = null;
            e.task = Dispatch.T_NONE;
            return false;
        }
        Entity z = w.combat.pickTarget(e, 120);
        if (z != null && (e.ammo > 0 || e.reserve > 0)) return false;
        float px = v.padAt[0] + 22, py = v.padAt[1] + 6;
        if (World.hypot(px - e.x, py - e.y) > 16) {
            w.wilds.walkToSpot(e, px, py, e.runSpeed * 0.8f);
            return true;
        }
        w.movement.steer(e, 0, 0, 0);
        e.angle = World.turn(e.angle, (float) Math.atan2(v.y - e.y, v.x - e.x), dt * 3);
        e.trainT += dt;
        if (e.trainT < World.PILOT_TRAINING) return true;
        e.role = Entity.ROLE_PILOT;
        e.callsign = v.number;
        e.task = Dispatch.T_NONE;
        e.pilotFor = null;
        e.trainT = 0;
        v.flight.add(0, e);
        v.pilotComing = null;
        boolean army = e.type == Entity.SOLDIER;
        w.dispatch.say(army ? Dispatch.WHO_MILITARY : Dispatch.WHO_POLICE, e, (army ? Names.soldierRank(e) : Names.copRank(e)) + " " + Names.person(e.nameSeed)
                + ": Checked out on the helicopter. Ready to fly.", e.x, e.y);
        return true;
    }
}
