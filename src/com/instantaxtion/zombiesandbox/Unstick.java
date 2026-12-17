package com.instantaxtion.zombiesandbox;

/**
 * ((31.6) The long watch for anyone on foot who's trying to get somewhere and getting nowhere: police, soldiers,
 * civilians and the dead alike. Movement and World already step people aside from a wall for a moment (stuckTime, the
 * dither check); this is for the ones that keep coming back to the same spot - wedged in a nook, walking a route that
 * can't be walked, pressing at a crowd - for many seconds. It looks once a second and goes up a step each time:
 * <ol>
 * <li>after {@link #STEP1} seconds within {@link #NEAR} of where they were: the route planned again, and a step off
 * the way they were facing that's actually open;</li>
 * <li>after {@link #STEP2}: out of whatever they're stuck in (onto the nearest open ground if they're inside a wall or
 * a solid tile, else a short way along their route or the way they want to go);</li>
 * <li>after {@link #STEP3}: what they were doing given up, so they choose again - the call or the errand dropped, the
 * dead off the scent they couldn't follow.</li>
 * </ol>
 * Anyone standing a post, holding, guarding, inside a building, aboard a vehicle or being played is left alone.
 */
final class Unstick {
    private final World w;

    static final float NEAR = 16, STEP1 = 5, STEP2 = 10, STEP3 = 16;
    /** Where the once-a-second sweep has got to: a slice of everyone each step, so a big city never takes it at once. */
    private int cursor;
    private float carry;
    /** How many times each step was taken this game (for the stats, and to see it working). */
    int sidesteps, hops, givenUp;

    Unstick(World w) {
        this.w = w;
    }

    void update(float dt) {
        int n = w.entities.size();
        if (n == 0) return;
        carry += n * Math.min(dt, 0.5f);
        int todo = Math.min(n, (int) carry);
        carry -= todo;
        for (int k = 0; k < todo; k++) {
            if (cursor >= n) cursor = 0;
            Entity e = w.entities.get(cursor++);
            if (e.dead || e.removed) continue;
            watch(e);
        }
    }

    private boolean trying(Entity e) {
        return e.want > 2 && e.ride == null && e.building == null && e != w.controlled && e.type != Entity.DOG
                && !(e.isArmed() && standing(e)) && e.stun <= 0 && e.busyT <= w.time
                // (Not one of the dead pressed in a crowd of them: that's a horde at something, not one lost.)
                && !(e.isUndead() && w.spatial.countZombiesNear(e.x, e.y, 18) >= 4)
                // (Nor someone in a crush of people - a queue at a gate, a crowd at a door - which moves when it moves.)
                && !(!e.isUndead() && w.spatial.countCiviliansNear(e.x, e.y, 18) >= 5);
    }

    private boolean standing(Entity e) {
        return e.task == Dispatch.T_POST || e.task == Dispatch.T_HOLD || e.task == Dispatch.T_GUARD;
    }

    private void watch(Entity e) {
        // ((1.0) Not looked at for a while - aboard a vehicle, off the map, asleep - is a fresh start: out of a patrol car
        // by the bay they left from, they were "stuck" for the whole ride and hopped and sent off their call at once.)
        boolean lapsed = w.time - e.watchSeen > 2.5f;
        e.watchSeen = w.time;
        // ((1.9.5) Whether they've got anywhere first, and only then (they haven't) whether they're really trying: the
        // counts of who's round them were most of this, for tens of thousands of people walking along quite freely.)
        if (lapsed || Float.isNaN(e.watchX) || Math.abs(e.x - e.watchX) > NEAR || Math.abs(e.y - e.watchY) > NEAR || !trying(e)) {
            e.watchX = e.x;
            e.watchY = e.y;
            e.watchT = w.time;
            e.watchLvl = 0;
            return;
        }
        float held = w.time - e.watchT;
        if (held >= STEP1 && e.watchLvl < 1) {
            e.watchLvl = 1;
            sidesteps++;
            e.path = null;
            e.pathRetries = 0;
            e.pathStall = 0;
            e.pathBest = Float.MAX_VALUE;
            float a = openWay(e);
            if (!Float.isNaN(a)) {
                e.unstickAngle = a;
                e.unstick = 0.7f;
            }
        } else if (held >= STEP2 && e.watchLvl < 2) {
            e.watchLvl = 2;
            hops++;
            hop(e);
        } else if (held >= STEP3 && e.watchLvl < 3) {
            givenUp++;
            giveUp(e);
            // (And watched afresh from here.)
            e.watchX = e.x;
            e.watchY = e.y;
            e.watchT = w.time;
            e.watchLvl = 0;
        }
    }

