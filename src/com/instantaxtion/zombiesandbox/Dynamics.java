package com.instantaxtion.zombiesandbox;

import java.util.ArrayList;

/**
 * ((1.0) The city telling its own stories: hordes big enough to get a name, the dogs and pigeons that warn of one,
 * car alarms set off by the dead and church bells rung by the living (and what both draw in), pleas on the radio from
 * those under siege and the goodbyes of a last stand, looters and the police running into each other, safe zones
 * falling one after the next, and afterwards the flowers and candles where the most died.
 */
final class Dynamics {
    private final World w;
    private float hordeT = 4, warnT = 2, alarmT = 1, bellT = 9, holdT = 5, factionT = 11, standT = 3;
    private float warnSaid, alarmSaid, factionSaid, lastFall = -9999;
    private int falls;
    private final ArrayList<Entity> named = new ArrayList<Entity>();
    private final java.util.HashSet<Integer> alarmed = new java.util.HashSet<Integer>();
    private final java.util.IdentityHashMap<City.Building, float[]> bells = new java.util.IdentityHashMap<City.Building, float[]>();
    /** Deaths of the living, counted in squares of the map, for where the memorials go. */
    private static final int CELL = 240;
    private int[] deaths;
    private int gw;
    private final ArrayList<float[]> stands = new ArrayList<float[]>();
    private boolean remembered;
    /** For the drawing: each memorial's x, y and how many died there. */
    volatile float[][] memorials = new float[0][];

    private static final String[] HORDE_NICKNAMES = {"the Grey Tide", "the Long Walk", "the Procession", "the Flood",
            "the Congregation", "the Parade", "the Night Shift", "the Crowd", "the Commuters", "the Choir"};
    private static final String[] PLEAS = {"Is anyone out there? This is %s. They're at the door and we can't hold it much longer.",
            "This is %s, we have %d people here, kids among them. Please, anyone with a gun or a truck.",
            "Mayday, mayday. %s. The dead are all round the building. We need help now.",
            "%s calling anyone. We hear them on the stairs. Please hurry."};

    Dynamics(World w) {
        this.w = w;
    }

    void update(float dt) {
        if ((hordeT -= dt) <= 0) {
            hordeT = 4;
            namedHordes();
        }
        if ((warnT -= dt) <= 0) {
            warnT = 2;
            animalWarnings();
        }
        if ((alarmT -= dt) <= 0) {
            alarmT = 1;
            carAlarms();
        }
        if ((bellT -= dt) <= 0) {
            bellT = 3;
            bells();
        }
        if ((holdT -= dt) <= 0) {
            holdT = 5;
            sieges();
        }
        if ((factionT -= dt) <= 0) {
            factionT = 11;
            factions();
        }
        if ((standT -= dt) <= 0) {
            standT = 3;
            lastStands();
        }
        if ((mobT -= dt) <= 0) {
            mobT = 10;
            mobilise();
        }
        aftermath();
    }

    // ---- The whole city answers a serious outbreak ----

    private float mobT = 8;
    private boolean mobSaid;

    /**
     * Once the outbreak is serious (the city on its highest alert, or the dead a tenth as many as the living), nobody
     * carries on as if nothing were happening: word spreads among those who hadn't heard, and police and soldiers left
     * standing about far from any fight walk to the nearest one.
     */
    /** Those kept back at each station or base this round. */
    private final java.util.IdentityHashMap<City.Facility, Integer> garrison = new java.util.IdentityHashMap<City.Facility, Integer>();

