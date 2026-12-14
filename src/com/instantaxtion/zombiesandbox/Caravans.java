package com.instantaxtion.zombiesandbox;

import java.util.ArrayList;

/**
 * ((1.0) Survivor caravans.
 *
 * Someone with a gun gathers the frightened people round them and walks them across town to a safe zone: the armed
 * one at the front, a second gun (if there is one) bringing up the rear, the rest between. They go at a walk so nobody
 * is left behind - and a column of people on foot is noisy; the dead hunt it. They fight off what comes at them,
 * and make it, or are scattered.
 */
final class Caravans {
    static final class Caravan {
        final Entity lead;
        Entity rear;
        final Dispatch.SafeZone to;
        final String from;
        int setOff;
        float noiseT, age;

        Caravan(Entity lead, Dispatch.SafeZone to, String from) {
            this.lead = lead;
            this.to = to;
            this.from = from;
        }
    }

    static final int MAX = Platform.big(2, 4);
    private final World w;
    final ArrayList<Caravan> list = new ArrayList<Caravan>();
    private float tick = 20;

    Caravans(World w) {
        this.w = w;
    }

    /** The one leading a caravan: on towards the zone at a walk, unless there's a fight. True while it's their step. */
    boolean step(Entity e, float dt) {
        Caravan c = of(e);
        if (c == null) {
            e.caravan = false;
            return false;
        }
        // The dead close: the ordinary fight (with their gun) first.
        if (w.spatial.countZombiesNear(e.x, e.y, 55) > 0) return false;
        // Waiting for the stragglers.
        int behind = 0, n = 0;
        for (int i = 0, m = w.entities.size(); i < m; i++) {
            Entity o = w.entities.get(i);
            if (o.dead || o.leader != e) continue;
            n++;
            if (World.hypot(o.x - e.x, o.y - e.y) > 55) behind++;
        }
        if (n > 0 && behind * 2 > n) {
            w.movement.steer(e, 0, 0, 0);
            return true;
        }
        w.wilds.walkToSpot(e, c.to.x, c.to.y, e.speed * 0.9f);
        return true;
    }

    private Caravan of(Entity e) {
        for (int i = 0; i < list.size(); i++) if (list.get(i).lead == e) return list.get(i);
        return null;
    }

    void update(float dt) {
        for (int i = list.size() - 1; i >= 0; i--) {
            Caravan c = list.get(i);
            c.age += dt;
            int left = 0;
            for (int k = 0, m = w.entities.size(); k < m; k++) {
                Entity o = w.entities.get(k);
                if (!o.dead && o.leader == c.lead) left++;
            }
            if (c.lead.dead || c.lead.infected || c.to.removed || c.age > 400) {
                w.dispatch.say(Dispatch.WHO_INFO, null, "The caravan from " + c.from + " has been scattered.", c.lead.x, c.lead.y);
                end(c);
                list.remove(i);
                continue;
            }
            if (World.hypot(c.lead.x - c.to.x, c.lead.y - c.to.y) < c.to.baseR + 50) {
                int lost = c.setOff - (left + 1);
                w.dispatch.say(Dispatch.WHO_INFO, null, "A caravan of " + (left + 1) + " from " + c.from + " made it to " + c.to.place
                        + (lost > 0 ? ". They lost " + lost + " on the way." : ", every one of them."), c.to.x, c.to.y);
                w.timeline("A caravan from " + c.from + " reached " + c.to.place, c.to.x, c.to.y);
                w.stories.note(c.lead, "Led a caravan of " + (left + 1) + " from " + c.from + " to " + c.to.place);
                for (int k = 0, m = w.entities.size(); k < m; k++) {
                    Entity o = w.entities.get(k);
                    if (!o.dead && o.leader == c.lead) w.stories.note(o, "Walked with a caravan from " + c.from + " to " + c.to.place);
                }
                end(c);
                list.remove(i);
                continue;
            }
            // A column on foot isn't quiet.
            c.noiseT -= dt;
            if (c.noiseT <= 0) {
                c.noiseT = 8;
                w.noise(c.lead.x, c.lead.y, 110);
            }
        }
        tick -= dt;
        if (tick > 0) return;
        tick = 25;
        if (!w.outbreak || w.alert < 1 || list.size() >= MAX || w.dispatch.zones.isEmpty()) return;
        form();
    }

    private void form() {
        int n = w.entities.size();
        if (n == 0) return;
        int start = w.rnd.nextInt(n);
        for (int c = 0; c < Math.min(n, 600); c++) {
            Entity e = w.entities.get((start + c) % n);
            if (e.dead || e.type != Entity.CIVILIAN || !e.hasGun || e.ammo + e.reserve < 6 || e.task != Dispatch.T_NONE || e.leader != null
                    || e.caravan || e == w.controlled || e.ride != null || e.rig != null || e.roof != null || e.crowdAt != null || e.infected) continue;
            if (w.spatial.countZombiesNear(e.x, e.y, 80) > 0) continue;
            Dispatch.SafeZone to = null;
            float bd = Float.MAX_VALUE;
            for (int k = 0; k < w.dispatch.zones.size(); k++) {
                Dispatch.SafeZone z = w.dispatch.zones.get(k);
                if (!z.open || z.full || z.removed) continue;
                float d = (float) World.hypot(z.x - e.x, z.y - e.y);
                if (d > 250 && d < 1400 && d < bd) {
                    bd = d;
                    to = z;
                }
            }
            if (to == null) continue;
            ArrayList<Entity> group = new ArrayList<Entity>();
            Entity rear = null;
            for (int k = 0; k < n && group.size() < 12; k++) {
                Entity o = w.entities.get(k);
                if (o == e || o.dead || o.type != Entity.CIVILIAN || o.task != Dispatch.T_NONE || o.leader != null || o.caravan
                        || o == w.controlled || o.ride != null || o.rig != null || o.roof != null || o.crowdAt != null
                        || World.hypot(o.x - e.x, o.y - e.y) > 80) continue;
                if (o.hasGun && rear == null) rear = o;
                group.add(o);
            }
            if (group.size() < 4) continue;
            String from = w.city.placeName(e.x, e.y);
            Caravan cv = new Caravan(e, to, from);
            cv.rear = rear;
            cv.setOff = group.size() + 1;
            e.caravan = true;
            for (int k = 0; k < group.size(); k++) group.get(k).leader = e;
            list.add(cv);
            w.dispatch.say(Dispatch.WHO_INFO, null, "A caravan of " + cv.setOff + " survivors is setting off on foot from " + from + " for "
                    + to.place + (rear != null ? ", guns at the front and the back." : ", one gun between them."), e.x, e.y);
            w.stats.card("Caravan from " + from, e.x, e.y);
            return;
        }
    }

    private void end(Caravan c) {
        c.lead.caravan = false;
        for (int k = 0, m = w.entities.size(); k < m; k++) {
            Entity o = w.entities.get(k);
            if (o.leader == c.lead) o.leader = null;
        }
    }
}
