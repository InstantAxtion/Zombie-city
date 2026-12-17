package com.instantaxtion.zombiesandbox;

import java.util.ArrayList;

/**
 * ((1.4) The city changes as it goes: weeds pushing up through the roads once nobody's keeping them, belongings
 * dropped in the streets by people running, survivors' messages sprayed on the walls (and an arrow to the nearest
 * safe zone), "DEAD INSIDE" on the doors of places the dead were found, bodies drifting in the water (with gore on),
 * and before it all, kids cooling off at an open fire hydrant.
 */
final class Decay {
    private final World w;

    Decay(World w) {
        this.w = w;
    }

    private float weedT = 4, litterT = 1, sprayT = 10, floatT = 30, hydrantCd = 150, hydrantT;
    private boolean floatSaid;

    // ---- Weeds ----
    // (Filled in order and counted last, so the drawing, on its own thread, only ever sees ones already written.)

    static final int MAX_WEEDS = Platform.big(600, 1800);
    final float[] weedX = new float[MAX_WEEDS], weedY = new float[MAX_WEEDS], weedBorn = new float[MAX_WEEDS];
    volatile int weedN;

    private void weeds() {
        if (weedN >= MAX_WEEDS) return;
        // Slowly while people still use the streets; faster once the city has fallen; not at all while it's rebuilt.
        int add = w.aftermath == World.AFTER_FALLEN ? 8 : w.aftermath == World.AFTER_RECOVERY ? 0 : 2;
        City city = w.city;
        int n = weedN;
        for (int k = 0, tries = 0; k < add && tries < add * 6 && n < MAX_WEEDS; tries++) {
            int tx = w.rnd.nextInt(city.w), ty = w.rnd.nextInt(city.h);
            byte t = city.tiles[ty * city.w + tx];
            if (t != City.ROAD && t != City.SIDEWALK && t != City.PLAZA && t != City.LOT) continue;
            // Along the kerbs and in the cracks: kept to the edges of a tile, not the middle of a lane.
            float fx = w.rnd.nextFloat(), fy = w.rnd.nextFloat();
            if (t == City.ROAD && fx > 0.2f && fx < 0.8f && fy > 0.2f && fy < 0.8f) continue;
            weedX[n] = (tx + fx) * City.T;
            weedY[n] = (ty + fy) * City.T;
            weedBorn[n] = w.time;
            n++;
            k++;
        }
        weedN = n;
    }

    // ---- Belongings dropped in the street ----

    static final int MAX_LITTER = Platform.big(300, 900);
    /** Kinds: a suitcase, a backpack, a shopping bag, a shoe, a teddy bear, a phone. */
    static final int L_CASE = 0, L_PACK = 1, L_BAG = 2, L_SHOE = 3, L_BEAR = 4, L_PHONE = 5, L_KINDS = 6;
    final float[] litX = new float[MAX_LITTER], litY = new float[MAX_LITTER], litA = new float[MAX_LITTER];
    final byte[] litK = new byte[MAX_LITTER];
    volatile int litN;
    private int litNext;

    private void litter() {
        int n = w.entities.size();
        if (n == 0) return;
        for (int c = 0; c < 25; c++) {
            Entity e = w.entities.get(w.rnd.nextInt(n));
            if (e.dead || e.type != Entity.CIVILIAN || e.ride != null || e.inmate) continue;
            if (e.fleeTimer <= 0 && e.task != Dispatch.T_SEEK) continue;
            if (e.vx * e.vx + e.vy * e.vy < 4 || w.rnd.nextFloat() > 0.05f) continue;
            drop(e.x + w.rnd.nextFloat() * 4 - 2, e.y + w.rnd.nextFloat() * 4 - 2, w.rnd.nextInt(L_KINDS));
        }
    }

    private void drop(float x, float y, int kind) {
        int i = litNext;
        litX[i] = x;
        litY[i] = y;
        litA[i] = w.rnd.nextFloat() * World.TAU;
        litK[i] = (byte) kind;
        litNext = (litNext + 1) % MAX_LITTER;
        if (litN < MAX_LITTER) litN = litN + 1;
    }

    // ---- Messages on the walls ----