    private void mobilise() {
        if (!w.outbreak || w.aftermath != World.AFTER_NONE) {
            mobSaid = false;
            return;
        }
        int dead = w.zombieCount(), living = w.humanCount();
        if (w.alert < 3 && dead < Math.max(60, living / 10)) return;
        if (!mobSaid) {
            mobSaid = true;
            w.society.soundSirens();
            if (w.war.broadcasting())
                w.dispatch.say(Dispatch.WHO_INFO, null, "Emergency broadcast: The outbreak has spread across the city. Everyone, get indoors or to a safe zone now. "
                        + "All police and military units are to engage.", w.city.worldW() / 2, w.city.worldH() / 2);
            w.stats.card("The whole city is mobilising", w.city.worldW() / 2, w.city.worldH() / 2);
        }
        java.util.List<World.HotSpot> spots = w.hotSpots(6);
        int sent = 0;
        garrison.clear();
        // ((1.1) One way on foot to each fight, shared by everyone sent to it: each was a whole-map search of its own,
        // twelve of them every ten seconds, and the stutter showed on a phone.)
        java.util.IdentityHashMap<World.HotSpot, Object[]> ways = new java.util.IdentityHashMap<World.HotSpot, Object[]>();
        for (int i = 0, n = w.entities.size(); i < n; i++) {
            Entity e = w.entities.get(i);
            if (e.dead || e == w.controlled) continue;
            // Word gets round.
            if (e.type == Entity.CIVILIAN && !e.aware && w.rnd.nextFloat() < 0.08f) {
                e.aware = true;
                continue;
            }
            if (sent >= 40 || spots.isEmpty() || (e.type != Entity.COP && e.type != Entity.SOLDIER) || e.task != Dispatch.T_NONE) continue;
            if (e.ammo + e.reserve <= 0 || e.hp < e.maxHp * 0.4f || e.role == Entity.ROLE_PILOT || e.role == Entity.ROLE_SAR) continue;
            if (w.ops.jobs.keeps(e, Jobs.P_POST) || e.ride != null || e.rig != null) continue;
            // (Those waiting at a station or base: a garrison stays, and the rest go. ((2.0) They all stayed, waiting for
            // dispatch to send them out by car or truck, and in a city overrun it seldom did: whole stations and bases
            // stood about on the parade ground and in the motor pool while the dead took the streets.)
            City.Facility f = w.city.nearestFacility(e.type == Entity.COP ? City.FACILITY_POLICE : City.FACILITY_BASE, e.x, e.y);
            boolean atBase = false;
            if (f != null && World.hypot(f.x - e.x, f.y - e.y) < f.r + 60) {
                Integer k = garrison.get(f);
                int kept = k == null ? 0 : k;
                if (kept < (e.type == Entity.COP ? 6 : 8)) {
                    garrison.put(f, kept + 1);
                    continue;
                }
                atBase = true;
            }
            World.HotSpot best = null;
            float bd = Float.MAX_VALUE;
            for (int k = 0; k < spots.size(); k++) {
                World.HotSpot h = spots.get(k);
                float d = (float) World.hypot(h.x - e.x, h.y - e.y);
                if (d < bd) {
                    bd = d;
                    best = h;
                }
            }
            if (best == null || bd < 500 || bd > 3200) continue;
            // ((2.0) Soldiers leaving a base go together, by truck where there's one; officers leaving a station four to a
            // car, where it has one: see the squads below.)
            if (atBase && bd > 700) {
                java.util.List<Entity> sq = squads.get(f);
                if (sq == null) squads.put(f, sq = new java.util.ArrayList<Entity>());
                if (sq.size() < (e.type == Entity.COP ? 12 : 8)) {
                    sq.add(e);
                    squadTo.put(f, best);
                    sent++;
                    continue;
                }
            }
            Object[] way = ways.get(best);
            if (way == null) {
                float ox = (e.x - best.x) / bd, oy = (e.y - best.y) / bd;
                float[] p0 = w.city.findWalkable(best.x + ox * 120, best.y + oy * 120);
                way = new Object[]{p0, p0 == null ? null : w.city.walkField16(p0[0], p0[1])};
                ways.put(best, way);
            }
            float[] p = (float[]) way[0];
            if (p == null) continue;
            Dispatch.release(e);
            e.task = Dispatch.T_MOVE;
            e.patrolWalk = true;
            e.orderField = (City.WalkField) way[1];
            e.postX = p[0];
            e.postY = p[1];
            sent++;
        }
        // The squads from the bases: into a truck to the call nearest the fight, or on foot if there's no truck or call.
        for (java.util.Map.Entry<City.Facility, java.util.List<Entity>> en : squads.entrySet()) {
            java.util.List<Entity> sq = en.getValue();
            World.HotSpot h = squadTo.get(en.getKey());
            Dispatch.Incident inc = null;
            float bd = 500;
            for (int k = 0; k < w.dispatch.incidents.size(); k++) {
                Dispatch.Incident c = w.dispatch.incidents.get(k);
                if (c.resolved) continue;
                float d = (float) World.hypot(c.x - h.x, c.y - h.y);
                if (d < bd) {
                    bd = d;
                    inc = c;
                }
            }
            boolean police = en.getKey().kind == City.FACILITY_POLICE;
            if (inc != null && police) {
                // ((2.0) Four to a car, as many cars as the station has parked; whoever's left over walks.)
                java.util.List<Entity> left = new java.util.ArrayList<Entity>();
                for (int a = 0; a < sq.size(); a += Fleet.SEATS) {
                    java.util.List<Entity> crew = new java.util.ArrayList<Entity>(sq.subList(a, Math.min(sq.size(), a + Fleet.SEATS)));
                    for (Entity e : crew) Dispatch.release(e);
                    if (crew.size() < 2 || !w.fleet.patrols.stationCar(crew, en.getKey(), inc)) left.addAll(crew);
                }
                sq = left;
            } else if (inc != null && sq.size() >= 2) {
                for (Entity e : sq) Dispatch.release(e);
                if (w.fleet.armyUnits.mountUp(sq, inc)) continue;
            }
            float[] p = w.city.findWalkable(h.x, h.y);
            if (p == null) continue;
            for (Entity e : sq) {
                Dispatch.release(e);
                e.task = Dispatch.T_MOVE;
                e.patrolWalk = true;
                e.postX = p[0] + w.rnd.nextFloat() * 60 - 30;
                e.postY = p[1] + w.rnd.nextFloat() * 60 - 30;
            }
        }
        squads.clear();
        squadTo.clear();
    }

