package com.instantaxtion.zombiesandbox;

import java.util.ArrayList;

/**
 * ((1.1) The city's people, out in the open: a protest outside City Hall with riot police lined up in front of it,
 * a rumour of a vaccine that draws a crowd to the hospital, the civil-defence sirens wailing across the city (and
 * the dead heading for them), SOS painted on the roofs where groups hold out, and the search marks sprayed by the
 * doors of the places where they didn't.
 */
final class Society {
    private final World w;

    /** A crowd gathered somewhere: who's in it, the police lined up in front, where, why, how long. */
    private static final class Gathering {
        int kind;
        String place;
        float x, y, t, until, lineT;
        City.Building b;
        boolean warned;
        final ArrayList<Entity> crowd = new ArrayList<Entity>();
        final ArrayList<Entity> line = new ArrayList<Entity>();
        /** ((1.3) The one playing, the couple, or the players: they keep to the middle. */
        final ArrayList<Entity> centre = new ArrayList<Entity>();
        float bx, by, bvx, bvy;
    }

    static final int G_PROTEST = 1, G_RUMOUR = 2, G_PANIC_BUY = 3, G_PRAYER = 4, G_VIGIL = 5;
    /** ((1.3) Before it starts: a street musician, a wedding outside a church, a game in the park, a market. */
    static final int G_BUSKER = 6, G_WEDDING = 7, G_MATCH = 8, G_MARKET = 9;
    /**
     * ((1.3) For the drawing: what's going on in the middle of the crowd now. kind, x, y (the one playing or the couple),
     * and the ball's x, y. Null for nothing.
     */
    volatile float[] show;
    private Gathering now;
    private int protests, rumours, buys, prayers, vigils;
    private float gatherCd = 150, signT = 4, markT = 6, sirenT = -1, sirenEmit;
    private boolean sirensDone;
    /** Where the sirens stand: x, y. For the drawing as well. */
    volatile float[][] sirens;
    /** Whether they're sounding now (for the drawing). */
    volatile boolean sounding;
    /** Groups holding out, and how many they were at most: for the marks on the door when they're gone. */
    private final java.util.IdentityHashMap<World.Holdout, int[]> watched = new java.util.IdentityHashMap<World.Holdout, int[]>();
    /** Doors waiting for someone to come by and mark them: the building and the count to paint. */
    private final ArrayList<Object[]> unmarked = new ArrayList<Object[]>();
    /** The marks for the drawing: x, y (the door), the number of dead, and which way the wall faces. */
    volatile float[][] marks = new float[0][];
    private final ArrayList<float[]> markList = new ArrayList<float[]>();

    private static final String[] CHANTS = {"Tell us the truth!", "Let us out! Let us out!", "Where's the Mayor?",
            "We want answers!", "Open the roads!", "Protect our kids!"};
    private static final String[] BUYING = {"The supermarket on %s is a madhouse. People are fighting over bottled water.",
            "They've cleared every shelf at %s. Somebody punched the manager.", "There's a line round the block at %s and they're out of everything."};
    private static final String[] PRAYERS = {"they're singing.", "a preacher is telling them it's the end of days.",
            "they've lit candles on the steps.", "they're praying for it to be over."};
    private static final String[] RUMOURS = {"they're giving out a vaccine at %s", "%s has a cure, my cousin's a nurse there",
            "the army's flying people out from %s", "they're handing out shots at %s, it stops you turning"};

    Society(World w) {
        this.w = w;
    }

    /** Set by a load: any police still lined up at City Hall from before are let go (the crowd isn't kept in a save). */
    private boolean loaded;

    void update(float dt) {
        if (loaded) {
            loaded = false;
            for (City.Building b : w.city.buildings) {
                if (b.kind != City.CITY_HALL) continue;
                for (int i = 0, n = w.entities.size(); i < n; i++) {
                    Entity e = w.entities.get(i);
                    if (!e.dead && e.type == Entity.COP && e.task == Dispatch.T_HOLD && World.hypot(e.postX - b.doorX, e.postY - b.doorY) < 120)
                        Dispatch.release(e);
                }
            }
        }
        gathering(dt);
        sirens(dt);
        if ((signT -= dt) <= 0) {
            signT = 8;
            roofSigns();
        }
        if ((markT -= dt) <= 0) {
            markT = 3;
            searchMarks();
        }
    }

    // ---- A crowd gathered: one at a time ----

