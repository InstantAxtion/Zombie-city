package com.instantaxtion.zombiesandbox;

import java.util.ArrayList;

/**
 * ((1.3) Ordinary people through it all: family kneeling by the ones they lost, strangers patching each other up,
 * notes pinned to front doors saying where everyone went, life going on inside the safe zones (a baby born, a wedding,
 * a school for the children, a song round the fire), and afterwards a wall of missing posters and people finding each
 * other again.
 */
final class Neighbours {
    private final World w;

    Neighbours(World w) {
        this.w = w;
    }

    private float aidT = 3, noteT = 5, zoneCd = 120, reunionCd = 60, griefSaid = -999, boardT = 4;
    private int births, weddings, reunions, griefNow;
    private float griefSecond;

    // ---- Grief ----

    private static final String[] GRIEF_CALLS = {"911 Caller: My husband... they got my husband. He's just lying there.",
            "911 Caller: It's my mom. She's not moving. Please, somebody come.", "911 Caller: They killed my brother. Right in front of me.",
            "911 Caller: My wife's dead. What do I do? What do I do?", "911 Caller: My daughter... oh God, my daughter."};

    /**
     * Someone has died. Kept for the next update, not looked at now: a death comes in the middle of someone else's
     * search through the grid (w.gathered), and a search of our own here would write over it.
     */
    private final ArrayList<Entity> justDied = new ArrayList<Entity>();

    void died(Entity e) {
        if (e.type != Entity.CIVILIAN || e.inmate || e.raider || justDied.size() >= 12) return;
        justDied.add(e);
    }

    /** Their family, close by and out of danger, stop by them for a while. */
    private void grieve(Entity e) {
        // (A few at a time: in a massacre nobody stops.)
        if (w.time - griefSecond > 1) {
            griefSecond = w.time;
            griefNow = 0;
        }
        if (griefNow >= 3) return;
        boolean danger = w.spatial.countZombiesNear(e.x, e.y, 100) > 0;
        String name = Names.person(e.nameSeed);
        int mourners = 0;
        for (int k = 0, m = w.spatial.gatherLiving(e.x, e.y, 160); k < m && mourners < 2; k++) {
            Entity o = w.gathered[k];
            if (o == e || o.dead || o.type != Entity.CIVILIAN || o == w.controlled || o.ride != null || o.rig != null || o.roof != null) continue;
            if (!(o.leader == e || e.leader == o || e.leader != null && o.leader == e.leader)) continue;
            if ((o.x - e.x) * (o.x - e.x) + (o.y - e.y) * (o.y - e.y) > 160 * 160) continue;
            mourners++;
            griefNow++;
            if (danger) continue;
            o.mourn = new float[]{e.x, e.y, w.time + 12 + w.rnd.nextFloat() * 10, 0};
            o.mournFor = name;
            o.talkTimer = 2.5f;
        }
        if (mourners > 0 && w.time - griefSaid > 90) {
            griefSaid = w.time;
            w.dispatch.say(Dispatch.WHO_911, null, GRIEF_CALLS[w.rnd.nextInt(GRIEF_CALLS.length)], e.x, e.y);
        }
    }

    /** Those grieving, or helping someone hurt. True while it has them. */
    boolean step(Entity e, float dt) {
        if (e.mourn != null) {
            float[] m = e.mourn;
            if (w.time > m[2] || e.fleeTimer > 0 || e == w.controlled || e.ride != null || e.rig != null || e.task != Dispatch.T_NONE && e.task != Dispatch.T_SEEK) {
                e.mourn = null;
                return false;
            }
            if ((m[3] -= dt) <= 0) {
                m[3] = 1;
                if (w.spatial.countZombiesNear(e.x, e.y, 100) > 0) {
                    // It's getting up, or others are coming: they have to leave them.
                    e.mourn = null;
                    e.aware = true;
                    e.fleeTimer = Math.max(e.fleeTimer, 4);
                    return false;
                }
            }
            float dx = m[0] - e.x, dy = m[1] - e.y;
            if (dx * dx + dy * dy > 7 * 7) w.wilds.walkToSpot(e, m[0], m[1], e.speed);
            else w.movement.steer(e, 0, 0, 0);
            return true;
        }
        Entity h = e.aidFor;
        if (h != null) {
            if (h.dead || h.isUndead() || e.fleeTimer > 0 || e == w.controlled || e.ride != null || e.rig != null || e.task != Dispatch.T_NONE
                    || e.aidT > 30 || h.ride != null) {
                e.aidFor = null;
                return false;
            }
            float dx = h.x - e.x, dy = h.y - e.y;
            if (dx * dx + dy * dy > 9 * 9) {
                e.aidT += dt * 0.25f;
                w.wilds.walkToSpot(e, h.x, h.y, e.speed * 1.3f);
                return true;
            }
            w.movement.steer(e, 0, 0, 0);
            if ((e.aidT += dt) >= 6) {
                h.hp = Math.min(h.maxHp, h.hp + h.maxHp * 0.35f);
                e.aidFor = null;
                e.talkTimer = 2.5f;
                h.talkTimer = 2.5f;
                aided++;
                if (aided == 1 || aided % 25 == 0)
                    w.stats.card(aided == 1 ? "A stranger patches up someone hurt" : aided + " people patched up by strangers", h.x, h.y);
            }
            return true;
        }
        return false;
    }