    private final java.util.IdentityHashMap<City.Facility, java.util.List<Entity>> squads = new java.util.IdentityHashMap<City.Facility, java.util.List<Entity>>();
    private final java.util.IdentityHashMap<City.Facility, World.HotSpot> squadTo = new java.util.IdentityHashMap<City.Facility, World.HotSpot>();

    // ---- Named hordes ----

    private void namedHordes() {
        for (int i = named.size() - 1; i >= 0; i--) {
            Entity z = named.get(i);
            if (z.dead || !z.leadsHorde || z.hordeSize < 6) {
                named.remove(i);
                w.dispatch.say(Dispatch.WHO_INFO, null, "News: " + World.cap(z.hordeName) + " has broken up near " + w.city.placeName(z.x, z.y) + ".", z.x, z.y);
                z.hordeName = null;
            } else if (z.hordeSize >= 60 && z.hordeSaid < 2) {
                z.hordeSaid = 2;
                w.dispatch.say(Dispatch.WHO_INFO, null, "News: " + World.cap(z.hordeName) + " has swollen to around " + z.hordeSize / 10 * 10
                        + ". It's on " + w.city.placeName(z.x, z.y) + " now.", z.x, z.y);
                w.stats.card(World.cap(z.hordeName) + ": " + z.hordeSize / 10 * 10 + " strong", z.x, z.y);
            }
        }
        if (named.size() >= 4 || !w.outbreak) return;
        for (int i = 0, n = w.entities.size(); i < n; i++) {
            Entity z = w.entities.get(i);
            if (z.dead || !z.leadsHorde || z.hordeName != null || z.hordeSize < 20) continue;
            z.hordeName = hordeName(z);
            z.hordeSaid = 1;
            named.add(z);
            w.dispatch.say(Dispatch.WHO_INFO, null, "News: People are calling it " + z.hordeName + ": about " + z.hordeSize / 5 * 5
                    + " of the dead moving together through " + w.city.placeName(z.x, z.y) + ".", z.x, z.y);
            w.stats.card("A horde with a name: " + z.hordeName, z.x, z.y);
            w.timeline("Horde named: " + z.hordeName);
            break;
        }
    }