    private void gathering(float dt) {
        // ((1.5) City life switched off in Settings: no crowds, and any there is goes home.)
        if (!w.cityLife) {
            if (now != null) end(now, false);
            return;
        }
        if (now == null) {
            gatherCd -= dt;
            if (gatherCd > 0) return;
            gatherCd = 40;
            // Afterwards: candles where the most died, and people come to stand there together.
            if (w.aftermath == World.AFTER_RECOVERY) {
                if (vigils < 1) startVigil();
                return;
            }
            // ((1.3) Before it starts: the city's ordinary days out.)
            if (!w.outbreak && w.aftermath == World.AFTER_NONE) {
                peacetime();
                if (now != null) gatherCd = 120 + w.rnd.nextFloat() * 120;
                return;
            }
            if (!w.outbreak || w.aftermath != World.AFTER_NONE) return;
            int dead = w.zombieCount();
            // Early on, while most still think it can be handled: before the dead are everywhere.
            if (dead < 4 || dead > Math.max(120, w.humanCount() / 6)) return;
            // The first word of it: the shelves stripped.
            if (buys < 1 && dead < 40) startPanicBuying();
            else if (w.alert >= 1 && protests < 2 && (w.rnd.nextFloat() < 0.5f || rumours >= 1) && dead >= 8) startProtest();
            else if (rumours < 1 && w.alert >= 1 && dead >= 8) startRumour();
            else if (prayers < 1 && dead >= 15) startPrayer();
            if (now != null) gatherCd = 420;
            return;
        }
        Gathering g = now;
        g.t += dt;
        // ((1.3) A day out ends when the alert goes out: everyone heads off home.)
        if (g.kind >= G_BUSKER && (w.outbreak && w.alert >= 1 || w.aftermath != World.AFTER_NONE)) {
            end(g, false);
            return;
        }
        for (int i = g.crowd.size() - 1; i >= 0; i--) {
            Entity e = g.crowd.get(i);
            if (e.dead || e.gather == null) g.crowd.remove(i);
        }
        int near = w.spatial.countZombiesNear(g.x, g.y, 320);
        if (near >= 3) {
            // The dead find the crowd: everyone runs, and the police turn to face them.
            w.dispatch.say(Dispatch.WHO_INFO, null, "News: The dead have reached the crowd at " + g.place + ". People are running in every direction.", g.x, g.y);
            w.stats.card("The dead reach the crowd at " + g.place, g.x, g.y);
            w.timeline("The dead reached the crowd at " + g.place, g.x, g.y);
            w.emit(Sfx.PANIC, g.x, g.y);
            end(g, true);
            return;
        }
        if (g.kind >= G_BUSKER) {
            for (int i = g.centre.size() - 1; i >= 0; i--) if (g.centre.get(i).gather == null) g.centre.remove(i);
            peaceStep(g, dt);
            if (now == null) return;
        }
        if (g.crowd.size() < 4 || g.t >= g.until) {
            if (g.kind >= G_BUSKER) {
                peaceEnd(g);
                end(g, false);
                return;
            }
            w.dispatch.say(Dispatch.WHO_INFO, null, "News: The crowd at " + g.place + " is breaking up.", g.x, g.y);
            end(g, false);
            return;
        }
        if (g.kind < G_BUSKER && (g.lineT -= dt) <= 0) {
            g.lineT = 22 + w.rnd.nextFloat() * 12;
            Entity v = g.crowd.get(w.rnd.nextInt(g.crowd.size()));
            if (g.kind == G_PROTEST) {
                w.dispatch.say(Dispatch.WHO_INFO, null, "Crowd at " + g.place + ": \"" + CHANTS[w.rnd.nextInt(CHANTS.length)] + "\"", g.x, g.y);
                w.emit(Sfx.PANIC, g.x, g.y);
                // Every so often it boils over.
                if (g.t > 60 && !g.warned && w.rnd.nextFloat() < 0.18f && w.riot == null) {
                    g.warned = true;
                    if (w.events.riot(g.x, g.y)) {
                        w.stats.card("The protest at " + g.place + " turned into a riot", g.x, g.y);
                        end(g, false);
                        return;
                    }
                }
            } else if (g.kind == G_PANIC_BUY) {
                w.dispatch.say(Dispatch.WHO_911, v, "911 Caller: " + BUYING[w.rnd.nextInt(BUYING.length)].replace("%s", g.place), g.x, g.y);
                // The shelves empty.
                if (g.b != null) g.b.looted = true;
            } else if (g.kind == G_PRAYER) {
                w.dispatch.say(Dispatch.WHO_INFO, null, "Crowd outside " + g.place + ": " + PRAYERS[w.rnd.nextInt(PRAYERS.length)], g.x, g.y);
                if (w.rnd.nextFloat() < 0.5f) w.emit(Sfx.BELL, g.x, g.y);
            } else if (g.kind == G_VIGIL) {
                if (!g.warned) {
                    g.warned = true;
                    w.dispatch.say(Dispatch.WHO_INFO, null, "News: A crowd has gathered with candles at " + g.place + " to remember those who died.", g.x, g.y);
                }
            } else {
                w.dispatch.say(Dispatch.WHO_911, v, "911 Caller: There's hundreds outside " + g.place + ". Everyone's pushing to get to the doors.", g.x, g.y);
                if (!g.warned && g.t > 50) {
                    g.warned = true;
                    w.dispatch.say(Dispatch.WHO_INFO, null, "News: " + World.cap(g.place) + " says there is no vaccine and no cure. "
                            + "It's asking people to go home or to a safe zone.", g.x, g.y);
                    // Some believe it.
                    for (int i = g.crowd.size() - 1; i >= 0; i--)
                        if (w.rnd.nextFloat() < 0.45f) release(g.crowd.remove(i), false);
                }
            }
        }
        // The police line holds in front of the doors.
        for (int i = g.line.size() - 1; i >= 0; i--) {
            Entity e = g.line.get(i);
            if (e.dead || e.task != Dispatch.T_HOLD) g.line.remove(i);
        }
    }

