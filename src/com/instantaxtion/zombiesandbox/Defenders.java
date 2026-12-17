package com.instantaxtion.zombiesandbox;

import java.util.ArrayList;

/**
 * ((1.2) The police and the army doing more than shoot: patrol cars with their loudspeakers telling people where to go,
 * a plane scattering leaflets over the city, tear gas into a riot, smoke grenades popped by someone cut off so the dead
 * lose sight of them, helicopters dropping supplies onto the roofs of groups holding out, and afterwards an honour guard
 * for the fallen and a medal for whoever did the most.
 */
final class Defenders {
    private final World w;

    Defenders(World w) {
        this.w = w;
    }

    private float paT = 3, paSaid = -999, leafletCd = 200, gasT = 2, smokeT = 2.5f, dropCd = 90, honourT = -1;
    private boolean gasSaid, honoured;

    // ---- Clouds: tear gas and smoke ----

    /** x, y, radius, seconds left, kind (0 smoke, 1 gas). */
    private final ArrayList<float[]> clouds = new ArrayList<float[]>();

    boolean hasClouds() {
        return !clouds.isEmpty();
    }

    /** Whether the smoke hides one from the other: either of them inside a cloud. */
    boolean blinded(float ax, float ay, float bx, float by) {
        for (int i = 0; i < clouds.size(); i++) {
            float[] c = clouds.get(i);
            float r2 = c[2] * c[2];
            if ((ax - c[0]) * (ax - c[0]) + (ay - c[1]) * (ay - c[1]) < r2 || (bx - c[0]) * (bx - c[0]) + (by - c[1]) * (by - c[1]) < r2) return true;
        }
        return false;
    }

    private void cloud(float x, float y, float r, float life, int kind) {
        clouds.add(new float[]{x, y, r, life, kind});
        w.emit(Sfx.LAUNCHER, x, y);
    }

    private void clouds(float dt) {
        for (int i = clouds.size() - 1; i >= 0; i--) {
            float[] c = clouds.get(i);
            c[3] -= dt;
            if (c[3] <= 0) {
                clouds.remove(i);
                continue;
            }
            // The cloud itself: puffs rolling out of it, thinning at the end.
            int puffs = c[3] > 4 ? 2 : 1;
            for (int k = 0; k < puffs; k++) {
                if (w.rnd.nextFloat() > dt * 20) continue;
                float a = w.rnd.nextFloat() * World.TAU, r = w.rnd.nextFloat() * c[2] * 0.7f;
                int col = c[4] == 1 ? 0x90E6EAD8 : 0x90C8CACC;
                w.effects.particle(c[0] + (float) Math.cos(a) * r, c[1] + (float) Math.sin(a) * r, (float) Math.cos(a) * 4, (float) Math.sin(a) * 4,
                        3.5f + w.rnd.nextFloat() * 2, c[2] * 0.55f, col, World.P_SMOKE);
            }
        }
    }

    /** After a load: any honour guard still standing is let go (who was in it isn't kept). */
    private boolean loaded;

    void update(float dt) {
        if (loaded) {
            loaded = false;
            for (City.Facility f : w.city.facilities) {
                if (f.kind != City.FACILITY_POLICE) continue;
                for (int i = 0, n = w.entities.size(); i < n; i++) {
                    Entity e = w.entities.get(i);
                    if (!e.dead && e.task == Dispatch.T_HOLD && (e.type == Entity.COP || e.type == Entity.SOLDIER)
                            && World.hypot(e.postX - f.gateX, e.postY - f.gateY) < 60) Dispatch.release(e);
                }
            }
        }
        if (!clouds.isEmpty()) clouds(dt);
        if ((paT -= dt) <= 0) {
            paT = 4;
            loudspeakers();
        }
        leaflets(dt);
        if ((gasT -= dt) <= 0) {
            gasT = 4;
            tearGas();
        }
        if ((smokeT -= dt) <= 0) {
            smokeT = 2.5f;
            smoke();
        }
        drops(dt);
        honour(dt);
    }

    // ---- Patrol cars on the loudspeaker ----