    private String hordeName(Entity z) {
        String place = w.city.placeName(z.x, z.y);
        int amp = place.indexOf(" & ");
        if (amp > 0) place = place.substring(0, amp);
        String name = "the " + place + " horde";
        if (!nameTaken(name) && place.length() < 24) return name;
        for (int k = 0; k < HORDE_NICKNAMES.length; k++) {
            String nick = HORDE_NICKNAMES[((z.nameSeed + k) & 0x7FFFFFFF) % HORDE_NICKNAMES.length];
            if (!nameTaken(nick)) return nick;
        }
        return "the " + place + " horde " + (named.size() + 1);
    }

    private boolean nameTaken(String name) {
        for (int i = 0; i < named.size(); i++) if (name.equalsIgnoreCase(named.get(i).hordeName)) return true;
        return false;
    }

    // ---- Animals: the pigeons go up and the dogs bark ahead of a horde ----

    private void animalWarnings() {
        warnSaid -= 2;
        // ((1.1) The dogs found once, not looked for through everyone for each horde: with a few dozen hordes and
        // thousands of the dead that was most of a frame.)
        ArrayList<Entity> dogs = null;
        for (int i = 0, n = w.entities.size(); i < n; i++) {
            Entity z = w.entities.get(i);
            if (z.dead || !z.leadsHorde || z.hordeSize < 12) continue;
            float sp = (float) Math.sqrt(z.vx * z.vx + z.vy * z.vy);
            if (sp < 4) continue;
            float ax = z.x + z.vx / sp * 200, ay = z.y + z.vy / sp * 200;
            w.wilds.scareBirds(ax, ay, 160);
            // Dogs in the way bark at it, and run.
            boolean barked = false;
            if (dogs == null) {
                dogs = new ArrayList<Entity>();
                for (int k = 0; k < n; k++) {
                    Entity d = w.entities.get(k);
                    if (!d.dead && d.type == Entity.DOG) dogs.add(d);
                }
            }
            for (int k = 0; k < dogs.size(); k++) {
                Entity d = dogs.get(k);
                float dx = d.x - z.x, dy = d.y - z.y;
                if (dx * dx + dy * dy > 320 * 320) continue;
                if (!barked) w.emit(Sfx.BARK, d.x, d.y);
                barked = true;
                d.fleeTimer = Math.max(d.fleeTimer, 3);
                d.threatX = z.x;
                d.threatY = z.y;
            }
            if (!barked && w.rnd.nextFloat() < 0.25f && w.spatial.peopleNear(ax, ay, 200)) {
                // A dog in a yard somewhere ahead of it.
                w.emit(Sfx.BARK, ax, ay);
                barked = true;
            }
            if (barked && warnSaid <= 0 && w.spatial.peopleNear(ax, ay, 240)) {
                warnSaid = 150;
                w.dispatch.say(Dispatch.WHO_911, null, "911 Caller: Every dog on " + w.city.placeName(ax, ay)
                        + " is going crazy and the birds have all gone up. Something's coming.", ax, ay);
            }
        }
    }

    // ---- Car alarms: the dead claw at a parked car, and the noise brings more ----