    static final String[] WORDS = {"THE END IS HERE", "GOD HELP US", "AIM FOR THE HEAD", "DON'T GET BITTEN", "STAY QUIET", "THEY HEAR YOU",
            "NO FOOD INSIDE", "LOOTERS WILL BE SHOT", "WE WERE HERE", "MOM I'M OK - GONE TO THE ZONE", "THEY'RE NOT PEOPLE ANYMORE",
            "RUN", "DON'T TRUST THE RADIO", "WHERE IS THE ARMY?", "HELP", "BURN THE BODIES", "STAY INSIDE", "IT'S NOT THE FLU"};
    static final String[] AFTER_WORDS = {"WE SURVIVED", "NEVER FORGET", "REBUILD", "THANK YOU", "WELCOME HOME", "STILL HERE"};
    /** Special ones: an arrow to the nearest safe zone, and "DEAD INSIDE" by a door. */
    static final int SPRAY_ZONE = -1, SPRAY_DEAD = -2, SPRAY_AFTER = 1000;

    /** Each: x, y, angle of the wall (degrees), arrow angle (radians, for SPRAY_ZONE), colour; and which words. */
    static final class Spray {
        float x, y, wall, arrow;
        int color, words;
    }

    private final ArrayList<Spray> sprays = new ArrayList<Spray>();
    volatile Spray[] shownSprays = new Spray[0];
    static final int MAX_SPRAYS = Platform.big(60, 160);
    private static final int[] PAINT = {0xFFE53935, 0xFF1E88E5, 0xFF43A047, 0xFFFDD835, 0xFFF5F5F5, 0xFF8E24AA, 0xFFFF7043};
    private final java.util.IdentityHashMap<City.Building, Boolean> deadMarked = new java.util.IdentityHashMap<City.Building, Boolean>();

    private void spray() {
        if (sprays.size() >= MAX_SPRAYS) return;
        boolean after = w.aftermath == World.AFTER_RECOVERY;
        // "DEAD INSIDE" by the door of a place the dead were found in, by police or soldiers going past.
        for (int i = 0, n = w.city.buildings.size(), c = 0; i < Math.min(n, 200) && c < 1; i++) {
            City.Building b = w.city.buildings.get(w.rnd.nextInt(n));
            if (!b.infestKnown || b.collapsed || deadMarked.containsKey(b)) continue;
            boolean seen = false;
            for (int k = 0, m = w.spatial.gatherArmed(b.doorX, b.doorY, 50); k < m && !seen; k++) {
                Entity o = w.gathered[k];
                seen = !o.dead && (o.type == Entity.COP || o.type == Entity.SOLDIER) && Math.abs(o.x - b.doorX) < 50 && Math.abs(o.y - b.doorY) < 50;
            }
            if (!seen) continue;
            deadMarked.put(b, Boolean.TRUE);
            float bx = (b.x0 + b.x1) / 2, by = (b.y0 + b.y1) / 2;
            Spray s = onWall(b, b.doorX + (b.doorX - bx) * 0.02f, b.doorY + (b.doorY - by) * 0.02f, 7);
            if (s != null) {
                s.words = SPRAY_DEAD;
                s.color = 0xFFE53935;
                add(s);
            }
            c++;
        }
        // Someone with a minute to spare and a can of paint.
        int n = w.entities.size();
        if (n == 0) return;
        for (int c = 0; c < 20; c++) {
            Entity e = w.entities.get(w.rnd.nextInt(n));
            if (e.dead || e.type != Entity.CIVILIAN || e.fleeTimer > 0 || e.ride != null || e.infected || e == w.controlled) continue;
            if (!after && w.spatial.countZombiesNear(e.x, e.y, 150) > 0) continue;
            City.Building b = null;
            for (int k = 0; k < 8 && b == null; k++) {
                double a = k * Math.PI / 4;
                b = w.city.buildingAt(e.x + (float) Math.cos(a) * 14, e.y + (float) Math.sin(a) * 14);
            }
            if (b == null || w.city.insideOf(e.x, e.y) == b) continue;
            Spray s = onWall(b, e.x, e.y, 0);
            if (s == null) continue;
            s.color = PAINT[w.rnd.nextInt(PAINT.length)];
            if (after) s.words = SPRAY_AFTER + w.rnd.nextInt(AFTER_WORDS.length);
            else {
                Dispatch.SafeZone z = nearestZone(s.x, s.y);
                if (z != null && w.rnd.nextFloat() < 0.3f) {
                    s.words = SPRAY_ZONE;
                    s.arrow = (float) Math.atan2(z.y - s.y, z.x - s.x);
                } else s.words = w.rnd.nextInt(WORDS.length);
            }
            add(s);
            e.talkTimer = 1.5f;
            return;
        }
    }