    private void startProtest() {
        City.Building hall = null;
        for (City.Building b : w.city.buildings) if (b.kind == City.CITY_HALL && !b.collapsed) hall = b;
        if (hall == null) {
            protests = 2;
            return;
        }
        Gathering g = gather(G_PROTEST, hall, "City Hall", 18, 36, null);
        if (g == null) return;
        protests++;
        g.until = 160 + w.rnd.nextFloat() * 100;
        w.dispatch.say(Dispatch.WHO_INFO, null, "News: Hundreds have gathered outside City Hall demanding answers about the attacks.", g.x, g.y);
        w.stats.card("Protest at City Hall", g.x, g.y);
        w.timeline("A protest at City Hall", g.x, g.y);
        policeLine(g);
    }

    private void startRumour() {
        City.Building best = null;
        float bd = Float.MAX_VALUE;
        float cx = w.city.worldW() / 2, cy = w.city.worldH() / 2;
        for (City.Building b : w.city.buildings) {
            if (b.collapsed || b.kind != City.HOSPITAL) continue;
            float d = (float) World.hypot(b.doorX - cx, b.doorY - cy);
            if (d < bd) {
                bd = d;
                best = b;
            }
        }
        if (best == null) {
            rumours = 1;
            return;
        }
        String place = "the hospital on " + street(best);
        Gathering g = gather(G_RUMOUR, best, place, 20, 40, null);
        if (g == null) return;
        rumours++;
        g.until = 150 + w.rnd.nextFloat() * 80;
        String r = String.format(java.util.Locale.US, RUMOURS[w.rnd.nextInt(RUMOURS.length)], place);
        w.dispatch.say(Dispatch.WHO_911, null, "911 Caller: Is it true " + r + "?", g.x, g.y);
        w.dispatch.say(Dispatch.WHO_INFO, null, "News: A rumour is spreading that " + r + ". Crowds are heading there.", g.x, g.y);
        w.stats.card("A rumour draws a crowd to " + place, g.x, g.y);
        w.timeline("A rumour of a cure drew a crowd to " + place, g.x, g.y);
    }

    private void startPanicBuying() {
        City.Building best = null;
        int bestScore = -1;
        for (City.Building b : w.city.buildings) {
            if (b.collapsed || b.kind != City.MARKET && b.kind != City.MALL) continue;
            int score = b.kind == City.MARKET ? 2 : 1;
            if (score > bestScore || score == bestScore && w.rnd.nextFloat() < 0.3f) {
                bestScore = score;
                best = b;
            }
        }
        if (best == null) {
            buys = 1;
            return;
        }
        String place = (best.kind == City.MALL ? "the mall on " : "the supermarket on ") + street(best);
        Gathering g = gather(G_PANIC_BUY, best, place, 16, 30, null);
        if (g == null) return;
        buys++;
        g.until = 120 + w.rnd.nextFloat() * 60;
        w.dispatch.say(Dispatch.WHO_INFO, null, "News: Panic buying at " + place + " as word of the attacks spreads.", g.x, g.y);
        w.stats.card("Panic buying at " + place, g.x, g.y);
        w.timeline("Panic buying at " + place, g.x, g.y);
    }

    private void startPrayer() {
        City.Building best = null;
        float bd = Float.MAX_VALUE;
        for (City.Building b : w.city.buildings) {
            if (b.collapsed || b.kind != City.CHURCH && b.kind != City.SPIRE || b.holdout != null) continue;
            // Away from the worst of it.
            int z = w.spatial.countZombiesNear(b.doorX, b.doorY, 500);
            float d = z * 1000 + w.rnd.nextFloat() * 400;
            if (d < bd) {
                bd = d;
                best = b;
            }
        }
        if (best == null || bd >= 1000) {
            prayers = 1;
            return;
        }
        String place = "the church on " + street(best);
        Gathering g = gather(G_PRAYER, best, place, 12, 26, null);
        if (g == null) return;
        prayers++;
        g.until = 150 + w.rnd.nextFloat() * 90;
        w.emit(Sfx.BELL, g.x, g.y);
        w.dispatch.say(Dispatch.WHO_INFO, null, "News: People are gathering to pray outside " + place + ".", g.x, g.y);
        w.stats.card("A prayer vigil at " + place, g.x, g.y);
    }

    private void startVigil() {
        float[][] ms = w.dynamics.memorials;
        if (ms.length == 0) {
            if (w.time > 0 && vigils == 0 && w.aftermath == World.AFTER_RECOVERY) vigilWait++;
            if (vigilWait > 12) vigils = 1;
            return;
        }
        float[] m = ms[0];
        String place = "the memorial on " + w.city.placeName(m[0], m[1]);
        Gathering g = gather(G_VIGIL, null, place, 10, 24, new float[]{m[0], m[1]});
        vigils = 1;
        if (g == null) return;
        g.until = 160 + w.rnd.nextFloat() * 60;
        g.lineT = 8;
        w.stats.card("A candlelight vigil at " + place, g.x, g.y);
        w.timeline("A candlelight vigil at " + place, g.x, g.y);
    }