    private void carAlarms() {
        alarmSaid -= 1;
        int n = w.entities.size();
        if (n == 0 || !w.outbreak) return;
        City city = w.city;
        int rang = 0;
        for (int c = 0; c < 8 && rang == 0; c++) {
            Entity z = w.entities.get(w.rnd.nextInt(n));
            if (z.dead || !z.isZombie()) continue;
            int tx = (int) (z.x / City.T), ty = (int) (z.y / City.T);
            for (int oy = -1; oy <= 1 && rang == 0; oy++)
                for (int ox = -1; ox <= 1 && rang == 0; ox++) {
                    int x = tx + ox, y = ty + oy;
                    if (x < 0 || y < 0 || x >= city.w || y >= city.h) continue;
                    int t = y * city.w + x;
                    if (city.tiles[t] != City.CAR || city.carKind.get(t) > 1 || alarmed.contains(t)) continue;
                    alarmed.add(t);
                    if (w.rnd.nextFloat() > 0.35f) continue;
                    float cx = x * City.T + City.T / 2f, cy = y * City.T + City.T / 2f;
                    w.emit(Sfx.ALARM, cx, cy);
                    w.noise(cx, cy, 360);
                    rang++;
                    if (alarmSaid <= 0 && w.spatial.peopleNear(cx, cy, 300)) {
                        alarmSaid = 120;
                        w.dispatch.say(Dispatch.WHO_911, null, "911 Caller: There's car alarms going off all down " + city.placeName(cx, cy)
                                + " and the dead are all heading for them.", cx, cy);
                    }
                }
        }
    }

    // ---- Church bells: those sheltering in a church ring for help, and the dead hear it as well ----

    private void bells() {
        if (!w.outbreak) return;
        java.util.List<City.Building> bs = w.city.buildings;
        for (int i = 0, n = bs.size(); i < n; i++) {
            City.Building b = bs.get(i);
            if (b.collapsed || (b.kind != City.CHURCH && b.kind != City.SPIRE) || b.occupants.size() < 3) continue;
            float[] s = bells.get(b);
            if (s == null) bells.put(b, s = new float[]{60 + w.rnd.nextFloat() * 120, 0});
            // s[0]: seconds until they next ring; s[1]: strokes still to ring this time.
            if (s[1] > 0) {
                s[1]--;
                w.emit(Sfx.BELL, b.doorX, b.doorY);
                w.noise(b.doorX, b.doorY, 520);
                continue;
            }
            s[0] -= 3;
            if (s[0] > 0) continue;
            s[0] = 150 + w.rnd.nextFloat() * 150;
            s[1] = 3;
            w.emit(Sfx.BELL, b.doorX, b.doorY);
            w.noise(b.doorX, b.doorY, 520);
            w.dispatch.say(Dispatch.WHO_INFO, null, "News: The church bell on " + w.city.placeName(b.doorX, b.doorY)
                    + " is ringing. Someone's alive in there, and anyone who hears it is heading that way. So are the dead.", b.doorX, b.doorY);
            // The living who hear it go to them.
            int room = b.capacity - b.occupants.size();
            for (int k = 0, m = w.entities.size(); k < m && room > 0; k++) {
                Entity e = w.entities.get(k);
                if (e.dead || e.type != Entity.CIVILIAN || e.task != Dispatch.T_NONE || e.leader != null || e.holdout != null
                        || e == w.controlled || e.militia || e.caravan || e.roof != null || e.crowdAt != null) continue;
                float dx = e.x - b.doorX, dy = e.y - b.doorY;
                if (dx * dx + dy * dy > 420 * 420) continue;
                e.task = Dispatch.T_HIDE;
                e.building = b;
                room--;
            }
        }
    }

    // ---- Pleas on the radio from a group under siege, and its goodbye ----

