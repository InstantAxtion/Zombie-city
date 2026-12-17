package com.instantaxtion.zombiesandbox;

import java.util.ArrayList;

/**
 * ((1.8) The Dead.) What the dead do that nobody's fighting yet:
 * - doors that rattle and thump when someone walks past a building with the dead shut inside (police and soldiers who
 *   hear it know the place is infested);
 * - the dead trapped in parked cars, the ones who turned at the wheel, rocking the car and slapping the glass when the
 *   living go by; the door gives now and then, and police and soldiers put them down through the window;
 * - with gore on, bloody footprints behind the dead who have fed.
 */
final class Undead {
    private final World w;

    Undead(World w) {
        this.w = w;
    }

    private float doorT = 0.5f, carT = 1, carAddT = 20, printT = 0.25f;
    private float[] doorCd = new float[0];

    // ---- Doors thumping ----
    // (A ring of the last knocks, for the drawing: where, which way the door faces, and when.)

    static final int MAX_KNOCKS = 32;
    final float[] knockX = new float[MAX_KNOCKS], knockY = new float[MAX_KNOCKS], knockDx = new float[MAX_KNOCKS],
            knockDy = new float[MAX_KNOCKS], knockAt = new float[MAX_KNOCKS];
    private int knockNext;

    private void doors() {
        City city = w.city;
        int nb = city.buildings.size();
        if (doorCd.length != nb) doorCd = new float[nb];
        for (int i = 0; i < nb; i++) {
            City.Building b = city.buildings.get(i);
            if (b.lurkers <= 0 || b.collapsed || b.fighting || !b.occupants.isEmpty() || doorCd[i] > w.time) continue;
            // Someone out in the street close enough to hear, but not yet at the door (from 32 the dead burst out: Indoors).
            Entity heard = null;
            for (int k = 0, m = w.spatial.gatherLiving(b.doorX, b.doorY, 90); k < m; k++) {
                Entity o = w.gathered[k];
                if (o.dead || o.ride != null) continue;
                float dx = o.x - b.doorX, dy = o.y - b.doorY;
                if (dx * dx + dy * dy > 90 * 90 || city.buildingAt(o.x, o.y) != null) continue;
                heard = o;
                if (o.type == Entity.COP || o.type == Entity.SOLDIER) break;
            }
            if (heard == null) continue;
            doorCd[i] = w.time + 2.5f + w.rnd.nextFloat() * 3.5f;
            float cx = (b.x0 + b.x1) / 2, cy = (b.y0 + b.y1) / 2, dx = b.doorX - cx, dy = b.doorY - cy;
            float d = (float) Math.sqrt(dx * dx + dy * dy) + 0.001f;
            int k = knockNext;
            knockX[k] = b.doorX;
            knockY[k] = b.doorY;
            knockDx[k] = dx / d;
            knockDy[k] = dy / d;
            knockAt[k] = w.time;
            knockNext = (k + 1) % MAX_KNOCKS;
            w.emit(Sfx.POUND, b.doorX, b.doorY);
            if (b.lurkers >= 3 && w.rnd.nextFloat() < 0.4f) w.emit(Sfx.GROAN, b.doorX, b.doorY);
            // Police and soldiers who hear it know what's in there (the radio says so once).
            if (!b.infestKnown && (heard.type == Entity.COP || heard.type == Entity.SOLDIER)) {
                b.infestKnown = true;
                w.say((heard.type == Entity.COP ? "Police: " : "Army: ") + "banging behind a door on " + city.placeName(b.doorX, b.doorY) + ". The dead are inside.");
            }
        }
    }

    // ---- The dead trapped in parked cars ----

    static final byte CAR_TRAPPED = 1, CAR_PUT_DOWN = 2;
    static final int MAX_TRAPPED = Platform.big(10, 25);
    private final ArrayList<Fleet.Vehicle> trapped = new ArrayList<Fleet.Vehicle>();
    private boolean scanned;

    private static boolean plainParked(Fleet.Vehicle v) {
        return v.type == Fleet.CAR && v.parked && !v.broken && !v.removedFromFleet && v.kind == 0 && v.riders.isEmpty() && v.player == null;
    }

