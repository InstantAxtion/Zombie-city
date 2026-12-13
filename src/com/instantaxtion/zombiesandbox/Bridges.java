package com.instantaxtion.zombiesandbox;

import java.util.ArrayList;

/**
 * ((1.0) The bridges over the river as holding points. With the dead thick on one bank and the other still clear, the
 * nearest free police or soldiers dig in at the clear end behind barricades and hold it. When the far side is quiet
 * again they stand down; if the dead get through, the bridge is lost. And if a really big horde comes on while the
 * army is still in the fight, its engineers blow the middle of the span: nothing walks or drives across it after.
 */
final class Bridges {
    private final World w;

    static final class Bridge {
        String name;
        /** The two ends (world units), and its middle. */
        float ax, ay, bx, by, cx, cy;
        int[] tiles;
        /** 0 open, 1 held, 2 blown. Which end is held (0 = a, 1 = b), how long it's been quiet over there, the wait before trying again. */
        int state, holdEnd;
        float quiet, cd;
        final ArrayList<Entity> holders = new ArrayList<Entity>();
    }

    private ArrayList<Bridge> list;
    private float tick = 5;
    /** The tiles blown out of bridges, for the save and the drawing. */
    private final ArrayList<Integer> blown = new ArrayList<Integer>();
    volatile int[] shownBlown = new int[0];

    Bridges(World w) {
        this.w = w;
    }

    /** The bridges over the water, found once: each a cluster of bridge tiles at least six strong, its two landward ends. */
    private void find() {
        list = new ArrayList<Bridge>();
        City c = w.city;
        if (c.bridge == null) return;
        int cw = c.w, ch = c.h;
        boolean[] seen = new boolean[cw * ch];
        int[] queue = new int[cw * ch > 4096 ? 4096 : cw * ch];
        for (int start = 0; start < cw * ch; start++) {
            if (!c.bridge[start] || seen[start]) continue;
            ArrayList<Integer> cluster = new ArrayList<Integer>();
            int head = 0, tail = 0;
            queue[tail++] = start;
            seen[start] = true;
            while (head < tail) {
                int t = queue[head++];
                cluster.add(t);
                int tx = t % cw, ty = t / cw;
                for (int oy = -1; oy <= 1; oy++)
                    for (int ox = -1; ox <= 1; ox++) {
                        int x = tx + ox, y = ty + oy;
                        if (x < 0 || y < 0 || x >= cw || y >= ch) continue;
                        int n = y * cw + x;
                        if (!c.bridge[n] || seen[n] || tail >= queue.length) continue;
                        seen[n] = true;
                        queue[tail++] = n;
                    }
            }
            if (cluster.size() < 6) continue;
            Bridge b = new Bridge();
            b.tiles = new int[cluster.size()];
            float sx = 0, sy = 0;
            for (int i = 0; i < cluster.size(); i++) {
                b.tiles[i] = cluster.get(i);
                sx += cluster.get(i) % cw;
                sy += cluster.get(i) / cw;
            }
            sx /= cluster.size();
            sy /= cluster.size();
            // The landward ends: bridge tiles next to dry ground.
            ArrayList<Integer> ends = new ArrayList<Integer>();
            for (int t : b.tiles) {
                int tx = t % cw, ty = t / cw;
                int[][] nb = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
                for (int[] d : nb) {
                    int x = tx + d[0], y = ty + d[1];
                    if (x < 0 || y < 0 || x >= cw || y >= ch) continue;
                    int n = y * cw + x;
                    if (!c.bridge[n] && c.tiles[n] != City.WATER && !c.solid[n]) {
                        ends.add(t);
                        break;
                    }
                }
            }
            if (ends.size() < 2) continue;
            int a = ends.get(0);
            float far = -1;
            for (int t : ends) {
                float d = (t % cw - sx) * (t % cw - sx) + (t / cw - sy) * (t / cw - sy);
                if (d > far) {
                    far = d;
                    a = t;
                }
            }
            int e2 = a;
            far = -1;
            for (int t : ends) {
                float d = (t % cw - a % cw) * (t % cw - a % cw) + (t / cw - a / cw) * (t / cw - a / cw);
                if (d > far) {
                    far = d;
                    e2 = t;
                }
            }
            if (far < 16) continue;
            b.ax = (a % cw + 0.5f) * City.T;
            b.ay = (a / cw + 0.5f) * City.T;
            b.bx = (e2 % cw + 0.5f) * City.T;
            b.by = (e2 / cw + 0.5f) * City.T;
            b.cx = (sx + 0.5f) * City.T;
            b.cy = (sy + 0.5f) * City.T;
            String place = c.placeName(b.cx, b.cy);
            int amp = place.indexOf(" & ");
            if (amp > 0) place = place.substring(0, amp);
            b.name = "the " + place + " bridge";
            for (Bridge o : list) if (o.name.equals(b.name)) b.name = "the " + place + " bridge (" + (list.size() + 1) + ")";
            for (int t : b.tiles) if (blown.contains(t)) b.state = 2;
            list.add(b);
        }
    }

