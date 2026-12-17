package com.instantaxtion.zombiesandbox;

/**
 * ((1.0) A TV news crew.
 *
 * Once the outbreak is big enough to be news, a news van drives in to the busiest fight in the city and parks a
 * little way off, and the reporter goes live on the radio. When the fight moves, so do they; when the dead get too
 * close, they pull back. Tap the van to ride along.
 */
final class News {
    private final World w;
    Fleet.Vehicle van;
    private float cd = 60, liveT;
    private String place;
    private int lines;

    News(World w) {
        this.w = w;
    }

    static final String[] LIVE = {
            "News: Live from %s, where the police are fighting to hold the street. We can hear gunfire from here.",
            "News: We're at %s. Smoke over the rooftops, and people running past our van. It's chaos.",
            "News: This is %s. The army's here now. I'm being told to stay behind the vehicles.",
            "News: Reporting from %s. People are asking us where to go. Nobody seems to know.",
            "News: At %s, the sound you can hear is not the crowd. I don't know how else to say it.",
            "News: %s. Our camera operator has just seen something we can't show you."};

    /**
     * ((1.0) The station's helicopter: out over a big fight, circling it, with the cameraman leaning out. For the
     * look and the sound only (nothing to fly or shoot); the drawing reads these.
     */
    volatile boolean heliOn;
    volatile float heliX, heliY, heliAngle, heliRotor;
    private float heliA, heliTX, heliTY, heliSnd, heliCd = 90, heliLine;
    private boolean heliLeaving;
    private String heliPlace;

    private void heli(float dt) {
        heliCd -= dt;
        World.HotSpot h = w.outbreak && w.alert >= 2 ? biggest() : null;
        boolean wanted = h != null && h.dead >= 14;
        if (!heliOn) {
            if (!wanted || heliCd > 0) return;
            float[] e = w.city.edgeSpawn(h.x, h.y);
            if (e == null) return;
            heliOn = true;
            heliLeaving = false;
            heliX = e[0];
            heliY = e[1];
            heliTX = h.x;
            heliTY = h.y;
            heliPlace = h.place;
            heliLine = 20;
            w.dispatch.say(Dispatch.WHO_INFO, null, "News: Channel 6's helicopter is on its way over " + heliPlace + ".", h.x, h.y);
        }
        heliRotor += dt * 40;
        if (!heliLeaving && (!wanted || heliCd < -420)) {
            // Fuel, or nothing left to film: home.
            heliLeaving = true;
            heliCd = 240;
            float[] e = w.city.edgeSpawn(heliX, heliY);
            heliTX = e != null ? e[0] : -400;
            heliTY = e != null ? e[1] : -400;
        } else if (!heliLeaving && h != null && World.hypot(h.x - heliTX, h.y - heliTY) > 300) {
            heliTX = h.x;
            heliTY = h.y;
            heliPlace = h.place;
        }
        float gx = heliTX, gy = heliTY;
        if (!heliLeaving && World.hypot(heliTX - heliX, heliTY - heliY) < 260) {
            // Circling, wide enough for the camera.
            heliA += dt * 0.18f;
            gx = heliTX + (float) Math.cos(heliA) * 170;
            gy = heliTY + (float) Math.sin(heliA) * 170;
            heliLine -= dt;
            if (heliLine <= 0) {
                heliLine = 70 + w.rnd.nextFloat() * 40;
                int near = w.spatial.countZombiesNear(heliTX, heliTY, 260);
                w.dispatch.say(Dispatch.WHO_INFO, null, "News: From our helicopter over " + heliPlace + ": we can count "
                        + (near >= 10 ? "at least " + near / 5 * 5 : "a handful of") + " of them down there, and not many still fighting.", heliTX, heliTY);
            }
        }
        float dx = gx - heliX, dy = gy - heliY, d = (float) Math.sqrt(dx * dx + dy * dy) + 0.001f;
        float sp = Math.min(d, (heliLeaving ? 150 : 110) * dt);
        heliX += dx / d * sp;
        heliY += dy / d * sp;
        float want = (float) Math.atan2(dy, dx), da = want - heliAngle;
        while (da > Math.PI) da -= World.TAU;
        while (da < -Math.PI) da += World.TAU;
        heliAngle += da * Math.min(1, dt * 2);
        heliSnd -= dt;
        if (heliSnd <= 0) {
            heliSnd = 6;
            w.emit(Sfx.ROTOR, heliX, heliY);
        }
        if (heliLeaving && d < 20) heliOn = false;
    }

    private float lookT;

