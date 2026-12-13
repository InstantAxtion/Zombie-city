package com.instantaxtion.zombiesandbox;

/**
 * ((1.0) Unrest in the safe zones.
 *
 * Packed in behind a wall, short of food, for a long time: tempers fray. People start slipping out to go home, and
 * if it goes on, a riot breaks out inside. The city does this on its own; nothing has to be placed.
 */
final class Unrest {
    private final World w;
    private float tick = 10;
    private final java.util.IdentityHashMap<Dispatch.SafeZone, float[]> mood = new java.util.IdentityHashMap<Dispatch.SafeZone, float[]>();

    Unrest(World w) {
        this.w = w;
    }

    void update(float dt) {
        tick -= dt;
        if (tick > 0) return;
        tick = 10;
        for (int i = 0; i < w.dispatch.zones.size(); i++) {
            Dispatch.SafeZone z = w.dispatch.zones.get(i);
            if (z.removed || !z.open) continue;
            float[] m = mood.get(z);
            if (m == null) mood.put(z, m = new float[2]);
            // m[0]: unrest 0..1; m[1]: seconds until the radio next mentions people leaving.
            m[1] -= 10;
            if (z.sheltered < 15) {
                m[0] = Math.max(0, m[0] - 0.05f);
                continue;
            }
            float crowded = z.capacity > 0 ? z.sheltered / (float) z.capacity : 1;
            boolean hungry = z.foodMax > 0 && z.food < z.foodMax * 0.2f;
            float push = (crowded > 0.85f ? 0.03f : 0) + (hungry ? 0.05f : 0) + (z.fallingBack ? 0.04f : 0) + 0.004f;
            float calm = w.director.phase == Director.RESPITE || !w.outbreak ? 0.02f : 0;
            m[0] = Math.max(0, Math.min(1, m[0] + push - calm));
            if (m[0] > 0.35f) slipOut(z, m);
            if (m[0] > 0.85f && w.riot == null && w.rnd.nextFloat() < 0.3f && w.events.zoneRiot(z)) m[0] = 0.3f;
        }
    }

    /** ((1.0) Refugees from a fallen zone arrive: the crowding and fear come with them. */
    void push(Dispatch.SafeZone z, float amount) {
        float[] m = mood.get(z);
        if (m == null) mood.put(z, m = new float[2]);
        m[0] = Math.min(1, m[0] + amount);
    }

    /** A few of those sheltering slip out of a gate and head home. */
    private void slipOut(Dispatch.SafeZone z, float[] m) {
        int want = 1 + w.rnd.nextInt(3), gone = 0;
        for (int i = 0, n = w.entities.size(); i < n && gone < want; i++) {
            Entity e = w.entities.get(i);
            if (e.dead || e.zone != z || e.type != Entity.CIVILIAN || e.task != Dispatch.T_SHELTER || e == w.controlled || e.home == null
                    || e.home.collapsed || w.rnd.nextFloat() < 0.7f) continue;
            e.task = Dispatch.T_NONE;
            e.zone = null;
            z.sheltered = Math.max(0, z.sheltered - 1);
            w.dispatch.sheltered = Math.max(0, w.dispatch.sheltered - 1);
            e.errand = e.home;
            e.errandTimer = 0;
            w.stories.note(e, "Slipped out of " + z.place + " to go home");
            gone++;
        }
        if (gone > 0 && m[1] <= 0) {
            m[1] = 90;
            w.dispatch.say(Dispatch.WHO_INFO, null, "People are slipping out of " + z.place + " to go home. Tempers are fraying in there.", z.x, z.y);
        }
    }
}