    /** A way off from here that isn't straight into a wall: sideways first, back the way they came last; NaN if none. */
    private float openWay(Entity e) {
        float heading = (e.mx != 0 || e.my != 0) ? World.fastAtan2(e.my, e.mx) : e.angle;
        float reach = e.radius + 10, best = -9, bestA = Float.NaN;
        for (int k = 0; k < 12; k++) {
            float a = heading + k * World.TAU / 12;
            float ux = (float) Math.cos(a), uy = (float) Math.sin(a);
            if (w.city.circleBlocked(e.x + ux * reach, e.y + uy * reach, e.radius)) continue;
            float off = Math.abs(((a - heading) % World.TAU + World.TAU) % World.TAU - (float) Math.PI);
            // (Near a right angle to the way they were pressing is best.)
            float score = 1 - Math.abs(off - (float) Math.PI / 2) / (float) Math.PI + w.rnd.nextFloat() * 0.25f;
            if (score > best) {
                best = score;
                bestA = a;
            }
        }
        return bestA;
    }

    /** Out of what they're stuck in: onto open ground close by, the way they want to go if it can be had. */
    private void hop(Entity e) {
        float[] p = null;
        if (w.city.circleBlocked(e.x, e.y, e.radius) || w.city.solidAt(e.x, e.y)) p = w.city.findWalkable(e.x, e.y);
        if (p == null) {
            float l = (float) Math.sqrt(e.mx * e.mx + e.my * e.my);
            float ux = l > 0.01f ? e.mx / l : (float) Math.cos(e.angle), uy = l > 0.01f ? e.my / l : (float) Math.sin(e.angle);
            for (int d = 28; d >= 12 && p == null; d -= 8) {
                float tx = e.x + ux * d, ty = e.y + uy * d;
                if (w.city.circleBlocked(tx, ty, e.radius) || w.city.solidAt(tx, ty)) continue;
                // (Only where they could have walked: not through a wall into the next street.)
                // ((1.0) passLine, not los: a fence or a safe zone's wall can be seen through, and they went through it.)
                if (w.city.passLine(e.x, e.y, tx, ty)) p = new float[]{tx, ty};
            }
        }
        if (p == null) {
            float a = openWay(e);
            if (!Float.isNaN(a)) {
                float tx = e.x + (float) Math.cos(a) * 14, ty = e.y + (float) Math.sin(a) * 14;
                if (!w.city.circleBlocked(tx, ty, e.radius) && w.city.passLine(e.x, e.y, tx, ty)) p = new float[]{tx, ty};
            }
        }
        if (p == null) return;
        e.x = p[0];
        e.y = p[1];
        e.vx = 0;
        e.vy = 0;
        e.path = null;
        e.blocked = false;
        e.stuckTime = 0;
    }

    /** What they were doing given up, so they choose again. */
    private void giveUp(Entity e) {
        e.path = null;
        e.pathDest = null;
        e.pathRetries = 0;
        e.blocked = false;
        e.stuckTime = 0;
        if (e.isUndead()) {
            // Off whatever scent or sound it couldn't follow: it wanders a while and looks about again.
            e.memory = 0;
            e.searchTimer = 0;
            e.wanderTimer = 0;
            e.wanderAngle = w.rnd.nextFloat() * World.TAU;
            return;
        }
        if (e.type == Entity.CIVILIAN) {
            // ((1.0) Every errand, not just the walk: off a pickup they couldn't reach too, and the pickup freed for others.)
            w.civilianAI.dropTask(e);
            e.errand = null;
            e.taskTimer = 0;
            e.goalCd = 0;
            e.wanderTimer = 0;
            return;
        }
        // Police and soldiers: off whatever they couldn't get to (the call keeps the others), back to choosing. ((1.0) Any
        // job but a post they stand or the squad of the one being played; an order from the player said on the radio.)
        if (e.task == Dispatch.T_NONE || e.task == Dispatch.T_SQUAD) return;
        if (e.task == Dispatch.T_MOVE && w.time > w.cantReachSaidAt) {
            w.cantReachSaidAt = w.time + 10;
            w.dispatch.say(e.type == Entity.SOLDIER ? Dispatch.WHO_MILITARY : Dispatch.WHO_POLICE, e, "Can't get through to there. Standing by.", e.x, e.y);
        }
        w.dispatch.releaseForResupply(e);
        e.goalCd = 0;
    }
}