    /** (After a load: those still posted at a bridge's end are holding it again.) */
    private void adopt() {
        for (int i = 0, n = w.entities.size(); i < n; i++) {
            Entity e = w.entities.get(i);
            if (e.dead || e.task != Dispatch.T_HOLD) continue;
            for (Bridge b : list) {
                if (b.state == 2) continue;
                int end = World.hypot(e.postX - b.ax, e.postY - b.ay) < 40 ? 0 : World.hypot(e.postX - b.bx, e.postY - b.by) < 40 ? 1 : -1;
                if (end < 0 || (b.state == 1 && b.holdEnd != end)) continue;
                b.state = 1;
                b.holdEnd = end;
                b.holders.add(e);
                break;
            }
        }
    }

    void update(float dt) {
        tick -= dt;
        if (tick > 0) return;
        float step = 5 - tick;
        tick = 5;
        if (list == null) {
            find();
            adopt();
        }
        if (list.isEmpty()) return;
        for (int i = 0; i < list.size(); i++) {
            Bridge b = list.get(i);
            if (b.state == 2) continue;
            b.cd -= step;
            int za = w.spatial.countZombiesNear(b.ax, b.ay, 350), zb = w.spatial.countZombiesNear(b.bx, b.by, 350);
            if (b.state == 0) {
                if (!w.outbreak || b.cd > 0 || w.aftermath == World.AFTER_FALLEN) continue;
                int end = za >= 12 && zb <= 2 ? 1 : zb >= 12 && za <= 2 ? 0 : -1;
                if (end < 0) continue;
                float hx = end == 0 ? b.ax : b.bx, hy = end == 0 ? b.ay : b.by;
                if (!w.spatial.peopleNear(hx, hy, 600)) continue;
                hold(b, end);
                continue;
            }
            // Held.
            for (int k = b.holders.size() - 1; k >= 0; k--) {
                Entity e = b.holders.get(k);
                if (e.dead || e.task != Dispatch.T_HOLD) b.holders.remove(k);
            }
            float hx = b.holdEnd == 0 ? b.ax : b.bx, hy = b.holdEnd == 0 ? b.ay : b.by;
            int danger = b.holdEnd == 0 ? zb : za;
            int atUs = w.spatial.countZombiesNear(hx, hy, 70);
            if (b.holders.isEmpty() || atUs >= 10) {
                w.dispatch.say(Dispatch.WHO_INFO, null, "News: The dead are across " + b.name + ". The line there has broken.", hx, hy);
                w.stats.card("Lost: " + b.name, hx, hy);
                w.timeline("The dead crossed " + b.name, hx, hy);
                standDown(b, 90);
                continue;
            }
            if (danger >= 40 && w.counts[Entity.SOLDIER] > 0 && w.aftermath != World.AFTER_FALLEN) {
                blow(b);
                continue;
            }
            b.quiet = danger <= 2 ? b.quiet + step : 0;
            if (b.quiet >= 60 || !w.outbreak) {
                w.dispatch.say(b.holders.get(0).type == Entity.SOLDIER ? Dispatch.WHO_MILITARY : Dispatch.WHO_POLICE, b.holders.get(0),
                        Dispatch.name(b.holders.get(0)) + ": The far side of " + b.name + " is quiet. Standing down.", hx, hy);
                standDown(b, 60);
            }
        }
    }

