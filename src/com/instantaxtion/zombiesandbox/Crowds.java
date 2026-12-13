package com.instantaxtion.zombiesandbox;

import java.util.ArrayList;

/**
 * ((1.0) Crowds at the quarantine line.
 *
 * With the city sealed off, people who want out mass at one of the closed roads. The soldiers there fire warning shots
 * over their heads; some give up and go. Sometimes the line holds and the crowd breaks up - and sometimes it breaks
 * through, and the crowd streams out of the city, the bitten among them.
 */
final class Crowds {
    private final World w;
    private final ArrayList<Entity> members = new ArrayList<Entity>();
    private float[] exit;
    private float spotX, spotY, t, cd = 120;
    private boolean shots;
    private String place;

    Crowds(World w) {
        this.w = w;
    }

    /** One of the crowd: to the line and milling there, or (broken through) out of the city. True while it has them. */
    boolean step(Entity e, float dt) {
        if (e.crowdAt == null) return false;
        if (e == w.controlled || e.ride != null || e.rig != null) {
            e.crowdAt = null;
            return false;
        }
        float[] at = e.crowdAt;
        if (e.brokeOut) {
            if (World.hypot(at[0] - e.x, at[1] - e.y) < 20) {
                e.crowdAt = null;
                e.brokeOut = false;
                w.exodus.gone(e);
                return true;
            }
            w.wilds.walkToSpot(e, at[0], at[1], e.runSpeed);
            return true;
        }
        float jx = ((e.nameSeed & 15) - 7.5f) * 3.2f, jy = (((e.nameSeed >> 4) & 15) - 7.5f) * 3.2f;
        float d = (float) World.hypot(at[0] + jx - e.x, at[1] + jy - e.y);
        if (d > 6) w.wilds.walkToSpot(e, at[0] + jx, at[1] + jy, e.speed);
        else {
            // Milling, shouting at the soldiers.
            w.movement.steer(e, (float) Math.cos(w.time + e.nameSeed), (float) Math.sin(w.time * 0.7f + e.nameSeed), e.speed * 0.15f);
            if (exit != null) e.angle = (float) Math.atan2(exit[1] - e.y, exit[0] - e.x);
        }
        return true;
    }

    void update(float dt) {
        if (exit == null) {
            cd -= dt;
            if (cd > 0 || !w.quarantined || !w.outbreak || w.exits == null || w.exits.length == 0) return;
            cd = 150 + w.rnd.nextFloat() * 150;
            gather();
            return;
        }
        t += dt;
        for (int i = members.size() - 1; i >= 0; i--) {
            Entity e = members.get(i);
            if (e.dead || e.removed || e.crowdAt == null) members.remove(i);
        }
        boolean brokenOut = members.size() > 0 && members.get(0).brokeOut;
        if (members.isEmpty() || (brokenOut && t > 200) || !w.quarantined && !brokenOut) {
            end(null);
            return;
        }
        if (brokenOut) return;
        if (w.spatial.countZombiesNear(spotX, spotY, 90) >= 2) {
            end("The dead have reached the crowd at the " + place + " line. It's a stampede.");
            for (int i = 0; i < members.size(); i++) members.get(i).fleeTimer = 6;
            return;
        }
        if (!shots && t > 35) {
            shots = true;
            for (int k = 0; k < 3; k++) w.emit(Sfx.RIFLE, exit[0], exit[1]);
            w.noise(exit[0], exit[1], 260);
            w.dispatch.say(Dispatch.WHO_MILITARY, null, "Military: Warning shots fired over the crowd at the " + place + " line. Get back!", exit[0], exit[1]);
            for (int i = members.size() - 1; i >= 0; i--) {
                Entity e = members.get(i);
                if (w.rnd.nextFloat() < 0.4f) {
                    e.crowdAt = null;
                    e.fleeTimer = 4;
                    e.threatX = exit[0];
                    e.threatY = exit[1];
                    members.remove(i);
                }
            }
        }
        if (t > 75) {
            if (members.size() >= 8 && w.rnd.nextFloat() < 0.4f) {
                int bitten = 0;
                for (int i = 0; i < members.size(); i++) {
                    Entity e = members.get(i);
                    e.brokeOut = true;
                    w.stories.note(e, "Broke through the quarantine line at the " + place);
                    e.crowdAt = exit;
                    if (e.infected) bitten++;
                }
                w.dispatch.say(Dispatch.WHO_MILITARY, null, "Military: The crowd has broken through the quarantine line at the " + place + "!"
                        + (bitten > 0 ? " Some of them were bitten." : ""), exit[0], exit[1]);
                w.timeline("A crowd broke through the quarantine line at the " + place, exit[0], exit[1]);
                w.stats.card("Breakout at the " + place + " line", exit[0], exit[1]);
                t = 0;
            } else end("The crowd at the " + place + " line is breaking up. The line held.");
        }
    }

    private void gather() {
        float[] x = w.exits[w.rnd.nextInt(w.exits.length)];
        float cx = w.city.worldW() / 2, cy = w.city.worldH() / 2, dx = cx - x[0], dy = cy - x[1], dl = (float) Math.sqrt(dx * dx + dy * dy) + 0.001f;
        float[] spot = w.city.findWalkable(x[0] + dx / dl * 50, x[1] + dy / dl * 50);
        if (spot == null) return;
        members.clear();
        for (int i = 0, n = w.entities.size(); i < n && members.size() < 30; i++) {
            Entity e = w.entities.get(i);
            if (e.dead || e.type != Entity.CIVILIAN || e == w.controlled || e.ride != null || e.rig != null || e.roof != null
                    || e.crowdAt != null || e.zone != null || (e.task != Dispatch.T_NONE && e.task != Dispatch.T_HOMECOMING)
                    || World.hypot(e.x - spot[0], e.y - spot[1]) > 650) continue;
            members.add(e);
        }
        if (members.size() < 6) {
            members.clear();
            return;
        }
        exit = x;
        spotX = spot[0];
        spotY = spot[1];
        float[] at = new float[]{spotX, spotY};
        for (int i = 0; i < members.size(); i++) members.get(i).crowdAt = at;
        t = 0;
        shots = false;
        place = w.city.placeName(spotX, spotY);
        w.dispatch.say(Dispatch.WHO_INFO, null, "A crowd is massing at the quarantine line on the " + place + " road. They want out.", spotX, spotY);
        w.stats.card("Crowd at the " + place + " line", spotX, spotY);
    }

    private void end(String say) {
        if (say != null && exit != null) w.dispatch.say(Dispatch.WHO_INFO, null, say, spotX, spotY);
        for (int i = 0; i < members.size(); i++) {
            Entity e = members.get(i);
            e.crowdAt = null;
            e.brokeOut = false;
        }
        members.clear();
        exit = null;
    }
}