    private void loudspeakers() {
        if (!w.outbreak || w.alert < 1 || w.aftermath != World.AFTER_NONE || !w.dispatch.hasRoom()) return;
        for (int i = 0, n = w.fleet.vehicles.size(); i < n; i++) {
            Fleet.Vehicle v = w.fleet.vehicles.get(i);
            if (v.type != Fleet.CRUISER || v.broken || v.parked || Math.abs(v.speed) < 2) continue;
            int sent = 0;
            for (int k = 0, m = w.spatial.gatherLiving(v.x, v.y, 120); k < m; k++) {
                Entity e = w.gathered[k];
                if (e.dead || e.type != Entity.CIVILIAN || e == w.controlled || e.raider || e.militia || e.infected || e.gather != null) continue;
                if ((e.x - v.x) * (e.x - v.x) + (e.y - v.y) * (e.y - v.y) > 120 * 120) continue;
                e.aware = true;
                e.heardZone = true;
                if (e.task == Dispatch.T_NONE && e.leader == null && e.holdout == null && e.base == null && w.rnd.nextFloat() < 0.6f) {
                    e.task = Dispatch.T_SEEK;
                    sent++;
                }
            }
            v.paAt = w.time;
            if (sent >= 3 && w.time - paSaid > 45) {
                paSaid = w.time;
                w.dispatch.say(Dispatch.WHO_POLICE, null, "Police (loudspeaker): This is the police. Everyone on " + w.city.placeName(v.x, v.y)
                        + ", leave your homes and go to the nearest safe zone. Do not approach the infected.", v.x, v.y);
            }
        }
    }

    // ---- Leaflets from a plane ----

    /** The plane: where, which way, and where it's going. For the drawing. */
    volatile float planeX, planeY, planeAngle;
    volatile boolean planeOn;
    private float pvx, pvy, dropEvery;
    /** Leaflets: x, y, height, sideways drift, angle, seconds on the ground. */
    private final ArrayList<float[]> paper = new ArrayList<float[]>();
    volatile float[] shownPaper = new float[0];
    private int paperFrame;

    private void leaflets(float dt) {
        if (planeOn) {
            planeX += pvx * dt;
            planeY += pvy * dt;
            if ((dropEvery -= dt) <= 0) {
                dropEvery = 0.12f;
                if (paper.size() < 360)
                    for (int k = 0; k < 3; k++)
                        paper.add(new float[]{planeX + w.rnd.nextFloat() * 30 - 15, planeY + w.rnd.nextFloat() * 30 - 15, 60 + w.rnd.nextFloat() * 30,
                                w.rnd.nextFloat() * 2 - 1, w.rnd.nextFloat() * World.TAU, 0});
                // Those below pick them up: where the safe zones are.
                if (w.rnd.nextFloat() < dt * 8) {
                    for (int k = 0, m = w.spatial.gatherLiving(planeX, planeY, 160); k < m; k++) {
                        Entity e = w.gathered[k];
                        if (e.dead || e.type != Entity.CIVILIAN || e == w.controlled || e.infected || e.raider) continue;
                        e.aware = true;
                        e.heardZone = true;
                    }
                }
            }
            if (planeX < -400 || planeY < -400 || planeX > w.city.worldW() + 400 || planeY > w.city.worldH() + 400) planeOn = false;
        } else {
            leafletCd -= dt;
            if (leafletCd <= 0) {
                leafletCd = 360 + w.rnd.nextFloat() * 120;
                if (w.airDrops && w.outbreak && w.alert >= 2 && w.aftermath == World.AFTER_NONE && w.dispatch.hasRoom()) fly();
            }
        }
        if (paper.isEmpty()) return;
        for (int i = paper.size() - 1; i >= 0; i--) {
            float[] p = paper.get(i);
            if (p[2] > 0) {
                p[2] -= dt * 9;
                p[0] += (p[3] * 10 + (float) Math.sin(w.time * 2 + i) * 6) * dt;
                p[1] += (float) Math.cos(w.time * 1.7f + i) * 5 * dt;
                p[4] += dt * 3;
                if (p[2] < 0) p[2] = 0;
            } else if ((p[5] += dt) > 120) paper.remove(i);
        }
        if (++paperFrame % 3 == 0) {
            float[] s = new float[paper.size() * 4];
            for (int i = 0; i < paper.size(); i++) {
                float[] p = paper.get(i);
                s[i * 4] = p[0];
                s[i * 4 + 1] = p[1];
                s[i * 4 + 2] = p[2];
                s[i * 4 + 3] = p[4];
            }
            shownPaper = s;
        }
    }