    private int aided;

    /** People hurt, out of danger, with someone close by who can help. */
    private void firstAid() {
        int n = w.entities.size();
        if (n == 0) return;
        for (int c = 0; c < 40; c++) {
            Entity h = w.entities.get(w.rnd.nextInt(n));
            if (h.dead || h.type != Entity.CIVILIAN || h.hp >= h.maxHp * 0.5f || h.fleeTimer > 0 || h.ride != null || h.roof != null
                    || w.time - h.aidedAt < 60) continue;
            if (w.spatial.countZombiesNear(h.x, h.y, 120) > 0) continue;
            Entity best = null;
            float bd = 80 * 80;
            for (int k = 0, m = w.spatial.gatherLiving(h.x, h.y, 80); k < m; k++) {
                Entity o = w.gathered[k];
                if (o == h || o.dead || o.type != Entity.CIVILIAN || o == w.controlled || o.infected || o.task != Dispatch.T_NONE || o.fleeTimer > 0
                        || o.gather != null || o.mourn != null || o.aidFor != null || o.ride != null || o.rig != null || o.roof != null || o.crowdAt != null)
                    continue;
                float d = (o.x - h.x) * (o.x - h.x) + (o.y - h.y) * (o.y - h.y);
                if (d < bd) {
                    bd = d;
                    best = o;
                }
            }
            if (best == null) continue;
            h.aidedAt = w.time;
            best.aidFor = h;
            best.aidT = 0;
        }
    }

    // ---- Notes on the door ----

    /** The notes for the drawing: x, y (the door) and which way the wall faces. */
    volatile float[][] notes = new float[0][];
    private final ArrayList<City.Building> noted = new ArrayList<City.Building>();

    private void doorNotes() {
        if (noted.size() >= 80) return;
        boolean added = false;
        for (int i = 0, n = w.entities.size(); i < n && noted.size() < 80; i++) {
            Entity e = w.entities.get(i);
            if (e.dead || e.type != Entity.CIVILIAN || e.task != Dispatch.T_SEEK || e.seekZone == null || e.leader != null || e.inmate) continue;
            City.Building b = e.home;
            if (b == null || b.collapsed || b.note != null) continue;
            if (Math.abs(e.x - b.doorX) > 100 || Math.abs(e.y - b.doorY) > 100) continue;
            String full = Names.person(e.nameSeed);
            int sp = full.lastIndexOf(' ');
            String family = sp > 0 ? full.substring(sp + 1) : full;
            b.note = "Gone to the safe zone at " + e.seekZone.place + ". - The " + family + (family.endsWith("s") ? "es" : "s");
            noted.add(b);
            added = true;
        }
        if (added) publishNotes();
    }

    private void publishNotes() {
        float[][] out = new float[noted.size()][];
        for (int i = 0; i < noted.size(); i++) {
            City.Building b = noted.get(i);
            float bx = (b.x0 + b.x1) / 2, by = (b.y0 + b.y1) / 2;
            out[i] = new float[]{b.doorX, b.doorY, (float) Math.atan2(b.doorY - by, b.doorX - bx)};
        }
        notes = out;
    }

    // ---- Life in the safe zones ----