    private void sieges() {
        for (int i = 0; i < w.holdouts.size(); i++) {
            World.Holdout h = w.holdouts.get(i);
            h.pleaCd -= 5;
            int near = w.spatial.countZombiesNear(h.x, h.y, 150);
            if (near < 6) continue;
            if (!h.lastStand && h.count <= 3 && near >= 12) {
                h.lastStand = true;
                w.dispatch.say(Dispatch.WHO_INFO, null, "Radio: This is " + h.name + ". There's " + (h.count == 1 ? "just me" : h.count + " of us")
                        + " left and they're through the door. If anyone finds this building, tell them we held as long as we could.", h.x, h.y);
                w.stats.card("Last stand: " + h.name, h.x, h.y);
                w.timeline("Last stand: " + h.name);
                stands.add(new float[]{h.x, h.y});
                continue;
            }
            if (h.pleaCd > 0) continue;
            h.pleaCd = 80 + w.rnd.nextFloat() * 60;
            String line = PLEAS[w.rnd.nextInt(PLEAS.length)];
            line = line.replace("%s", World.cap(h.name)).replace("%d", String.valueOf(Math.max(2, h.count)));
            w.dispatch.say(Dispatch.WHO_INFO, null, "Radio: " + line, h.x, h.y);
        }
    }

    /** A cop or soldier cut off and ringed by the dead, who knows it. */
    private void lastStands() {
        int n = w.entities.size();
        if (n == 0) return;
        for (int c = 0; c < 40; c++) {
            Entity e = w.entities.get(w.rnd.nextInt(n));
            if (e.dead || e.lastStandSaid || (e.type != Entity.COP && e.type != Entity.SOLDIER)) continue;
            if (w.spatial.countZombiesNear(e.x, e.y, 90) < 10) continue;
            int friends = 0;
            for (int k = 0, m = w.spatial.gatherArmed(e.x, e.y, 200); k < m; k++) {
                Entity o = w.gathered[k];
                // ((1.1) Within 200: the grid gives everyone in the squares round them, and anyone a block off counted.)
                if (o != e && !o.dead && (o.x - e.x) * (o.x - e.x) + (o.y - e.y) * (o.y - e.y) < 200 * 200) friends++;
            }
            if (friends > 0) continue;
            e.lastStandSaid = true;
            String who = Dispatch.name(e);
            w.dispatch.say(e.type == Entity.COP ? Dispatch.WHO_POLICE : Dispatch.WHO_MILITARY, e,
                    who + ": I'm cut off on " + w.city.placeName(e.x, e.y) + ". There's too many. I'll take as many with me as I can.", e.x, e.y);
            w.stats.card("Last stand: " + who, e.x, e.y);
            stands.add(new float[]{e.x, e.y});
            break;
        }
    }

    // ---- Looters and the law ----

    private void factions() {
        factionSaid -= 11;
        if (factionSaid > 0) return;
        for (int i = 0, n = w.entities.size(); i < n; i++) {
            Entity r = w.entities.get(i);
            if (r.dead || !r.raider) continue;
            for (int k = 0, m = w.spatial.gatherArmed(r.x, r.y, 220); k < m; k++) {
                Entity o = w.gathered[k];
                if (o.dead || (o.type != Entity.COP && o.type != Entity.SOLDIER) || (o.x - r.x) * (o.x - r.x) + (o.y - r.y) * (o.y - r.y) > 220 * 220) continue;
                factionSaid = 140;
                boolean cop = o.type == Entity.COP;
                w.dispatch.say(cop ? Dispatch.WHO_POLICE : Dispatch.WHO_MILITARY, o, Dispatch.name(o) + ": Armed looters on "
                        + w.city.placeName(r.x, r.y) + ". They've seen us. Weapons up, nobody fires first.", r.x, r.y);
                return;
            }
        }
    }

    // ---- One safe zone falling after another ----

    void zoneFell(Dispatch.SafeZone z) {
        Dispatch.SafeZone next = null;
        float best = Float.MAX_VALUE;
        for (int i = 0; i < w.dispatch.zones.size(); i++) {
            Dispatch.SafeZone o = w.dispatch.zones.get(i);
            if (o == z || o.removed || !o.open) continue;
            float d = (o.x - z.x) * (o.x - z.x) + (o.y - z.y) * (o.y - z.y);
            if (d < best) {
                best = d;
                next = o;
            }
        }
        boolean soon = w.time - lastFall < 360;
        falls = soon ? falls + 1 : 1;
        lastFall = w.time;
        if (next != null) {
            w.unrest.push(next, 0.25f + Math.min(0.3f, z.sheltered * 0.01f));
            w.dispatch.say(Dispatch.WHO_INFO, null, "News: Survivors from " + z.place + " are streaming toward " + next.place
                    + ". It wasn't built for this many." + (falls >= 2 ? " That's " + falls + " safe zones lost in a matter of minutes." : ""), next.x, next.y);
            if (falls >= 2) w.stats.card("Safe zones falling one after another", next.x, next.y);
        }
    }