    void update(float dt) {
        heli(dt);
        // ((1.1) Once a second, not every step: it looked through every vehicle in the city sixty times a second.)
        if ((lookT -= dt) > 0) return;
        dt = 1 - lookT;
        lookT = 1;
        if (van != null && (van.broken || van.removedFromFleet)) {
            if (van.broken) w.dispatch.say(Dispatch.WHO_INFO, null, "News: We've lost contact with our crew at " + place + ".", van.x, van.y);
            van = null;
        }
        if (van == null)
            for (int i = 0, n = w.fleet.vehicles.size(); i < n; i++) {
                Fleet.Vehicle v = w.fleet.vehicles.get(i);
                // (A game loaded with the crew out: theirs again.)
                if (v.kind == Fleet.K_NEWS_VAN && !v.broken) {
                    van = v;
                    place = w.city.placeName(v.x, v.y);
                }
            }
        cd -= dt;
        if (!w.outbreak || w.alert < 2) {
            if (van != null && van.state != Fleet.RETURN) leave();
            return;
        }
        if (van == null) {
            if (cd > 0) return;
            cd = 120;
            World.HotSpot h = biggest();
            if (h == null) return;
            if (send(h.x, h.y)) {
                place = h.place;
                w.dispatch.say(Dispatch.WHO_INFO, null, "News: Channel 6 is sending a crew to " + place + ".", h.x, h.y);
            }
            return;
        }
        if (van.state == Fleet.SCENE) {
            liveT -= dt;
            if (liveT <= 0) {
                liveT = 45 + w.rnd.nextFloat() * 30;
                w.dispatch.say(Dispatch.WHO_INFO, null, String.format(java.util.Locale.US, LIVE[(lines++) % LIVE.length], place), van.x, van.y);
                if (lines == 1) w.stats.card("News crew live from " + place, van.x, van.y);
            }
            if (w.spatial.countZombiesNear(van.x, van.y, 60) >= 2) {
                w.dispatch.say(Dispatch.WHO_INFO, null, "News: We have to move - they're right on top of us!", van.x, van.y);
                leave();
                cd = 60;
                return;
            }
            // The fight's moved on: after it.
            if (cd <= 0) {
                cd = 40;
                World.HotSpot h = biggest();
                if (h != null && World.hypot(h.x - van.x, h.y - van.y) > 400 && w.fleet.routing.route(van, spot(h)[0], spot(h)[1])) {
                    van.state = Fleet.DRIVE;
                    van.timer = 0;
                    place = h.place;
                }
            }
        }
    }

    private World.HotSpot biggest() {
        java.util.List<World.HotSpot> spots = w.hotSpots(1);
        return spots.isEmpty() || spots.get(0).dead < 6 ? null : spots.get(0);
    }

    /** A little way back from the fight, towards the middle of town. */
    private float[] spot(World.HotSpot h) {
        float cx = w.city.worldW() / 2, cy = w.city.worldH() / 2, dx = cx - h.x, dy = cy - h.y, d = (float) Math.sqrt(dx * dx + dy * dy) + 0.001f;
        float[] s = w.city.nearestDrivable(h.x + dx / d * 130, h.y + dy / d * 130);
        return s != null ? s : new float[]{h.x, h.y};
    }

    private boolean send(float x, float y) {
        World.HotSpot h = new World.HotSpot();
        h.x = x;
        h.y = y;
        float[] to = spot(h), e = w.city.edgeSpawn(x, y);
        float[] start = e != null ? w.city.nearestDrivable(e[0], e[1]) : null;
        if (start == null) return false;
        Fleet.Vehicle v = w.fleet.make(Fleet.AMBULANCE);
        v.kind = Fleet.K_NEWS_VAN;
        v.x = start[0];
        v.y = start[1];
        v.homeX = start[0];
        v.homeY = start[1];
        if (!w.fleet.routing.route(v, to[0], to[1])) return false;
        v.state = Fleet.DRIVE;
        v.timer = 0;
        v.angle = (float) Math.atan2(to[1] - v.y, to[0] - v.x);
        w.fleet.vehicles.add(v);
        van = v;
        liveT = 5;
        lines = 0;
        return true;
    }

    private void leave() {
        van.state = Fleet.RETURN;
        van.stuckTimer = 0;
        w.fleet.service.routeHomeOrPark(van);
    }

    /** The van's own driving: to the scene, parked there, back out. True when it's done (and can go). */
    boolean step(Fleet.Vehicle v, float dt) {
        if (v.state == Fleet.SCENE) {
            v.speed = 0;
            return false;
        }
        v.timer += dt;
        boolean moving = w.fleet.driving.driveStep(v, dt, 40, 1);
        if (v.state == Fleet.DRIVE && (!moving || v.timer > 120)) {
            v.state = Fleet.SCENE;
            v.speed = 0;
            liveT = Math.min(liveT, 4);
            return false;
        }
        return v.state == Fleet.RETURN && (!moving || v.timer > 200);
    }
}