    private int vigilWait;

    // ---- ((1.3) Before it starts: the city's days out ----

    private static final String[] TUNES = {"a guitar", "a saxophone", "a fiddle", "an accordion", "steel drums", "a trumpet"};
    private static final String[] BUSKING = {"is playing to a crowd", "has drawn a crowd", "has people dancing", "is getting a round of applause"};
    private static final String[] STALLS = {"fruit and vegetables", "flowers", "bread and cakes", "honey and jam", "second-hand books"};

    private String peaceName(Gathering g) {
        switch (g.kind) {
            case G_BUSKER: return "a street musician in " + g.place;
            case G_WEDDING: return "a wedding at " + g.place;
            case G_MATCH: return "a game in " + g.place;
            default: return "the market in " + g.place;
        }
    }

    private void peacetime() {
        if (w.city.openAreas.isEmpty()) return;
        int pick = w.rnd.nextInt(4);
        if (pick == 1) {
            // A wedding: a church with nobody hiding in it.
            City.Building best = null;
            for (City.Building b : w.city.buildings)
                if (!b.collapsed && (b.kind == City.CHURCH || b.kind == City.SPIRE) && (best == null || w.rnd.nextFloat() < 0.4f)) best = b;
            if (best == null) pick = 0;
            else {
                Gathering g = gather(G_WEDDING, best, "the church on " + street(best), 14, 26, null);
                if (g == null) return;
                g.until = 110 + w.rnd.nextFloat() * 50;
                centre(g, 2, 1, 0);
                w.emit(Sfx.BELL, g.x, g.y);
                w.dispatch.say(Dispatch.WHO_INFO, null, "Wedding bells at " + g.place + ": the guests are waiting outside for the happy couple.", g.x, g.y);
                w.stats.card("A wedding at " + g.place, g.x, g.y);
                return;
            }
        }
        // The others: out in a park or a square.
        float[] area = null;
        for (int k = 0; k < 10; k++) {
            float[] a = w.city.openAreas.get(w.rnd.nextInt(w.city.openAreas.size()));
            if (a[2] == 2) continue;
            // A game wants grass; music and a market a square if there is one.
            if (pick == 2 ? a[2] == 0 : a[2] == 1 || area == null) area = a;
            if (pick == 2 ? a[2] == 0 : a[2] == 1) break;
        }
        if (area == null) return;
        float[] at = w.dailyLife.areaPoint(area);
        if (at == null) return;
        String place = w.city.placeName(at[0], at[1]);
        if (pick == 2) {
            Gathering g = gather(G_MATCH, null, place, 14, 24, at);
            if (g == null) return;
            g.until = 130 + w.rnd.nextFloat() * 70;
            centre(g, 8, 2, 14);
            g.bx = g.x;
            g.by = g.y;
            w.dispatch.say(Dispatch.WHO_INFO, null, "A pick-up game of football in " + place + " has drawn a crowd.", g.x, g.y);
            w.stats.card("A football game in " + place, g.x, g.y);
        } else if (pick == 3) {
            Gathering g = gather(G_MARKET, null, place, 14, 28, at);
            if (g == null) return;
            g.until = 150 + w.rnd.nextFloat() * 90;
            w.dispatch.say(Dispatch.WHO_INFO, null, "It's market day in " + place + ": stalls selling " + STALLS[w.rnd.nextInt(STALLS.length)]
                    + " and " + STALLS[w.rnd.nextInt(STALLS.length)] + ".", g.x, g.y);
            w.stats.card("Market day in " + place, g.x, g.y);
        } else {
            Gathering g = gather(G_BUSKER, null, place, 8, 16, at);
            if (g == null) return;
            g.until = 100 + w.rnd.nextFloat() * 60;
            centre(g, 1, 1, 0);
            w.dispatch.say(Dispatch.WHO_INFO, null, "A street musician with " + TUNES[w.rnd.nextInt(TUNES.length)] + " is playing in " + place + ".", g.x, g.y);
            w.stats.card("A street musician in " + place, g.x, g.y);
        }
    }

    /** Some of the crowd go in the middle: the one playing, the couple, the players. */
    private void centre(Gathering g, int n, int mode, float spread) {
        for (int i = 0; i < g.crowd.size() && g.centre.size() < n; i++) {
            Entity e = g.crowd.get(i);
            float[] p = mode == 1 && n == 2 ? w.city.findWalkable(g.x + (g.centre.size() * 2 - 1) * 3, g.y) : w.city.findWalkable(
                    g.x + (w.rnd.nextFloat() * 2 - 1) * spread, g.y + (w.rnd.nextFloat() * 2 - 1) * spread);
            if (p == null) p = new float[]{g.x, g.y};
            e.gather = new float[]{g.x, g.y, p[0], p[1], mode};
            g.centre.add(e);
        }
    }

