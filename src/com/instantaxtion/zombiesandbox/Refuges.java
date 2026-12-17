package com.instantaxtion.zombiesandbox;

import java.util.ArrayList;

/**
 * ((1.0) Rooftop refuges.
 *
 * People running from the dead with a tall building at hand take to its roof: up the stairs and out of reach, waving
 * and shouting for help. The dead pile up in the stairwell below; if enough of them press long enough, they break
 * through. A rescue helicopter (see Rescue) can winch them off.
 */
final class Refuges {
    static final class Refuge {
        final City.Building b;
        final ArrayList<Entity> up = new ArrayList<Entity>();
        final float gx, gy;
        final String place;
        float siege, shoutT;

        Refuge(City.Building b, float gx, float gy, String place) {
            this.b = b;
            this.gx = gx;
            this.gy = gy;
            this.place = place;
        }
    }

    static final int MAX = Platform.big(6, 12), PER_ROOF = Platform.big(8, 14);
    private final World w;
    final ArrayList<Refuge> list = new ArrayList<Refuge>();
    private float tick;

    Refuges(World w) {
        this.w = w;
    }

    /** One of the people up on a roof: they stay put (the rest of their thinking is skipped). True while they're up there. */
    boolean step(Entity e) {
        if (e.roof == null || e.type != Entity.CIVILIAN) return false;
        if (!e.aloft || !e.onTower) {
            down(e);
            return false;
        }
        if (World.hypot(e.x - e.roofGX, e.y - e.roofGY) > 12) {
            e.x = e.roofGX;
            e.y = e.roofGY;
        }
        w.movement.steer(e, 0, 0, 0);
        e.fleeTimer = 0;
        return true;
    }

    private void down(Entity e) {
        e.roof = null;
        e.onTower = false;
        e.aloft = false;
        w.overwatch.remove(e);
    }

    void update(float dt) {
        tick -= dt;
        if (tick > 0) return;
        float step = 1 - tick;
        tick = 1;
        if (w.outbreak && list.size() < MAX) look();
        for (int i = list.size() - 1; i >= 0; i--) {
            Refuge r = list.get(i);
            for (int k = r.up.size() - 1; k >= 0; k--) {
                Entity e = r.up.get(k);
                if (e.dead || e.removed || e.roof != r.b || !e.aloft) {
                    if (!e.dead && !e.removed) down(e);
                    r.up.remove(k);
                }
            }
            if (r.up.isEmpty()) {
                list.remove(i);
                continue;
            }
            Fires.Fire fire = w.fires.at(r.b);
            boolean lost = r.b.collapsed || fire != null && fire.heat > 0.75f;
            int dead = w.spatial.countZombiesNear(r.gx, r.gy, 35);
            if (dead >= 3) r.siege += step * Math.min(4, dead / 3f);
            else r.siege = Math.max(0, r.siege - step * 2);
            if (r.siege > 75 + 6 * r.up.size()) {
                lost = true;
                w.dispatch.say(Dispatch.WHO_INFO, null, "The dead have broken through to the roof of " + r.place + ".", r.gx, r.gy);
                w.timeline("The roof of " + r.place + " was overrun", r.gx, r.gy);
            } else if (fire != null && fire.heat > 0.75f) {
                w.dispatch.say(Dispatch.WHO_INFO, null, "The fire's driven them off the roof of " + r.place + ".", r.gx, r.gy);
            }
            if (lost) {
                for (int k = 0; k < r.up.size(); k++) {
                    Entity e = r.up.get(k);
                    down(e);
                    e.fleeTimer = 8;
                }
                list.remove(i);
                continue;
            }
            // Shouting and waving: anyone near hears them (the dead too).
            r.shoutT -= step;
            if (r.shoutT <= 0) {
                r.shoutT = 7 + w.rnd.nextFloat() * 5;
                w.noise(r.gx, r.gy, 80);
                w.emit(Sfx.SCREAM, r.gx, r.gy);
            }
        }
    }

    /** Someone on the run with a tall building close by: up to its roof, with those running beside them. */
    private void look() {
        int n = w.entities.size();
        if (n == 0) return;
        int start = w.rnd.nextInt(n);
        for (int c = 0; c < Math.min(n, 400); c++) {
            Entity e = w.entities.get((start + c) % n);
            if (e.dead || e.type != Entity.CIVILIAN || e.fleeTimer <= 0 || e.roof != null || e.ride != null || e.rig != null
                    || e.leader != null || e.infected || e == w.controlled || e.aloft) continue;
            if (w.spatial.countZombiesNear(e.x, e.y, 60) < 2) continue;
            City.Building b = w.rooftops.roofBy(e.x, e.y);
            if (b == null || taken(b) || w.fires.at(b) != null) continue;
            float cx = Math.max(b.x0, Math.min(b.x1, e.x)), cy = Math.max(b.y0, Math.min(b.y1, e.y));
            if (World.hypot(cx - e.x, cy - e.y) > 40) continue;
            float[] g = w.city.findWalkable(cx, cy);
            if (g == null || World.hypot(g[0] - cx, g[1] - cy) > 30) continue;
            String place = b.name != null ? b.name : w.city.placeName(cx, cy);
            Refuge r = new Refuge(b, g[0], g[1], place);
            // ((1.9.5) Those near from the grid of who's where, not by going through everyone in the city: on the biggest
            // maps, each rooftop someone ran for meant looking at eighty thousand people - an eighth of a panic's step.)
            if (w.hashSize < 0) w.spatial.buildHash();
            int near = w.spatial.gatherLiving(e.x, e.y, 45 + World.GRID_SLACK);
            Entity[] got = java.util.Arrays.copyOf(w.gathered, near);
            if (!e.aloft && e.roof == null) up(r, e, 0);
            for (int k = 0; k < near && r.up.size() < PER_ROOF; k++) {
                Entity o = got[k];
                if (o.dead || o.type != Entity.CIVILIAN || o.roof != null || o.ride != null || o.rig != null || o.infected
                        || o == w.controlled || o.aloft || World.hypot(o.x - e.x, o.y - e.y) > 45) continue;
                up(r, o, r.up.size());
            }
            if (r.up.isEmpty()) return;
            list.add(r);
            w.dispatch.say(Dispatch.WHO_911, null, "\"We're on the roof of " + place + "! There's " + r.up.size()
                    + " of us - they're in the stairwell! Please, send a helicopter!\"", g[0], g[1]);
            w.stats.card("Stranded on the roof of " + place, g[0], g[1]);
            return;
        }
    }

    private void up(Refuge r, Entity o, int i) {
        City.Building b = r.b;
        o.roof = b;
        o.roofGX = r.gx;
        o.roofGY = r.gy;
        float mx = (b.x0 + b.x1) / 2, my = (b.y0 + b.y1) / 2;
        float a = i * 2.4f, rad = 3 + i * 1.6f;
        o.roofX = Math.max(b.x0 + 3, Math.min(b.x1 - 3, mx + (float) Math.cos(a) * rad));
        o.roofY = Math.max(b.y0 + 3, Math.min(b.y1 - 3, my + (float) Math.sin(a) * rad));
        o.onTower = true;
        o.aloft = true;
        o.jobStep = -1;
        o.task = Dispatch.T_NONE;
        o.building = null;
        o.x = r.gx;
        o.y = r.gy;
        if (!w.overwatch.contains(o)) w.overwatch.add(o);
        r.up.add(o);
        w.stories.note(o, "Fled to the roof of " + r.place + " with the dead behind them");
    }

    private boolean taken(City.Building b) {
        for (int i = 0; i < list.size(); i++) if (list.get(i).b == b) return true;
        return false;
    }
}