    private void cars(float dt) {
        if (!scanned) {
            // (After a load: the cars already holding someone, kept in the save with the car.)
            scanned = true;
            for (int i = 0, n = w.fleet.vehicles.size(); i < n; i++) {
                Fleet.Vehicle v = w.fleet.vehicles.get(i);
                if (v.deadInside == CAR_TRAPPED) trapped.add(v);
            }
        }
        if (w.outbreak && (carAddT -= dt) <= 0) {
            carAddT = 18 + w.rnd.nextFloat() * 20;
            int n = w.fleet.vehicles.size();
            for (int tries = 0; tries < 40 && n > 0 && trapped.size() < MAX_TRAPPED; tries++) {
                Fleet.Vehicle v = w.fleet.vehicles.get(w.rnd.nextInt(n));
                if (v.deadInside != 0 || !plainParked(v)) continue;
                v.deadInside = CAR_TRAPPED;
                trapped.add(v);
                break;
            }
        }
        if ((carT -= dt) > 0) return;
        carT = 0.5f;
        for (int i = trapped.size() - 1; i >= 0; i--) {
            Fleet.Vehicle v = trapped.get(i);
            if (v.rockT > 0) v.rockT = Math.max(0, v.rockT - 0.5f);
            if (v.deadInside != CAR_TRAPPED || v.removedFromFleet || v.broken || !v.parked || !v.riders.isEmpty() || v.player != null) {
                if (v.deadInside == CAR_TRAPPED) v.deadInside = 0;
                trapped.remove(i);
                continue;
            }
            Entity near = null, shooter = null;
            float nd = 1e9f;
            for (int k = 0, m = w.spatial.gatherLiving(v.x, v.y, 70); k < m; k++) {
                Entity o = w.gathered[k];
                if (o.dead || o.ride != null) continue;
                float dx = o.x - v.x, dy = o.y - v.y, d = dx * dx + dy * dy;
                if (d > 70 * 70) continue;
                if (shooter == null && (o.type == Entity.COP || o.type == Entity.SOLDIER) && o.canShoot() && o.ammo > 0
                        && !o.raider && w.city.los(o.x, o.y, v.x, v.y)) shooter = o;
                if (d < nd) {
                    nd = d;
                    near = o;
                }
            }
            if (shooter != null) {
                // Put down through the glass: one shot, and the car's left with what's inside slumped over the wheel.
                shooter.ammo--;
                w.effects.tracer(shooter.x, shooter.y, v.x, v.y);
                w.emit(shooter.type == Entity.COP ? Sfx.PISTOL : Sfx.RIFLE, shooter.x, shooter.y);
                w.emit(Sfx.GLASS, v.x, v.y);
                v.deadInside = CAR_PUT_DOWN;
                v.rockT = 0;
                trapped.remove(i);
                continue;
            }
            if (near == null || nd > 45 * 45) continue;
            // Someone close: the car rocks, hands on the glass; the noise carries a little.
            if (v.rockT <= 0) {
                v.rockT = 1.4f;
                w.emit(Sfx.POUND, v.x, v.y);
                w.noise.noise(v.x, v.y, 70);
            }
            // Right by it, and now and then the door gives.
            if (nd < 16 * 16 && w.rnd.nextFloat() < 0.06f) {
                float[] p = w.city.findWalkable(v.x + (float) Math.cos(v.angle + 1.57f) * 8, v.y + (float) Math.sin(v.angle + 1.57f) * 8);
                if (p != null) {
                    Entity z = w.population.spawn(w.death.turnType(Entity.CIVILIAN), p[0], p[1]);
                    if (z != null) z.fresh = 0;
                    w.emit(Sfx.DOOR, v.x, v.y);
                    w.emit(Sfx.GROAN, v.x, v.y);
                }
                v.deadInside = 0;
                v.rockT = 0;
                trapped.remove(i);
            }
        }
    }

    // ---- Bloody footprints ----

    static final int MAX_PRINTS = Platform.big(500, 1500);
    final float[] printX = new float[MAX_PRINTS], printY = new float[MAX_PRINTS], printA = new float[MAX_PRINTS], printAt = new float[MAX_PRINTS];
    final boolean[] printLeft = new boolean[MAX_PRINTS];
    volatile int printN;
    private int printNext, scanFrom;
    private final ArrayList<Entity> bloody = new ArrayList<Entity>();

    private void prints() {
        // A slice of everyone each time: the dead feeding are marked to leave prints for a while after.
        int n = w.entities.size();
        int slice = Math.max(1, n / 8);
        for (int c = 0; c < slice && n > 0; c++) {
            if (scanFrom >= n) scanFrom = 0;
            Entity e = w.entities.get(scanFrom++);
            if (e.dead || !e.isZombie() || e.feedTimer <= 0) continue;
            if (e.bloodyT <= 0) {
                bloody.add(e);
                e.printX = e.x;
                e.printY = e.y;
            }
            e.bloodyT = 25;
        }
        for (int i = bloody.size() - 1; i >= 0; i--) {
            Entity e = bloody.get(i);
            e.bloodyT -= 0.25f;
            if (e.dead || e.bloodyT <= 0) {
                e.bloodyT = 0;
                bloody.remove(i);
                continue;
            }
            float dx = e.x - e.printX, dy = e.y - e.printY;
            if (dx * dx + dy * dy < 4.5f * 4.5f) continue;
            float a = (float) Math.atan2(dy, dx);
            e.printLeft = !e.printLeft;
            // (Fainter as the blood wears off: fewer prints in the last few seconds.)
            if (e.bloodyT < 8 && w.rnd.nextFloat() > e.bloodyT / 8f) {
                e.printX = e.x;
                e.printY = e.y;
                continue;
            }
            float side = e.printLeft ? 1.1f : -1.1f;
            int k = printNext;
            printX[k] = e.x - (float) Math.sin(a) * side;
            printY[k] = e.y + (float) Math.cos(a) * side;
            printA[k] = a;
            printAt[k] = w.time;
            printLeft[k] = e.printLeft;
            printNext = (k + 1) % MAX_PRINTS;
            if (printN < MAX_PRINTS) printN = printN + 1;
            e.printX = e.x;
            e.printY = e.y;
        }
    }

    void update(float dt) {
        if (w.outbreak && (doorT -= dt) <= 0) {
            doorT = 0.5f;
            doors();
        }
        cars(dt);
        if (w.gore && (printT -= dt) <= 0) {
            printT = 0.25f;
            prints();
        } else if (!w.gore && !bloody.isEmpty()) {
            for (Entity e : bloody) e.bloodyT = 0;
            bloody.clear();
        }
    }
}