    private void peaceStep(Gathering g, float dt) {
        float sx = g.x, sy = g.y;
        if (!g.centre.isEmpty()) {
            Entity c = g.centre.get(0);
            sx = c.x;
            sy = c.y;
        }
        if (g.kind == G_MATCH) {
            // The ball: kicked about between the players, kept on the pitch.
            if (!g.centre.isEmpty() && w.rnd.nextFloat() < dt * 1.2f) {
                Entity k = g.centre.get(w.rnd.nextInt(g.centre.size()));
                if (World.hypot(k.x - g.bx, k.y - g.by) < 14) {
                    float a = w.rnd.nextFloat() * World.TAU, sp = 25 + w.rnd.nextFloat() * 35;
                    g.bvx = (float) Math.cos(a) * sp;
                    g.bvy = (float) Math.sin(a) * sp;
                } else {
                    // Nobody near it: it rolls to whoever's closest.
                    float d = (float) World.hypot(k.x - g.bx, k.y - g.by) + 0.001f;
                    g.bvx = (k.x - g.bx) / d * 20;
                    g.bvy = (k.y - g.by) / d * 20;
                }
            }
            float nx = g.bx + g.bvx * dt, ny = g.by + g.bvy * dt;
            if (World.hypot(nx - g.x, ny - g.y) > 24 || w.city.solidAt(nx, ny)) {
                g.bvx = -g.bvx * 0.5f;
                g.bvy = -g.bvy * 0.5f;
            } else {
                g.bx = nx;
                g.by = ny;
            }
            g.bvx *= 1 - Math.min(1, dt * 1.5f);
            g.bvy *= 1 - Math.min(1, dt * 1.5f);
            if ((g.lineT -= dt) <= 0 && w.rnd.nextFloat() < 0.5f) {
                g.lineT = 25 + w.rnd.nextFloat() * 20;
                w.dispatch.say(Dispatch.WHO_INFO, null, "Goal! A cheer goes up from the game in " + g.place + ".", g.x, g.y);
            }
        } else if (g.kind == G_BUSKER) {
            if ((g.lineT -= dt) <= 0) {
                g.lineT = 30 + w.rnd.nextFloat() * 20;
                w.dispatch.say(Dispatch.WHO_INFO, null, "The street musician in " + g.place + " " + BUSKING[w.rnd.nextInt(BUSKING.length)] + ".", g.x, g.y);
            }
        } else if (g.kind == G_WEDDING) {
            // The couple come out to bells and confetti.
            if (!g.warned && g.t > 20) {
                g.warned = true;
                w.emit(Sfx.BELL, g.x, g.y);
                confetti(sx, sy, 60);
                w.dispatch.say(Dispatch.WHO_INFO, null, "The happy couple are out of " + g.place + " to cheers and confetti.", g.x, g.y);
            }
            g.lineT = 999;
        } else g.lineT = 999;
        // (Written in place: a new array every step was garbage for the collector.)
        float[] sh = show;
        if (sh == null) show = sh = new float[5];
        sh[0] = g.kind;
        sh[1] = sx;
        sh[2] = sy;
        sh[3] = g.bx;
        sh[4] = g.by;
    }

    private void confetti(float x, float y, int n) {
        int[] cols = {0xFFFFFFFF, 0xFFF4A6C8, 0xFFA6D8F4, 0xFFF4E3A6, 0xFFB8F4A6};
        for (int k = 0; k < n; k++) {
            float a = w.rnd.nextFloat() * World.TAU, sp = 10 + w.rnd.nextFloat() * 30;
            w.effects.particle(x, y, (float) Math.cos(a) * sp, (float) Math.sin(a) * sp, 1.5f + w.rnd.nextFloat() * 1.5f, 1.2f,
                    cols[k % cols.length], World.P_DOT);
        }
    }

    private void peaceEnd(Gathering g) {
        if (g.kind == G_WEDDING) {
            w.emit(Sfx.BELL, g.x, g.y);
            confetti(g.x, g.y, 40);
        }
        if (g.kind == G_MATCH)
            w.dispatch.say(Dispatch.WHO_INFO, null, "The game in " + g.place + " is over. " + (w.rnd.nextBoolean() ? "The shirts won." : "The skins won."), g.x, g.y);
    }

    private String street(City.Building b) {
        String p = w.city.placeName(b.doorX, b.doorY);
        int amp = p.indexOf(" & ");
        return amp > 0 ? p.substring(0, amp) : p;
    }