    // ---- Afterwards: flowers and candles where the most died ----

    void died(Entity e) {
        if (e.isZombie()) return;
        if (deaths == null) {
            gw = Math.max(1, (int) (w.city.worldW() / CELL) + 1);
            deaths = new int[gw * Math.max(1, (int) (w.city.worldH() / CELL) + 1)];
        }
        int cx = (int) (e.x / CELL), cy = (int) (e.y / CELL), i = cy * gw + cx;
        if (cx >= 0 && cx < gw && i >= 0 && i < deaths.length) deaths[i]++;
    }

    private void aftermath() {
        if (remembered || w.aftermath != World.AFTER_RECOVERY) return;
        remembered = true;
        ArrayList<float[]> out = new ArrayList<float[]>();
        if (deaths != null)
            for (int pick = 0; pick < 3; pick++) {
                int bi = -1;
                for (int i = 0; i < deaths.length; i++) if (deaths[i] >= 6 && (bi < 0 || deaths[i] > deaths[bi])) bi = i;
                if (bi < 0) break;
                float[] p = w.city.findWalkable((bi % gw + 0.5f) * CELL, (bi / gw + 0.5f) * CELL);
                if (p != null) out.add(new float[]{p[0], p[1], deaths[bi]});
                deaths[bi] = -deaths[bi];
            }
        for (int i = 0; i < stands.size() && out.size() < 6; i++) {
            float[] s = stands.get(i);
            float[] p = w.city.findWalkable(s[0], s[1]);
            if (p != null) out.add(new float[]{p[0], p[1], 1});
        }
        memorials = out.toArray(new float[0][]);
        if (!out.isEmpty()) {
            float[] m = out.get(0);
            w.dispatch.say(Dispatch.WHO_INFO, null, "News: People have started leaving flowers and candles on " + w.city.placeName(m[0], m[1])
                    + (m[2] > 1 ? ", where " + (int) m[2] + " people died." : "."), m[0], m[1]);
            w.stats.card("Memorials", m[0], m[1]);
        }
    }

    /** ((1.0) Kept in the save: where people died, the last stands and the memorials. */
    void write(java.io.DataOutputStream out) throws java.io.IOException {
        out.writeBoolean(remembered);
        out.writeInt(gw);
        out.writeInt(deaths == null ? -1 : deaths.length);
        if (deaths != null) for (int d : deaths) out.writeInt(d);
        out.writeInt(stands.size());
        for (float[] s : stands) {
            out.writeFloat(s[0]);
            out.writeFloat(s[1]);
        }
        float[][] ms = memorials;
        out.writeInt(ms.length);
        for (float[] m : ms) {
            out.writeFloat(m[0]);
            out.writeFloat(m[1]);
            out.writeFloat(m[2]);
        }
    }

    void read(java.io.DataInputStream in) throws java.io.IOException {
        remembered = in.readBoolean();
        gw = in.readInt();
        int n = in.readInt();
        deaths = n < 0 ? null : new int[n];
        for (int i = 0; i < n; i++) deaths[i] = in.readInt();
        stands.clear();
        for (int i = 0, m = in.readInt(); i < m; i++) stands.add(new float[]{in.readFloat(), in.readFloat()});
        float[][] ms = new float[in.readInt()][];
        for (int i = 0; i < ms.length; i++) ms[i] = new float[]{in.readFloat(), in.readFloat(), in.readFloat()};
        memorials = ms;
    }
}