    private Dispatch.SafeZone nearestZone(float x, float y) {
        Dispatch.SafeZone best = null;
        float bd = Float.MAX_VALUE;
        for (int i = 0; i < w.dispatch.zones.size(); i++) {
            Dispatch.SafeZone z = w.dispatch.zones.get(i);
            if (z.removed || !z.open) continue;
            float d = (z.x - x) * (z.x - x) + (z.y - y) * (z.y - y);
            if (d < bd) {
                bd = d;
                best = z;
            }
        }
        return best;
    }

    /** A spot on the building's wall nearest (x, y), just outside it, and the way the wall runs. */
    private Spray onWall(City.Building b, float x, float y, float along) {
        float px = Math.max(b.x0, Math.min(b.x1, x)), py = Math.max(b.y0, Math.min(b.y1, y));
        float dl = Math.abs(px - b.x0), dr = Math.abs(b.x1 - px), dt = Math.abs(py - b.y0), db = Math.abs(b.y1 - py);
        float m = Math.min(Math.min(dl, dr), Math.min(dt, db));
        Spray s = new Spray();
        if (m == dt || m == db) {
            s.x = Math.max(b.x0 + 8, Math.min(b.x1 - 8, px + along));
            s.y = m == dt ? b.y0 - 2.2f : b.y1 + 2.2f;
            s.wall = 0;
        } else {
            s.x = m == dl ? b.x0 - 2.2f : b.x1 + 2.2f;
            s.y = Math.max(b.y0 + 8, Math.min(b.y1 - 8, py + along));
            s.wall = m == dl ? -90 : 90;
        }
        // Not on top of another.
        for (int i = 0; i < sprays.size(); i++) {
            Spray o = sprays.get(i);
            if (Math.abs(o.x - s.x) < 16 && Math.abs(o.y - s.y) < 16) return null;
        }
        return s;
    }

    private void add(Spray s) {
        sprays.add(s);
        shownSprays = sprays.toArray(new Spray[0]);
    }

    /** The words for the drawing. */
    static String words(Spray s) {
        if (s.words == SPRAY_ZONE) return "SAFE ZONE";
        if (s.words == SPRAY_DEAD) return "DEAD INSIDE";
        if (s.words >= SPRAY_AFTER) return AFTER_WORDS[Math.min(AFTER_WORDS.length - 1, s.words - SPRAY_AFTER)];
        return WORDS[Math.max(0, Math.min(WORDS.length - 1, s.words))];
    }

    // ---- In the water ----

    /** Bodies in the water: x, y, way it drifts (x, y), seconds left. Snapshot for the drawing. */
    private final ArrayList<float[]> floaters = new ArrayList<float[]>();
    volatile float[] shownFloaters = new float[0];
    private int floatFrame;

    private boolean wet(float x, float y) {
        int tx = City.fl(x / City.T), ty = City.fl(y / City.T);
        if (tx < 0 || ty < 0 || tx >= w.city.w || ty >= w.city.h) return false;
        return w.city.tiles[ty * w.city.w + tx] == City.WATER;
    }

    private void newFloater() {
        if (!w.gore || floaters.size() >= 8 || w.civiliansLost + w.copsLost + w.soldiersLost < 30) return;
        City city = w.city;
        for (int k = 0; k < 60; k++) {
            int tx = 1 + w.rnd.nextInt(Math.max(1, city.w - 2)), ty = 1 + w.rnd.nextInt(Math.max(1, city.h - 2));
            if (city.tiles[ty * city.w + tx] != City.WATER || city.tiles[ty * city.w + tx + 1] != City.WATER || city.tiles[(ty + 1) * city.w + tx] != City.WATER
                    || city.tiles[ty * city.w + tx - 1] != City.WATER || city.tiles[(ty - 1) * city.w + tx] != City.WATER) continue;
            float a = w.rnd.nextFloat() * World.TAU;
            floaters.add(new float[]{(tx + 0.5f) * City.T, (ty + 0.5f) * City.T, (float) Math.cos(a) * 3, (float) Math.sin(a) * 3, 150, w.rnd.nextFloat() * World.TAU});
            if (!floatSaid) {
                floatSaid = true;
                float x = (tx + 0.5f) * City.T, y = (ty + 0.5f) * City.T;
                w.dispatch.say(Dispatch.WHO_INFO, null, "News: Bodies are drifting in the water off " + w.city.placeName(x, y) + ".", x, y);
            }
            return;
        }
    }