    /** People from round about make for the building's doors. */
    private Gathering gather(int kind, City.Building b, String place, int min, int max, float[] at) {
        float[] spot;
        if (b != null) {
            // The square in front of the doors: away from the building's middle.
            float bx = (b.x0 + b.x1) / 2, by = (b.y0 + b.y1) / 2, dx = b.doorX - bx, dy = b.doorY - by, d = (float) Math.sqrt(dx * dx + dy * dy) + 0.001f;
            spot = w.city.findWalkable(b.doorX + dx / d * 46, b.doorY + dy / d * 46);
        } else spot = w.city.findWalkable(at[0], at[1]);
        if (spot == null) return null;
        Gathering g = new Gathering();
        g.kind = kind;
        g.b = b;
        g.place = place;
        g.x = spot[0];
        g.y = spot[1];
        g.lineT = 30;
        int want = min + w.rnd.nextInt(max - min + 1);
        for (int i = 0, n = w.entities.size(); i < n && g.crowd.size() < want; i++) {
            Entity e = w.entities.get(i);
            if (!free(e)) continue;
            float ex = e.x - g.x, ey = e.y - g.y;
            if (ex * ex + ey * ey > 1500 * 1500 || w.rnd.nextFloat() < 0.35f) continue;
            e.gather = new float[]{g.x, g.y, g.x, g.y};
            e.gatherKind = (byte) kind;
            e.gatherNext = 0;
            g.crowd.add(e);
        }
        if (g.crowd.size() < min / 2) {
            for (Entity e : g.crowd) e.gather = null;
            return null;
        }
        now = g;
        return g;
    }

    private boolean free(Entity e) {
        // ((1.3) Before it starts, only those out and about: not someone at home or at work.)
        if (!w.outbreak && e.stayIn != null) return false;
        return !e.dead && e.type == Entity.CIVILIAN && e != w.controlled && !e.infected && e.task == Dispatch.T_NONE && e.leader == null
                && e.fleeTimer <= 0 && e.gather == null && e.crowdAt == null && e.roof == null && !e.caravan && !e.militia && e.holdout == null
                && e.base == null && e.raid == null && e.scavenge == null && !e.inmate && e.zone == null && e.ride == null && e.rig == null
                && e.riotUntil <= w.time && e.bitPlan == 0
                && e.mourn == null && e.aidFor == null;
    }

    /** Riot police (or any police) between the crowd and the doors. */
    private void policeLine(Gathering g) {
        float dx = g.b.doorX - g.x, dy = g.b.doorY - g.y, d = (float) Math.sqrt(dx * dx + dy * dy) + 0.001f;
        dx /= d;
        dy /= d;
        for (int k = 0; k < 5; k++) {
            Entity best = null;
            float bd = 1600 * 1600;
            for (int i = 0, n = w.entities.size(); i < n; i++) {
                Entity e = w.entities.get(i);
                if (e.dead || e.type != Entity.COP || e.task != Dispatch.T_NONE || g.line.contains(e) || e == w.controlled) continue;
                if (e.ride != null || e.rig != null || e.role == Entity.ROLE_PILOT || e.role == Entity.ROLE_SAR || w.ops.jobs.keeps(e, Jobs.P_POST)) continue;
                float ex = e.x - g.x, ey = e.y - g.y, ed = ex * ex + ey * ey - (e.role == Entity.ROLE_RIOT ? 600 * 600 : 0);
                if (ed < bd) {
                    bd = ed;
                    best = e;
                }
            }
            if (best == null) break;
            float side = (k - 2) * 11;
            float[] p = w.city.findWalkable(g.x + dx * 22 - dy * side, g.y + dy * 22 + dx * side);
            Dispatch.release(best);
            best.task = Dispatch.T_HOLD;
            best.holdNote = "Holding the line in front of City Hall";
            best.postX = p != null ? p[0] : g.x + dx * 22;
            best.postY = p != null ? p[1] : g.y + dy * 22;
            g.line.add(best);
        }
        if (!g.line.isEmpty())
            w.dispatch.say(Dispatch.WHO_POLICE, g.line.get(0), "Police Command: Riot units to City Hall. Hold the steps, keep it peaceful.", g.x, g.y);
    }

    private void end(Gathering g, boolean run) {
        show = null;
        g.centre.clear();
        for (Entity e : g.crowd) release(e, run);
        for (Entity e : g.line) if (!e.dead && e.task == Dispatch.T_HOLD) Dispatch.release(e);
        g.crowd.clear();
        g.line.clear();
        now = null;
    }

    private void release(Entity e, boolean run) {
        e.gather = null;
        e.gatherKind = 0;
        if (run && !e.dead) {
            e.aware = true;
            e.fleeTimer = Math.max(e.fleeTimer, 4);
        }
    }