    private void fly() {
        float W = w.city.worldW(), H = w.city.worldH();
        // In over one edge and out over the other, passing near the middle.
        float a = w.rnd.nextFloat() * World.TAU;
        float sx = W / 2 - (float) Math.cos(a) * (Math.max(W, H) * 0.75f), sy = H / 2 - (float) Math.sin(a) * (Math.max(W, H) * 0.75f);
        float speed = 210;
        planeX = sx;
        planeY = sy;
        pvx = (float) Math.cos(a) * speed;
        pvy = (float) Math.sin(a) * speed;
        planeAngle = a;
        dropEvery = 0;
        planeOn = true;
        w.emit(Sfx.JET, W / 2, H / 2);
        w.dispatch.say(Dispatch.WHO_MILITARY, null, "Military: A transport is dropping leaflets over the city with the way to the safe zones. Pick one up.", W / 2, H / 2);
        w.stats.card("Leaflets dropped over the city", W / 2, H / 2);
    }

    // ---- Tear gas into a riot ----

    private void tearGas() {
        float[] riot = w.riot;
        if (riot == null) {
            gasSaid = false;
            return;
        }
        // A riot officer (or any officer) near it lobs a canister into the thick of it.
        Entity thrower = null;
        for (int k = 0, m = w.spatial.gatherArmed(riot[0], riot[1], 260); k < m; k++) {
            Entity o = w.gathered[k];
            if (o.dead || o.type != Entity.COP || World.hypot(o.x - riot[0], o.y - riot[1]) > 260) continue;
            if (thrower == null || o.role == Entity.ROLE_RIOT) thrower = o;
        }
        if (thrower == null) return;
        float a = w.rnd.nextFloat() * World.TAU, r = w.rnd.nextFloat() * 40;
        float gx = riot[0] + (float) Math.cos(a) * r, gy = riot[1] + (float) Math.sin(a) * r;
        cloud(gx, gy, 46, 14, 1);
        w.effects.tracer(thrower.x, thrower.y, gx, gy);
        if (!gasSaid) {
            gasSaid = true;
            w.dispatch.say(Dispatch.WHO_POLICE, thrower, Dispatch.name(thrower) + ": Gas, gas, gas! Masks on!", gx, gy);
            w.stats.card("Tear gas fired into the riot", gx, gy);
        }
        // Those caught in it give up and run, coughing.
        for (int i = 0, n = w.entities.size(); i < n; i++) {
            Entity e = w.entities.get(i);
            if (e.dead || e.riotUntil <= w.time) continue;
            float dx = e.x - gx, dy = e.y - gy;
            if (dx * dx + dy * dy > 60 * 60) continue;
            e.riotUntil = w.time;
            e.fleeTimer = Math.max(e.fleeTimer, 5);
            e.threatX = gx;
            e.threatY = gy;
            e.hurt = 0.4f;
        }
    }

    // ---- Smoke: someone cut off covers themselves ----

    private void smoke() {
        int n = w.entities.size();
        if (n == 0 || !w.outbreak) return;
        for (int c = 0; c < 30; c++) {
            Entity e = w.entities.get(w.rnd.nextInt(n));
            if (e.dead || e.smokeUsed || e.type != Entity.SOLDIER || e == w.controlled || e.ride != null || e.rig != null) continue;
            if (w.spatial.countZombiesNear(e.x, e.y, 70) < 7) continue;
            e.smokeUsed = true;
            cloud(e.x, e.y, 55, 16, 0);
            // They fall back through it, and the dead lose them.
            e.fleeTimer = Math.max(e.fleeTimer, 3);
            w.dispatch.chatter(Dispatch.WHO_MILITARY, e, "Popping smoke! Falling back!", e.x, e.y);
            for (int k = 0, m = w.spatial.gatherZ(e.x, e.y, 90); k < m; k++) {
                Entity z = w.gathered[k];
                if (z.dead || (z.x - e.x) * (z.x - e.x) + (z.y - e.y) * (z.y - e.y) > 90 * 90) continue;
                z.memory = 0;
                z.charge = 0;
            }
            break;
        }
    }