    private void floaters(float dt) {
        if (floaters.isEmpty()) return;
        for (int i = floaters.size() - 1; i >= 0; i--) {
            float[] f = floaters.get(i);
            f[4] -= dt;
            if (f[4] <= 0) {
                floaters.remove(i);
                continue;
            }
            float nx = f[0] + f[2] * dt, ny = f[1] + f[3] * dt;
            if (wet(nx, ny)) {
                f[0] = nx;
                f[1] = ny;
            } else {
                // Turned by the bank.
                float a = (float) Math.atan2(f[3], f[2]) + (w.rnd.nextBoolean() ? 1.6f : -1.6f);
                f[2] = (float) Math.cos(a) * 3;
                f[3] = (float) Math.sin(a) * 3;
            }
            f[5] += dt * 0.15f;
        }
        // ((1.6) Copied for the drawing every third step, not every one.)
        if (++floatFrame % 3 != 0 && shownFloaters.length == floaters.size() * 4) return;
        float[] s = new float[floaters.size() * 4];
        for (int i = 0; i < floaters.size(); i++) {
            float[] f = floaters.get(i);
            s[i * 4] = f[0];
            s[i * 4 + 1] = f[1];
            s[i * 4 + 2] = f[5];
            s[i * 4 + 3] = Math.min(1, f[4] / 10);
        }
        shownFloaters = s;
    }

    // ---- An open fire hydrant ----

    /** Where the water is coming up: x, y; null for none. */
    volatile float[] hydrant;

    private void hydrants(float dt) {
        float[] h = hydrant;
        if (h != null) {
            if ((hydrantT -= dt) <= 0 || w.outbreak) {
                hydrant = null;
                return;
            }
            for (int k = 0; k < 3; k++) {
                if (w.rnd.nextFloat() > dt * 30) continue;
                float a = w.rnd.nextFloat() * World.TAU, sp = 8 + w.rnd.nextFloat() * 14;
                w.effects.particle(h[0], h[1], (float) Math.cos(a) * sp, (float) Math.sin(a) * sp, 0.5f + w.rnd.nextFloat() * 0.5f, 1.1f, 0xC0A8D8F0, World.P_DOT);
            }
            return;
        }
        if (w.outbreak || w.aftermath != World.AFTER_NONE || (hydrantCd -= dt) > 0) return;
        hydrantCd = 240 + w.rnd.nextFloat() * 180;
        City city = w.city;
        for (int k = 0; k < 80; k++) {
            int tx = 1 + w.rnd.nextInt(Math.max(1, city.w - 2)), ty = 1 + w.rnd.nextInt(Math.max(1, city.h - 2));
            if (city.tiles[ty * city.w + tx] != City.SIDEWALK) continue;
            // On the kerb, beside the road.
            int dx = 0, dy = 0;
            if (city.tiles[ty * city.w + tx + 1] == City.ROAD) dx = 1;
            else if (city.tiles[ty * city.w + tx - 1] == City.ROAD) dx = -1;
            else if (city.tiles[(ty + 1) * city.w + tx] == City.ROAD) dy = 1;
            else if (city.tiles[(ty - 1) * city.w + tx] == City.ROAD) dy = -1;
            else continue;
            float x = (tx + 0.5f + dx * 0.35f) * City.T, y = (ty + 0.5f + dy * 0.35f) * City.T;
            if (!w.city.inTown(x, y)) continue;
            hydrant = new float[]{x, y};
            hydrantT = 60 + w.rnd.nextFloat() * 40;
            w.effects.decal(x + dx * City.T * 0.6f, y + dy * City.T * 0.6f, City.T * 0.9f, 0x5590B8D0, World.D_PUDDLE, 0);
            w.dispatch.say(Dispatch.WHO_INFO, null, "Somebody's opened a fire hydrant on " + w.city.placeName(x, y) + ". The kids are running through the spray.", x, y);
            w.stats.card("An open fire hydrant on " + w.city.placeName(x, y), x, y);
            return;
        }
    }