    /** One of the crowd: to the doors, and milling there. True while it has them. */
    boolean step(Entity e, float dt) {
        float[] g = e.gather;
        if (g == null) return false;
        if (e == w.controlled || e.ride != null || e.rig != null || e.fleeTimer > 0 || e.riotUntil > w.time || e.task != Dispatch.T_NONE || e.infected) {
            release(e, false);
            return false;
        }
        // Now and then: the dead too close. (The crowd as a whole runs when they reach it: see gathering.)
        if ((e.gatherNext -= dt) <= 0) {
            e.gatherNext = 1 + w.rnd.nextFloat();
            if (w.spatial.countZombiesNear(e.x, e.y, 110) > 0) {
                release(e, true);
                return false;
            }
        }
        float dx = g[2] - e.x, dy = g[3] - e.y;
        // ((1.3) The players in a game run about after the ball.)
        if (g.length > 4 && g[4] == 2 && (w.rnd.nextFloat() < dt * 1.5f || dx * dx + dy * dy < 25)) {
            Gathering gg = now;
            if (gg != null) {
                float[] p = w.city.findWalkable(gg.bx + w.rnd.nextFloat() * 24 - 12, gg.by + w.rnd.nextFloat() * 24 - 12);
                if (p != null && World.hypot(p[0] - g[0], p[1] - g[1]) < 26) {
                    g[2] = p[0];
                    g[3] = p[1];
                }
            }
            w.wilds.walkToSpot(e, g[2], g[3], e.speed * 1.4f);
            return true;
        }
        if (dx * dx + dy * dy < 25) {
            // ((1.3) The one in the middle stays put.)
            if (g.length > 4 && g[4] == 1) {
                w.movement.steer(e, 0, 0, 0);
                return true;
            }
            // A new place in the crowd every so often.
            // ((1.3) For a day out, round the edge: a ring of people watching, not a crush in the middle.)
            boolean ring = e.gatherKind >= G_BUSKER && e.gatherKind != G_MARKET;
            float a = w.rnd.nextFloat() * World.TAU, r = ring ? (e.gatherKind == G_MATCH ? 30 : 13) + w.rnd.nextFloat() * 14 : 6 + w.rnd.nextFloat() * 30;
            float[] p = w.city.findWalkable(g[0] + (float) Math.cos(a) * r, g[1] + (float) Math.sin(a) * r);
            if (p != null) {
                g[2] = p[0];
                g[3] = p[1];
            }
            w.movement.steer(e, 0, 0, 0);
            return true;
        }
        float far = (float) World.hypot(g[0] - e.x, g[1] - e.y);
        w.wilds.walkToSpot(e, g[2], g[3], far > 60 ? e.speed * 1.2f : e.speed * 0.45f);
        return true;
    }

    /** For the Watch button: someone in the crowd, and what it is (or null). */
    Object[] watchable() {
        Gathering g = now;
        if (g == null || g.crowd.isEmpty()) return null;
        if (g.kind >= G_BUSKER) return new Object[]{g.centre.isEmpty() ? g.crowd.get(0) : g.centre.get(0), World.cap(peaceName(g))};
        return new Object[]{g.crowd.get(0), g.kind == G_PROTEST ? "The protest at City Hall" : g.kind == G_VIGIL ? "The vigil at " + g.place : "The crowd at " + g.place};
    }

    // ---- The civil-defence sirens ----

    private void placeSirens() {
        ArrayList<float[]> out = new ArrayList<float[]>();
        for (City.Facility f : w.city.facilities) {
            if (f.kind != City.FACILITY_POLICE && f.kind != City.FACILITY_FIRE) continue;
            float[] p = w.city.findWalkable(f.x + f.r * 0.7f, f.y - f.r * 0.7f);
            if (p != null) out.add(p);
        }
        for (City.Building b : w.city.buildings) {
            if (b.kind != City.CITY_HALL || b.collapsed) continue;
            float[] p = w.city.findWalkable(b.doorX + 18, b.doorY);
            if (p != null) out.add(p);
        }
        // On the bigger maps, a few more out in the districts so every part of town hears them.
        int extra = Math.min(8, (int) (w.city.worldW() * w.city.worldH() / (2400f * 2400f)));
        for (int k = 0; k < extra; k++) {
            float[] p = w.city.findWalkable(w.city.worldW() * (0.15f + 0.7f * w.rnd.nextFloat()), w.city.worldH() * (0.15f + 0.7f * w.rnd.nextFloat()));
            if (p != null) out.add(p);
        }
        sirens = out.toArray(new float[0][]);
    }

    /** The city is told to take cover: every siren wails for a minute and a half. */
    void soundSirens() {
        if (sirensDone) return;
        sirensDone = true;
        if (sirens == null) placeSirens();
        if (sirens.length == 0) return;
        sirenT = 90;
        sirenEmit = 0;
        sounding = true;
        w.stats.card("The civil-defence sirens are sounding", w.city.worldW() / 2, w.city.worldH() / 2);
        w.timeline("The civil-defence sirens sounded");
    }

    private void sirens(float dt) {
        if (sirens == null && w.city != null && w.lodFrame % 300 == 17) placeSirens();
        if (sirenT <= 0) return;
        sirenT -= dt;
        if ((sirenEmit -= dt) <= 0) {
            sirenEmit = 6.5f;
            for (float[] s : sirens) {
                w.emit(Sfx.RAID_SIREN, s[0], s[1]);
                // What the living hear as a warning, the dead hear as a call.
                w.noise(s[0], s[1], 380);
            }
        }
        if (sirenT <= 0) {
            sounding = false;
            w.dispatch.say(Dispatch.WHO_INFO, null, "News: The sirens have stopped. The dead heard them too: stay away from the siren poles.",
                    w.city.worldW() / 2, w.city.worldH() / 2);
        }
    }