    // ---- Supplies by helicopter to groups holding out ----

    /** The supply helicopter: where it is and its rotor, for the drawing. */
    volatile float heliX, heliY, heliAngle, heliRotor;
    volatile boolean heliOn;
    /** The crate on its way down: x, y and how high (for the drawing; height under 0: none). */
    volatile float crateX, crateY, crateZ = -1;
    private World.Holdout dropFor;
    private float hoverT;
    private int heliLeg;

    private void drops(float dt) {
        if (heliOn) {
            heliRotor += dt * 30;
            if (crateZ >= 0) {
                crateZ -= dt * 14;
                if (crateZ < 0) {
                    crateZ = -1;
                    World.Holdout h = dropFor;
                    if (h != null && !h.gone) {
                        h.stash += 60;
                        w.dispatch.say(Dispatch.WHO_INFO, null, "Radio: This is " + h.name + ". We've got it! Food, water and ammo. God bless you.", h.x, h.y);
                    }
                }
            }
            float tx, ty;
            if (heliLeg <= 1 && dropFor != null && !dropFor.gone) {
                tx = (dropFor.b.x0 + dropFor.b.x1) / 2;
                ty = (dropFor.b.y0 + dropFor.b.y1) / 2;
            } else {
                heliLeg = 2;
                tx = heliX + (float) Math.cos(heliAngle) * 1000;
                ty = heliY + (float) Math.sin(heliAngle) * 1000;
            }
            float dx = tx - heliX, dy = ty - heliY, d = (float) Math.sqrt(dx * dx + dy * dy) + 0.001f;
            if (heliLeg == 0 && d < 8) {
                // Over the roof: the crate goes down.
                heliLeg = 1;
                hoverT = 5;
                crateX = heliX;
                crateY = heliY;
                crateZ = 40;
                w.emit(Sfx.THUD, heliX, heliY);
            } else if (heliLeg == 1) {
                if ((hoverT -= dt) <= 0) {
                    heliLeg = 2;
                    heliAngle += 1.4f;
                }
            } else {
                float sp = 120 * dt;
                heliAngle = (float) Math.atan2(dy, dx);
                heliX += dx / d * Math.min(sp, d);
                heliY += dy / d * Math.min(sp, d);
            }
            if (heliLeg == 2 && (heliX < -300 || heliY < -300 || heliX > w.city.worldW() + 300 || heliY > w.city.worldH() + 300)) {
                heliOn = false;
                dropFor = null;
            }
            return;
        }
        if ((dropCd -= dt) > 0) return;
        dropCd = 60;
        if (!w.airDrops || !w.outbreak || w.counts[Entity.SOLDIER] == 0 || w.aftermath == World.AFTER_FALLEN) return;
        World.Holdout need = null;
        for (int i = 0; i < w.holdouts.size(); i++) {
            World.Holdout h = w.holdouts.get(i);
            if (h.gone || h.b == null || h.b.collapsed || h.stash >= 25 || h.count < 2 || w.time - h.dropAt < 300) continue;
            if (need == null || h.stash < need.stash) need = h;
        }
        if (need == null) return;
        need.dropAt = w.time;
        dropFor = need;
        float tx = (need.b.x0 + need.b.x1) / 2, ty = (need.b.y0 + need.b.y1) / 2;
        // In from the nearest edge.
        float W = w.city.worldW(), H = w.city.worldH();
        float ex = tx < W - tx ? -200 : W + 200, ey = ty;
        if (Math.min(ty, H - ty) < Math.min(tx, W - tx)) {
            ex = tx;
            ey = ty < H - ty ? -200 : H + 200;
        }
        heliX = ex;
        heliY = ey;
        heliAngle = (float) Math.atan2(ty - ey, tx - ex);
        heliLeg = 0;
        heliOn = true;
        dropCd = 120;
        w.emit(Sfx.ROTOR, tx, ty);
        w.dispatch.say(Dispatch.WHO_MILITARY, null, "Military: Supply drop inbound for " + need.name + ". Get on the roof and watch for the crate.", tx, ty);
        w.stats.card("A supply drop for " + need.name, tx, ty);
    }