    /** For the drawing: what's going on in a zone (a Society day-out kind), x, y, and until when. */
    volatile float[] zoneShow;

    private static final String[] BABY = {"a baby girl", "a baby boy", "twins"};
    private static final String[] CAMP = {"Volunteers have started a school for the children at %s.",
            "Someone found a guitar at %s. There's singing round the fire tonight.",
            "The kids at %s have a football game going between the tents.",
            "A barber at %s is giving free haircuts. There's a line.",
            "People at %s are planting vegetables along the inside of the wall.",
            "A preacher is holding a service between the tents at %s."};

    private void zoneLife() {
        Dispatch.SafeZone best = null;
        for (int i = 0; i < w.dispatch.zones.size(); i++) {
            Dispatch.SafeZone z = w.dispatch.zones.get(i);
            if (z.removed || !z.open || z.fallingBack || z.sheltered < 15 || z.quietTime < 40) continue;
            if (best == null || w.rnd.nextFloat() < 0.4f) best = z;
        }
        if (best == null) return;
        Dispatch.SafeZone z = best;
        float r = w.rnd.nextFloat();
        int show = Society.G_BUSKER;
        if (r < 0.2f && births < 6 && z.sheltered < z.capacity) {
            births++;
            String b = BABY[w.rnd.nextInt(BABY.length)];
            z.sheltered += b.equals("twins") ? 2 : 1;
            w.dispatch.say(Dispatch.WHO_INFO, null, "News: " + World.cap(b) + " " + (b.equals("twins") ? "were" : "was") + " born today in the safe zone at "
                    + z.place + ". Mother and " + (b.equals("twins") ? "babies are" : "baby are") + " doing well.", z.x, z.y);
            w.stats.card("Born in the safe zone at " + z.place, z.x, z.y);
            w.timeline(World.cap(b) + " born in the safe zone at " + z.place, z.x, z.y);
            show = Society.G_WEDDING;
        } else if (r < 0.35f && weddings < 3 && z.sheltered >= 30) {
            weddings++;
            w.dispatch.say(Dispatch.WHO_INFO, null, "News: Two survivors were married today in the safe zone at " + z.place
                    + ". \"We didn't want to wait any more,\" the bride said.", z.x, z.y);
            w.stats.card("A wedding in the safe zone at " + z.place, z.x, z.y);
            w.emit(Sfx.BELL, z.x, z.y);
            show = Society.G_WEDDING;
        } else if (z.food < z.foodMax * 0.25f && z.foodMax > 0) {
            w.dispatch.say(Dispatch.WHO_INFO, null, "News: Food is running short at " + z.place + ". The cooks are making the soup go as far as they can.", z.x, z.y);
            show = 0;
        } else {
            String line = CAMP[w.rnd.nextInt(CAMP.length)];
            w.dispatch.say(Dispatch.WHO_INFO, null, "News: " + line.replace("%s", "the safe zone at " + z.place), z.x, z.y);
            if (line.contains("football")) show = Society.G_MATCH;
            else if (!line.contains("guitar")) show = 0;
        }
        zoneShow = show == 0 ? null : new float[]{show, z.x, z.y, w.time + 25};
    }

    // ---- The missing, and those who find each other ----

    /** The wall of missing posters: x, y and how many posters. Null for none. */
    volatile float[] board;

    private static final String[] KIN = {"her brother", "his daughter", "her mother", "his wife", "their son", "her husband",
            "his grandfather", "her best friend", "his twin sister", "their dog"};

    private void missingBoard() {
        if (w.civiliansLost < 20 || !w.outbreak && w.aftermath == World.AFTER_NONE) return;
        float[] b = board;
        if (b == null) {
            // Outside City Hall, or the first safe zone if there's no hall standing.
            float[] at = null;
            for (City.Building h : w.city.buildings)
                if (h.kind == City.CITY_HALL && !h.collapsed) {
                    float bx = (h.x0 + h.x1) / 2, by = (h.y0 + h.y1) / 2, dx = h.doorX - bx, dy = h.doorY - by, d = (float) Math.sqrt(dx * dx + dy * dy) + 0.001f;
                    at = w.city.findWalkable(h.doorX + dx / d * 18 + dy / d * 22, h.doorY + dy / d * 18 - dx / d * 22);
                    break;
                }
            if (at == null && !w.dispatch.zones.isEmpty()) {
                Dispatch.SafeZone z = w.dispatch.zones.get(0);
                at = w.city.findWalkable(z.x + 14, z.y - 14);
            }
            if (at == null) return;
            board = new float[]{at[0], at[1], 0};
            w.dispatch.say(Dispatch.WHO_INFO, null, "News: A wall of missing posters is going up on " + w.city.placeName(at[0], at[1])
                    + ". People are pinning up photos of the ones they can't find.", at[0], at[1]);
            w.stats.card("A wall of the missing", at[0], at[1]);
            return;
        }
        int posters = Math.min(48, 4 + w.civiliansLost / 6);
        if (posters != (int) b[2]) board = new float[]{b[0], b[1], posters};
    }