    void update(float dt) {
        // ((1.5) Wear and tear switched off in Settings: nothing new, and what's there isn't drawn.)
        if (!w.wear) {
            hydrant = null;
            return;
        }
        hydrants(dt);
        if (!floaters.isEmpty()) floaters(dt);
        if (!w.outbreak && w.aftermath == World.AFTER_NONE) return;
        if ((weedT -= dt) <= 0) {
            weedT = 4;
            weeds();
            // Afterwards the crews clear the streets a little at a time (the writing on the walls is left).
            if (w.aftermath == World.AFTER_RECOVERY) {
                if (weedN > 0) weedN = Math.max(0, weedN - 6);
                if (litN > 0) {
                    litN = Math.max(0, litN - 4);
                    litNext = litN % MAX_LITTER;
                }
            }
        }
        if (w.outbreak && (litterT -= dt) <= 0) {
            litterT = 1;
            litter();
        }
        if ((sprayT -= dt) <= 0) {
            sprayT = 12 + w.rnd.nextFloat() * 8;
            if (w.outbreak || w.aftermath == World.AFTER_RECOVERY) spray();
        }
        if (w.outbreak && (floatT -= dt) <= 0) {
            floatT = 40 + w.rnd.nextFloat() * 40;
            newFloater();
        }
    }

    void write(java.io.DataOutputStream out) throws java.io.IOException {
        int n = weedN;
        out.writeInt(n);
        for (int i = 0; i < n; i++) {
            out.writeFloat(weedX[i]);
            out.writeFloat(weedY[i]);
            out.writeFloat(weedBorn[i]);
        }
        int ln = litN;
        out.writeInt(ln);
        out.writeInt(litNext);
        for (int i = 0; i < ln; i++) {
            out.writeFloat(litX[i]);
            out.writeFloat(litY[i]);
            out.writeFloat(litA[i]);
            out.writeByte(litK[i]);
        }
        out.writeInt(sprays.size());
        for (Spray s : sprays) {
            out.writeFloat(s.x);
            out.writeFloat(s.y);
            out.writeFloat(s.wall);
            out.writeFloat(s.arrow);
            out.writeInt(s.color);
            out.writeInt(s.words);
        }
        out.writeInt(deadMarked.size());
        for (City.Building b : deadMarked.keySet()) out.writeInt(w.city.buildings.indexOf(b));
        out.writeBoolean(floatSaid);
    }

    void read(java.io.DataInputStream in) throws java.io.IOException {
        // ((1.7) Every entry read even past what fits here (a desktop save opened on a phone holds more): stopping
        // short left the rest in the file to be read as whatever came next.)
        int saved = in.readInt(), n = 0;
        for (int i = 0; i < saved; i++) {
            float x = in.readFloat(), y = in.readFloat(), born = in.readFloat();
            if (n >= MAX_WEEDS) continue;
            weedX[n] = x;
            weedY[n] = y;
            weedBorn[n] = born;
            n++;
        }
        weedN = n;
        int savedLit = in.readInt(), ln = 0;
        int next = in.readInt();
        for (int i = 0; i < savedLit; i++) {
            float x = in.readFloat(), y = in.readFloat(), a = in.readFloat();
            byte k = in.readByte();
            if (ln >= MAX_LITTER) continue;
            litX[ln] = x;
            litY[ln] = y;
            litA[ln] = a;
            litK[ln] = k;
            ln++;
        }
        litN = ln;
        litNext = savedLit > MAX_LITTER ? 0 : Math.max(0, next) % MAX_LITTER;
        sprays.clear();
        for (int i = 0, m = in.readInt(); i < m; i++) {
            Spray s = new Spray();
            s.x = in.readFloat();
            s.y = in.readFloat();
            s.wall = in.readFloat();
            s.arrow = in.readFloat();
            s.color = in.readInt();
            s.words = in.readInt();
            sprays.add(s);
        }
        shownSprays = sprays.toArray(new Spray[0]);
        deadMarked.clear();
        for (int i = 0, m = in.readInt(); i < m; i++) {
            int idx = in.readInt();
            if (idx >= 0 && idx < w.city.buildings.size()) deadMarked.put(w.city.buildings.get(idx), Boolean.TRUE);
        }
        floatSaid = in.readBoolean();
        floaters.clear();
        shownFloaters = new float[0];
        hydrant = null;
    }
}