    // ---- Afterwards: the honour guard and the medal ----

    private final ArrayList<Entity> guard = new ArrayList<Entity>();

    private void honour(float dt) {
        if (honourT > 0) {
            honourT -= dt;
            if (honourT <= 0) {
                for (Entity e : guard) if (!e.dead && e.task == Dispatch.T_HOLD) Dispatch.release(e);
                guard.clear();
            }
            return;
        }
        if (honoured || w.aftermath != World.AFTER_RECOVERY) return;
        honoured = true;
        int fallen = w.copsLost + w.soldiersLost;
        City.Facility st = null;
        for (City.Facility f : w.city.facilities) if (f.kind == City.FACILITY_POLICE && (st == null || w.rnd.nextFloat() < 0.3f)) st = f;
        if (fallen > 0 && st != null) {
            float gx = st.gateX, gy = st.gateY;
            for (int k = 0; k < 8; k++) {
                Entity best = null;
                float bd = 1500 * 1500;
                for (int i = 0, n = w.entities.size(); i < n; i++) {
                    Entity e = w.entities.get(i);
                    if (e.dead || (e.type != Entity.COP && e.type != Entity.SOLDIER) || e.task != Dispatch.T_NONE || guard.contains(e) || e == w.controlled
                            || e.ride != null || e.rig != null) continue;
                    float d = (e.x - gx) * (e.x - gx) + (e.y - gy) * (e.y - gy);
                    if (d < bd) {
                        bd = d;
                        best = e;
                    }
                }
                if (best == null) break;
                float[] p = w.city.findWalkable(gx + (k % 4 - 1.5f) * 10, gy + 16 + (k / 4) * 10);
                if (p == null) continue;
                best.task = Dispatch.T_HOLD;
                best.holdNote = "In the honour guard for the fallen";
                best.postX = p[0];
                best.postY = p[1];
                guard.add(best);
            }
            honourT = 80;
            w.dispatch.say(Dispatch.WHO_POLICE, null, "Police Command: All units, a minute's silence for the " + fallen + " officers and soldiers who didn't come home.", gx, gy);
            w.stats.card("An honour guard for the " + fallen + " fallen", gx, gy);
            w.timeline("An honour guard for the " + fallen + " fallen", gx, gy);
        }
        // The one who did the most.
        Entity best = null;
        for (int i = 0, n = w.entities.size(); i < n; i++) {
            Entity e = w.entities.get(i);
            if (e.dead || e.raider || e.inmate || !(e.type == Entity.COP || e.type == Entity.SOLDIER || e.type == Entity.CIVILIAN && e.hasGun)) continue;
            if (best == null || e.kills > best.kills) best = e;
        }
        if (best != null && best.kills >= 10) {
            String who = best.type == Entity.CIVILIAN ? Names.hero(best.nameSeed) : Dispatch.name(best);
            w.dispatch.say(Dispatch.WHO_INFO, best, "News: The Mayor has awarded the Medal of Valor to " + who + ", who put down " + best.kills
                    + " of the dead and is still standing.", best.x, best.y);
            w.stats.card("Medal of Valor: " + who, best.x, best.y);
            w.history(best, "was awarded the Medal of Valor");
            best.medal = true;
        }
    }

    void write(java.io.DataOutputStream out) throws java.io.IOException {
        out.writeBoolean(honoured);
        out.writeFloat(leafletCd);
    }

    void read(java.io.DataInputStream in) throws java.io.IOException {
        loaded = true;
        honoured = in.readBoolean();
        leafletCd = in.readFloat();
        clouds.clear();
        paper.clear();
        shownPaper = new float[0];
        planeOn = heliOn = false;
        crateZ = -1;
        guard.clear();
        honourT = -1;
    }
}