    private void hold(Bridge b, int end) {
        float hx = end == 0 ? b.ax : b.bx, hy = end == 0 ? b.ay : b.by;
        float ox = end == 0 ? b.bx : b.ax, oy = end == 0 ? b.by : b.ay;
        float dx = ox - hx, dy = oy - hy, d = (float) Math.sqrt(dx * dx + dy * dy) + 0.001f;
        dx /= d;
        dy /= d;
        // The nearest who are free, police or soldiers, up to four.
        ArrayList<Entity> got = new ArrayList<Entity>();
        for (int k = 0; k < 4; k++) {
            Entity best = null;
            float bd = 900 * 900;
            for (int i = 0, n = w.entities.size(); i < n; i++) {
                Entity e = w.entities.get(i);
                if (e.dead || (e.type != Entity.COP && e.type != Entity.SOLDIER) || e.task != Dispatch.T_NONE || got.contains(e)) continue;
                if (e.ammo + e.reserve <= 0 || e.hp < e.maxHp * 0.4f || e.role == Entity.ROLE_PILOT || e.role == Entity.ROLE_SAR) continue;
                if (w.ops.jobs.keeps(e, Jobs.P_POST) || e == w.controlled) continue;
                float ex = e.x - hx, ey = e.y - hy, ed = ex * ex + ey * ey;
                if (ed < bd) {
                    bd = ed;
                    best = e;
                }
            }
            if (best == null) break;
            got.add(best);
        }
        if (got.size() < 2) {
            b.cd = 30;
            return;
        }
        b.state = 1;
        b.holdEnd = end;
        b.quiet = 0;
        b.holders.clear();
        // Barricades across the bridge a little way out, the guns just behind them, spread across the road.
        for (int k = -1; k <= 1; k++) w.sandbox.placeBarricade(hx + dx * 26 - dy * k * City.T, hy + dy * 26 + dx * k * City.T);
        for (int i = 0; i < got.size(); i++) {
            Entity e = got.get(i);
            float side = (i - (got.size() - 1) / 2f) * 12;
            float[] p = w.city.findWalkable(hx + dx * 8 - dy * side, hy + dy * 8 + dx * side);
            e.task = Dispatch.T_HOLD;
            e.zone = null;
            e.incident = null;
            e.postX = p != null ? p[0] : hx;
            e.postY = p != null ? p[1] : hy;
            b.holders.add(e);
        }
        Entity lead = got.get(0);
        boolean army = lead.type == Entity.SOLDIER;
        w.dispatch.say(army ? Dispatch.WHO_MILITARY : Dispatch.WHO_POLICE, lead, (army ? "Military: " : "Police Command: ") + "We're holding "
                + b.name + ". Nothing crosses from the other side.", hx, hy);
        w.stats.card("Holding " + b.name, hx, hy);
    }

    private void standDown(Bridge b, float wait) {
        for (Entity e : b.holders) if (!e.dead && e.task == Dispatch.T_HOLD) Dispatch.release(e);
        b.holders.clear();
        b.state = 0;
        b.cd = wait;
    }

    /** The engineers drop the middle of the span into the river. */
    private void blow(Bridge b) {
        City c = w.city;
        int cw = c.w;
        float dx = b.bx - b.ax, dy = b.by - b.ay, len = (float) Math.sqrt(dx * dx + dy * dy) + 0.001f;
        dx /= len;
        dy /= len;
        for (int t : b.tiles) {
            float x = (t % cw + 0.5f) * City.T, y = (t / cw + 0.5f) * City.T;
            float along = (x - b.cx) * dx + (y - b.cy) * dy;
            if (Math.abs(along) > City.T * 1.6f) continue;
            blown.add(t);
            c.solid[t] = true;
            c.solidChanged(t);
        }
        // Anything on the span goes down with it.
        for (int i = 0, n = w.fleet.vehicles.size(); i < n; i++) {
            Fleet.Vehicle v = w.fleet.vehicles.get(i);
            if (Fleet.airborne(v)) continue;
            int t = (int) (v.y / City.T) * cw + (int) (v.x / City.T);
            if (blown.contains(t)) {
                v.hp = 0;
                v.broken = true;
            }
        }
        w.combat.explode(b.cx, b.cy, 46, 400);
        w.combat.blastLater(b.cx + dy * 14, b.cy - dx * 14, 30, 200, 0.4f);
        w.noise(b.cx, b.cy, 900);
        snapshot();
        Entity lead = b.holders.isEmpty() ? null : b.holders.get(0);
        w.dispatch.say(Dispatch.WHO_MILITARY, null, "Military: Engineers have blown " + b.name + ". Nothing is crossing there now.", b.cx, b.cy);
        w.stats.card("Bridge blown: " + b.name, b.cx, b.cy);
        w.timeline("The army blew " + b.name, b.cx, b.cy);
        standDown(b, 0);
        b.state = 2;
        if (lead != null) w.dispatch.chatter(Dispatch.WHO_MILITARY, lead, "Fire in the hole!", b.cx, b.cy);
    }

    private void snapshot() {
        int[] s = new int[blown.size()];
        for (int i = 0; i < s.length; i++) s[i] = blown.get(i);
        shownBlown = s;
    }

    /** Who's holding a bridge, for the inspector (or null). */
    String holding(Entity e) {
        if (list == null) return null;
        for (Bridge b : list) if (b.state == 1 && b.holders.contains(e)) return "Holding " + b.name;
        return null;
    }

    void write(java.io.DataOutputStream out) throws java.io.IOException {
        out.writeInt(blown.size());
        for (int t : blown) out.writeInt(t);
    }

    void read(java.io.DataInputStream in) throws java.io.IOException {
        blown.clear();
        City c = w.city;
        for (int i = 0, n = in.readInt(); i < n; i++) {
            int t = in.readInt();
            if (t < 0 || t >= c.solid.length) continue;
            blown.add(t);
            c.solid[t] = true;
            c.solidChanged(t);
        }
        snapshot();
        list = null;
    }
}
