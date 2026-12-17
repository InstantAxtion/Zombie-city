package com.instantaxtion.zombiesandbox;

import java.util.ArrayList;

/**
 * ((1.8) The Dead.) What the dead do that nobody's fighting yet:
 * - doors that rattle and thump when someone walks past a building with the dead shut inside (police and soldiers who
 *   hear it know the place is infested);
 * - the dead trapped in the cars parked along the kerbs, the ones who turned at the wheel, pawing at the glass when the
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
    // (The cars parked along the kerbs are part of the painted map, City.CAR tiles: these are drawn over them.)

    static final byte CAR_TRAPPED = 1, CAR_PUT_DOWN = 2;
    static final int MAX_CARS = Platform.big(14, 32), MAX_TRAPPED = Platform.big(10, 25);
    final int[] carTile = new int[MAX_CARS];
    final byte[] carState = new byte[MAX_CARS];
    final boolean[] carVert = new boolean[MAX_CARS];
    final float[] carRock = new float[MAX_CARS];
    volatile int carN;

    private int trappedNow() {
        int n = 0;
        for (int i = 0; i < carN; i++) if (carState[i] == CAR_TRAPPED) n++;
        return n;
    }

    private void addCar() {
        City city = w.city;
        int size = city.w * city.h;
        for (int tries = 0; tries < 300; tries++) {
            int t = w.rnd.nextInt(size);
            if (city.tiles[t] != City.CAR || city.carKind.get(t) != 0) continue;
            int x = t % city.w, y = t / city.w;
            boolean lot = (x > 0 && city.tiles[t - 1] == City.LOT) || (x < city.w - 1 && city.tiles[t + 1] == City.LOT)
                    || (y > 0 && city.tiles[t - city.w] == City.LOT) || (y < city.h - 1 && city.tiles[t + city.w] == City.LOT);
            boolean taken = false;
            for (int i = 0; i < carN && !taken; i++) taken = carTile[i] == t;
            if (taken) continue;
            // A free slot: one where the door gave, else the oldest put down, else a new one.
            int slot = -1;
            for (int i = 0; i < carN && slot < 0; i++) if (carState[i] == 0) slot = i;
            for (int i = 0; i < carN && slot < 0; i++) if (carState[i] == CAR_PUT_DOWN) slot = i;
            if (slot < 0) {
                if (carN >= MAX_CARS) return;
                slot = carN;
            }
            carTile[slot] = t;
            carVert[slot] = lot || city.roadDir[t] == 1;
            carRock[slot] = 0;
            carState[slot] = CAR_TRAPPED;
            if (slot == carN) carN = carN + 1;
            return;
        }
    }

    private void cars(float dt) {
        if (w.outbreak && (carAddT -= dt) <= 0) {
            carAddT = 18 + w.rnd.nextFloat() * 20;
            if (trappedNow() < MAX_TRAPPED) addCar();
        }
        if ((carT -= dt) > 0) return;
        carT = 0.5f;
        City city = w.city;
        for (int i = 0; i < carN; i++) {
            if (carRock[i] > 0) carRock[i] = Math.max(0, carRock[i] - 0.5f);
            if (carState[i] != CAR_TRAPPED) continue;
            int t = carTile[i];
            // (Burnt out, or cleared off the road: nobody in it any more.)
            if (city.tiles[t] != City.CAR || city.carKind.get(t) != 0) {
                carState[i] = 0;
                continue;
            }
            float x = (t % city.w + 0.5f) * City.T, y = (t / city.w + 0.5f) * City.T;
            Entity near = null, shooter = null;
            float nd = 1e9f;
            for (int k = 0, m = w.spatial.gatherLiving(x, y, 70); k < m; k++) {
                Entity o = w.gathered[k];
                if (o.dead || o.ride != null) continue;
                float dx = o.x - x, dy = o.y - y, d = dx * dx + dy * dy;
                if (d > 70 * 70) continue;
                if (shooter == null && (o.type == Entity.COP || o.type == Entity.SOLDIER) && o.canShoot() && o.ammo > 0
                        && !o.raider && city.los(o.x, o.y, x, y)) shooter = o;
                if (d < nd) {
                    nd = d;
                    near = o;
                }
            }
            if (shooter != null) {
                // Put down through the glass: one shot, and what's inside left slumped over the wheel.
                shooter.ammo--;
                w.effects.tracer(shooter.x, shooter.y, x, y);
                w.emit(shooter.type == Entity.COP ? Sfx.PISTOL : Sfx.RIFLE, shooter.x, shooter.y);
                w.emit(Sfx.GLASS, x, y);
                carState[i] = CAR_PUT_DOWN;
                carRock[i] = 0;
                continue;
            }
            if (near == null || nd > 45 * 45) continue;
            // Someone close: the car rocks, hands on the glass; the noise carries a little.
            if (carRock[i] <= 0) {
                carRock[i] = 1.5f;
                w.emit(Sfx.POUND, x, y);
                w.noise.noise(x, y, 70);
            }
            // Right by it, and now and then the door gives.
            if (nd < 18 * 18 && w.rnd.nextFloat() < 0.06f) {
                float side = carVert[i] ? 1 : 0;
                float[] p = city.findWalkable(x + side * 9, y + (1 - side) * 9);
                if (p != null) {
                    Entity z = w.population.spawn(w.death.turnType(Entity.CIVILIAN), p[0], p[1]);
                    if (z != null) z.fresh = 0;
                    w.emit(Sfx.DOOR, x, y);
                    w.emit(Sfx.GROAN, x, y);
                }
                carState[i] = 0;
                carRock[i] = 0;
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

    /** One of the dead with blood on its feet (from a bite, or feeding): prints for the next 25 seconds. */
    void bloodied(Entity e) {
        if (!w.gore) return;
        if (e.bloodyT <= 0) {
            bloody.add(e);
            e.printX = e.x;
            e.printY = e.y;
        }
        e.bloodyT = 25;
    }

    private void prints() {
        // A slice of everyone each time: the dead feeding are marked to leave prints for a while after.
        int n = w.entities.size();
        int slice = Math.max(1, n / 8);
        for (int c = 0; c < slice && n > 0; c++) {
            if (scanFrom >= n) scanFrom = 0;
            Entity e = w.entities.get(scanFrom++);
            if (e.dead || !e.isZombie() || e.feedTimer <= 0) continue;
            bloodied(e);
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

    void write(java.io.DataOutputStream out) throws java.io.IOException {
        int n = carN;
        out.writeInt(n);
        for (int i = 0; i < n; i++) {
            out.writeInt(carTile[i]);
            out.writeByte(carState[i]);
            out.writeBoolean(carVert[i]);
        }
    }

    void read(java.io.DataInputStream in) throws java.io.IOException {
        int saved = in.readInt(), n = 0;
        for (int i = 0; i < saved; i++) {
            int t = in.readInt();
            byte st = in.readByte();
            boolean v = in.readBoolean();
            if (n >= MAX_CARS || t < 0 || t >= w.city.w * w.city.h) continue;
            carTile[n] = t;
            carState[n] = st;
            carVert[n] = v;
            n++;
        }
        carN = n;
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
