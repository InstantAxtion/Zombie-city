package com.instantaxtion.zombiesandbox;

import java.util.ArrayList;

/**
 * ((1.0) The hospitals.
 *
 * The hurt and the bitten make their way to the ER, where they're patched up - and where the bitten turn, among the
 * sick: the hospital is where an outbreak takes hold. With the dead at its doors it goes into lockdown (barricaded,
 * nobody in or out); once it's quiet it opens again. While it's open it sends its ambulances to the worst of it.
 */
final class Hospitals {
    private final World w;
    private final ArrayList<City.Building> list = new ArrayList<City.Building>();
    private boolean found;
    private float tick, ambT = 40;
    /** Locked down, by building (parallel to list); the ER outbreak already said. */
    private boolean[] locked = new boolean[0], erSaid = new boolean[0];

    Hospitals(World w) {
        this.w = w;
    }

    private void find() {
        found = true;
        for (int i = 0, n = w.city.buildings.size(); i < n; i++) {
            City.Building b = w.city.buildings.get(i);
            if (b.kind == City.HOSPITAL && b.main == null) list.add(b);
        }
        locked = new boolean[list.size()];
        erSaid = new boolean[list.size()];
    }

    private String name(City.Building b) {
        return b.name != null ? b.name : "the hospital";
    }

    /** The nearest open hospital within reach, or -1. */
    private int nearOpen(float x, float y, float reach) {
        int best = -1;
        float bd = reach;
        for (int i = 0; i < list.size(); i++) {
            City.Building b = list.get(i);
            if (b.collapsed || locked[i]) continue;
            float d = (float) World.hypot(b.doorX - x, b.doorY - y);
            if (d < bd) {
                bd = d;
                best = i;
            }
        }
        return best;
    }

    /** Someone rose from the dead at (x, y): in the ER, it's ground zero. */
    void rose(float x, float y) {
        if (!found) find();
        for (int i = 0; i < list.size(); i++) {
            City.Building b = list.get(i);
            if (erSaid[i] || World.hypot(b.doorX - x, b.doorY - y) > 70) continue;
            erSaid[i] = true;
            w.dispatch.say(Dispatch.WHO_911, null, "\"It's the ER at " + name(b) + " - one of the patients - oh God, they're biting the nurses!\"", b.doorX, b.doorY);
            w.timeline("The infection broke out in the ER at " + name(b), b.doorX, b.doorY);
            w.stats.card("Outbreak in the ER at " + name(b), b.doorX, b.doorY);
        }
    }

    void update(float dt) {
        tick -= dt;
        if (tick > 0) return;
        float step = 3 - tick;
        tick = 3;
        if (!found) find();
        if (list.isEmpty()) return;
        for (int i = 0; i < list.size(); i++) {
            City.Building b = list.get(i);
            if (b.collapsed) continue;
            int dead = w.spatial.countZombiesNear(b.doorX, b.doorY, 80);
            if (!locked[i] && dead >= 3) {
                locked[i] = true;
                b.barricade = 100;
                w.dispatch.say(Dispatch.WHO_INFO, null, name(b) + " is in lockdown. Doors barricaded - nobody in or out.", b.doorX, b.doorY);
            } else if (locked[i] && dead == 0 && w.rnd.nextFloat() < 0.1f) {
                locked[i] = false;
                w.dispatch.say(Dispatch.WHO_INFO, null, name(b) + " has lifted its lockdown. The ER is open again.", b.doorX, b.doorY);
            }
            // The ER: those waiting at the doors are seen to.
            if (!locked[i])
                for (int k = 0, n = w.spatial.gatherLiving(b.doorX, b.doorY, 35); k < n; k++) {
                    Entity e = w.gathered[k];
                    // ((1.1) Only those at the doors: the grid gives everyone in the squares round them.)
                    if (e.dead || e.hp >= e.maxHp || Math.abs(e.x - b.doorX) > 35 || Math.abs(e.y - b.doorY) > 35) continue;
                    e.hp = Math.min(e.maxHp, e.hp + 4 * step);
                }
        }
        // The hurt and the bitten head for the ER (those who know they're bitten; most go about as if nothing happened).
        int n = w.entities.size();
        if (n > 0) {
            int start = w.rnd.nextInt(n);
            for (int c = 0; c < Math.min(n, 300); c++) {
                Entity e = w.entities.get((start + c) % n);
                if (e.dead || e.type != Entity.CIVILIAN || e.task != Dispatch.T_NONE || e.fleeTimer > 0 || e.leader != null || e == w.controlled
                        || e.ride != null || e.rig != null || e.roof != null || e.crowdAt != null || e.bitPlan != 0) continue;
                boolean hurt = e.hp < e.maxHp * 0.6f || (e.infected && w.rnd.nextFloat() < 0.3f);
                if (!hurt) continue;
                int h = nearOpen(e.x, e.y, 700);
                if (h < 0) continue;
                City.Building b = list.get(h);
                if (e.errand == b) continue;
                e.errand = b;
                e.errandTimer = 0;
            }
        }
        // Its ambulances, out to the worst of it.
        if (w.outbreak && (ambT -= step) <= 0) {
            ambT = 60 + w.rnd.nextFloat() * 30;
            java.util.List<World.HotSpot> spots = w.hotSpots(1);
            if (!spots.isEmpty()) {
                World.HotSpot s = spots.get(0);
                int h = nearOpen(s.x, s.y, Float.MAX_VALUE);
                if (h >= 0 && w.fleet.sendAmbulance(s.x, s.y))
                    w.dispatch.chatter(Dispatch.WHO_POLICE, null, "EMS: " + name(list.get(h)) + " sending an ambulance to " + s.place + ".", s.x, s.y);
            }
        }
    }
}