    private void reunion() {
        if (reunions >= 8) return;
        Entity who = null;
        int n = w.entities.size();
        for (int c = 0; c < 30 && n > 0; c++) {
            Entity e = w.entities.get(w.rnd.nextInt(n));
            if (!e.dead && e.type == Entity.CIVILIAN && !e.infected && !e.inmate && !e.raider) {
                who = e;
                break;
            }
        }
        if (who == null) return;
        reunions++;
        String where = who.zone != null ? "the safe zone at " + who.zone.place : w.city.placeName(who.x, who.y);
        String kin = KIN[w.rnd.nextInt(KIN.length)];
        w.dispatch.say(Dispatch.WHO_INFO, who, "News: Reunited. " + Names.person(who.nameSeed) + " found " + kin + " alive at " + where
                + (kin.equals("their dog") ? ", still wagging." : " after days of searching."), who.x, who.y);
        if (reunions == 1) w.stats.card("Survivors are finding each other", who.x, who.y);
    }

    void update(float dt) {
        if (!justDied.isEmpty()) {
            for (int i = 0; i < justDied.size(); i++) grieve(justDied.get(i));
            justDied.clear();
        }
        if (w.outbreak && w.aftermath != World.AFTER_FALLEN) {
            if ((aidT -= dt) <= 0) {
                aidT = 3;
                firstAid();
            }
            if ((noteT -= dt) <= 0) {
                noteT = 5;
                doorNotes();
            }
        }
        if ((boardT -= dt) <= 0) {
            boardT = 10;
            missingBoard();
        }
        float[] zs = zoneShow;
        if (zs != null && w.time > zs[3]) zoneShow = null;
        if (w.cityLife && (w.outbreak || w.aftermath == World.AFTER_RECOVERY)) {
            if ((zoneCd -= dt) <= 0) {
                zoneCd = 100 + w.rnd.nextFloat() * 70;
                if (w.aftermath != World.AFTER_FALLEN) zoneLife();
            }
        }
        if (w.cityLife && w.aftermath == World.AFTER_RECOVERY && (reunionCd -= dt) <= 0) {
            reunionCd = 70 + w.rnd.nextFloat() * 60;
            reunion();
        }
    }

    void write(java.io.DataOutputStream out) throws java.io.IOException {
        out.writeInt(births);
        out.writeInt(weddings);
        out.writeInt(reunions);
        out.writeInt(aided);
        float[] b = board;
        out.writeBoolean(b != null);
        if (b != null) {
            out.writeFloat(b[0]);
            out.writeFloat(b[1]);
            out.writeFloat(b[2]);
        }
        out.writeInt(noted.size());
        for (City.Building nb : noted) {
            out.writeInt(w.city.buildings.indexOf(nb));
            out.writeUTF(nb.note == null ? "" : nb.note);
        }
    }

    void read(java.io.DataInputStream in) throws java.io.IOException {
        births = in.readInt();
        weddings = in.readInt();
        reunions = in.readInt();
        aided = in.readInt();
        board = in.readBoolean() ? new float[]{in.readFloat(), in.readFloat(), in.readFloat()} : null;
        noted.clear();
        justDied.clear();
        for (int i = 0, n = in.readInt(); i < n; i++) {
            int idx = in.readInt();
            String note = in.readUTF();
            if (idx < 0 || idx >= w.city.buildings.size()) continue;
            City.Building b = w.city.buildings.get(idx);
            b.note = note;
            noted.add(b);
        }
        publishNotes();
        zoneShow = null;
    }
}