    // ---- SOS on the roofs ----

    private void roofSigns() {
        for (int i = 0; i < w.holdouts.size(); i++) {
            World.Holdout h = w.holdouts.get(i);
            City.Building b = h.b;
            if (b == null || b.collapsed) continue;
            int alive = Math.max(0, h.count);
            if (b.roofSign == 0 && h.fort >= 15) b.roofSign = (byte) (h.count <= 4 ? 2 : 1);
            if (b.roofSign != 0) b.roofAlive = h.lastStand ? 0 : alive;
            int[] seen = watched.get(h);
            if (seen == null) watched.put(h, seen = new int[]{alive, 0});
            seen[0] = Math.max(seen[0], alive);
            seen[1] = h.lastStand ? 1 : 0;
        }
        // Up on a roof, waiting for a helicopter: HELP.
        for (int i = 0, n = w.entities.size(); i < n; i++) {
            Entity e = w.entities.get(i);
            if (e.dead || e.roof == null || e.type != Entity.CIVILIAN || e.onTower == false) continue;
            if (e.roof.roofSign == 0) e.roof.roofSign = 2;
        }
        // The groups that are gone: their doors to be marked.
        java.util.Iterator<java.util.Map.Entry<World.Holdout, int[]>> it = watched.entrySet().iterator();
        while (it.hasNext()) {
            java.util.Map.Entry<World.Holdout, int[]> en = it.next();
            World.Holdout h = en.getKey();
            if (!h.gone) continue;
            // ((1.8) Read before the removal: an IdentityHashMap's entry is dead once removed, and getValue threw.)
            int[] seen = en.getValue();
            it.remove();
            if (h.b == null) continue;
            h.b.roofAlive = 0;
            unmarked.add(new Object[]{h.b, seen[1] == 1 ? seen[0] : 0});
        }
    }

    // ---- The marks sprayed by a door once it's been searched ----

    private void searchMarks() {
        if (unmarked.isEmpty()) return;
        for (int i = unmarked.size() - 1; i >= 0; i--) {
            City.Building b = (City.Building) unmarked.get(i)[0];
            int dead = (Integer) unmarked.get(i)[1];
            if (b.collapsed) {
                unmarked.remove(i);
                continue;
            }
            if (w.spatial.countZombiesNear(b.doorX, b.doorY, 90) > 0) continue;
            boolean seen = false;
            for (int k = 0, n = w.spatial.gatherArmed(b.doorX, b.doorY, 60); k < n && !seen; k++) {
                Entity o = w.gathered[k];
                seen = !o.dead && (o.type == Entity.COP || o.type == Entity.SOLDIER) && Math.abs(o.x - b.doorX) < 60 && Math.abs(o.y - b.doorY) < 60;
            }
            // Afterwards, the crews clearing the city get round to every one.
            if (!seen && w.aftermath != World.AFTER_RECOVERY) continue;
            unmarked.remove(i);
            float bx = (b.x0 + b.x1) / 2, by = (b.y0 + b.y1) / 2;
            float face = (float) Math.atan2(b.doorY - by, b.doorX - bx);
            markList.add(new float[]{b.doorX, b.doorY, dead, face});
            if (markList.size() > 120) markList.remove(0);
            marks = markList.toArray(new float[0][]);
            b.searched = dead + 1;
        }
    }

    // ---- The save ----

    void write(java.io.DataOutputStream out) throws java.io.IOException {
        out.writeBoolean(sirensDone);
        out.writeInt(protests);
        out.writeInt(rumours);
        out.writeInt(buys);
        out.writeInt(prayers);
        out.writeInt(vigils);
        float[][] ms = marks;
        out.writeInt(ms.length);
        for (float[] m : ms) for (int k = 0; k < 4; k++) out.writeFloat(m[k]);
        // The roofs painted.
        int n = 0;
        for (City.Building b : w.city.buildings) if (b.roofSign != 0) n++;
        out.writeInt(n);
        for (int i = 0; i < w.city.buildings.size(); i++) {
            City.Building b = w.city.buildings.get(i);
            if (b.roofSign == 0) continue;
            out.writeInt(i);
            out.writeByte(b.roofSign);
        }
    }

    void read(java.io.DataInputStream in) throws java.io.IOException {
        loaded = true;
        now = null;
        show = null;
        sirensDone = in.readBoolean();
        protests = in.readInt();
        rumours = in.readInt();
        buys = in.readInt();
        prayers = in.readInt();
        vigils = in.readInt();
        markList.clear();
        for (int i = 0, n = in.readInt(); i < n; i++) markList.add(new float[]{in.readFloat(), in.readFloat(), in.readFloat(), in.readFloat()});
        marks = markList.toArray(new float[0][]);
        for (int i = 0, n = in.readInt(); i < n; i++) {
            int bi = in.readInt();
            byte s = in.readByte();
            if (bi >= 0 && bi < w.city.buildings.size()) w.city.buildings.get(bi).roofSign = s;
        }
    }
}
