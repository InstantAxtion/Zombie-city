package com.instantaxtion.zombiesandbox;

import java.util.Random;

import static com.instantaxtion.zombiesandbox.City.*;

/**
 * ((2.0) Lake Country: a great ragged lake, all bays and points, fills the middle of the map, fed by rivers from the
 * hills and drained by a wider one. A road runs right round its shore with cabins and jetties along it, and the towns
 * stand round it on the land side of the road with lakefront parks, police, piers and boats. A winding causeway runs
 * out to an island village and on to the far shore (the quick way over, and the choke point).
 */
final class LakeTownsMap extends TownsMap {
    LakeTownsMap(City city) {
        super(city);
    }

    float cx, cy, R, sx, sy, p1, p2, p3;
    /** The shore road's distance out past the shore. */
    float roadOut;
    /** Bays (+) and points (-) on the shore: angle, depth (fraction of R), width (radians). */
    float[] bays;
    /** The island: middle, radius; the small islets {x, y, r, ...}. */
    float ix, iy, ir;
    float[] islets;
    /** The rivers in and the one out: their lines of points, half-widths, and the tiles they cover. */
    final java.util.List<float[]> rivers = new java.util.ArrayList<float[]>();
    final java.util.List<Float> riverHalf = new java.util.ArrayList<Float>();
    boolean[] river;
    float[] riverAngle;
    long noiseSeed;

    /** How far the shore is from the middle at angle a (tiles, before the stretch). */
    float shoreAt(float a) {
        // (Noise read round a circle, so the shore meets itself again without a seam.)
        float c = (float) Math.cos(a), s = (float) Math.sin(a);
        float f = 0.085f * (float) Math.sin(2 * a + p1) + 0.06f * (float) Math.sin(3 * a + p2) + 0.035f * (float) Math.sin(5 * a + p3)
                + 0.2f * (fbm(c * 1.6f + 9, s * 1.6f + 9, noiseSeed) - 0.5f) + 0.07f * (fbm(c * 5 + 31, s * 5 + 31, noiseSeed + 5) - 0.5f);
        for (int k = 0; k < bays.length; k += 3) {
            float d = a - bays[k];
            d = (float) Math.atan2(Math.sin(d), Math.cos(d));
            f += bays[k + 1] * (float) Math.exp(-d * d / (bays[k + 2] * bays[k + 2]));
        }
        return R * (1 + f);
    }

    /** Whether x, y is open water in the lake (not the island or an islet). */
    boolean lake(float x, float y) {
        float dx = (x - cx) / sx, dy = (y - cy) / sy;
        float a = (float) Math.atan2(dy, dx), d = (float) Math.sqrt(dx * dx + dy * dy);
        if (d >= shoreAt(a)) return false;
        return !island(x, y);
    }

    boolean island(float x, float y) {
        float ex = x - ix, ey = y - iy, d = (float) Math.sqrt(ex * ex + ey * ey);
        float a = (float) Math.atan2(ey, ex);
        if (d < ir * (0.85f + 0.3f * fbm((float) Math.cos(a) * 2 + 50, (float) Math.sin(a) * 2 + 50, noiseSeed + 9))) return true;
        for (int k = 0; k < islets.length; k += 3) {
            float ox = x - islets[k], oy = y - islets[k + 1];
            if (ox * ox + oy * oy < islets[k + 2] * islets[k + 2]) return true;
        }
        return false;
    }

    /** The point at angle a, out from the shore by out tiles. */
    float[] ring(float a, float out) {
        float d = shoreAt(a) + out;
        return new float[]{cx + (float) Math.cos(a) * d * sx, cy + (float) Math.sin(a) * d * sy};
    }

    float angleOf(float x, float y) {
        return (float) Math.atan2((y - cy) / sy, (x - cx) / sx);
    }

    static float gap(float a, float b) {
        float d = a - b;
        return Math.abs((float) Math.atan2(Math.sin(d), Math.cos(d)));
    }

    @Override
    void layout() {
        begin(6017);
        noiseSeed = city.cfg.seed * 613L + 29;
        cx = N * (0.47f + r.nextFloat() * 0.06f);
        cy = N * (0.47f + r.nextFloat() * 0.06f);
        R = N * 0.2f;
        boolean wide = r.nextBoolean();
        sx = wide ? 1.15f : 0.87f;
        sy = wide ? 0.87f : 1.15f;
        p1 = r.nextFloat() * 6.28f;
        p2 = r.nextFloat() * 6.28f;
        p3 = r.nextFloat() * 6.28f;
        roadOut = Math.max(6, N / 120f);
        // Two or three deep bays and a couple of points out into the lake.
        int nb = 4 + r.nextInt(2);
        bays = new float[nb * 3];
        for (int k = 0; k < nb; k++) {
            bays[k * 3] = r.nextFloat() * 6.2832f;
            bays[k * 3 + 1] = k < 3 ? 0.14f + r.nextFloat() * 0.12f : -(0.12f + r.nextFloat() * 0.08f);
            bays[k * 3 + 2] = 0.12f + r.nextFloat() * 0.14f;
        }
        // The island, off the middle, and a few islets.
        float ia = r.nextFloat() * 6.2832f;
        ir = Math.max(9, N * 0.042f);
        float id = shoreAt(ia) * 0.3f;
        ix = cx + (float) Math.cos(ia) * id * sx;
        iy = cy + (float) Math.sin(ia) * id * sy;
        islets = new float[0];
        int ni = 3 + r.nextInt(4);
        java.util.List<Float> il = new java.util.ArrayList<Float>();
        for (int t = 0; t < ni * 8 && il.size() < ni * 3; t++) {
            float a = r.nextFloat() * 6.2832f, f = 0.45f + r.nextFloat() * 0.45f;
            float x = cx + (float) Math.cos(a) * shoreAt(a) * f * sx, y = cy + (float) Math.sin(a) * shoreAt(a) * f * sy;
            if (World.hypot(x - ix, y - iy) < ir * 2.2f) continue;
            il.add(x);
            il.add(y);
            il.add(2.5f + r.nextFloat() * Math.max(2, N / 220f));
        }
        islets = new float[il.size()];
        for (int k = 0; k < islets.length; k++) islets[k] = il.get(k);
        // The rivers: two or three in from the hills at the map's edge, and one out, wider, the far side.
        int nr = 3 + (r.nextFloat() < 0.5f ? 1 : 0);
        riverAngle = new float[nr];
        float r0 = r.nextFloat() * 6.2832f;
        for (int k = 0; k < nr; k++) riverAngle[k] = r0 + k * 6.2832f / nr + (r.nextFloat() - 0.5f) * 0.6f;
        river = new boolean[N * N];
        for (int k = 0; k < nr; k++) {
            float a = riverAngle[k];
            float[] s = ring(a, -3);
            // (Out to the map's edge, bending as it goes.)
            float ca = (float) Math.cos(a) * sx, sa = (float) Math.sin(a) * sy, l = (float) Math.sqrt(ca * ca + sa * sa);
            ca /= l;
            sa /= l;
            float t = 99999;
            if (ca > 0.01f) t = Math.min(t, (N + 6 - s[0]) / ca);
            if (ca < -0.01f) t = Math.min(t, (-6 - s[0]) / ca);
            if (sa > 0.01f) t = Math.min(t, (N + 6 - s[1]) / sa);
            if (sa < -0.01f) t = Math.min(t, (-6 - s[1]) / sa);
            float ex = s[0] + ca * t, ey = s[1] + sa * t;
            // (Sideways along the edge a bit, so it comes in at a slant.)
            float slide = (r.nextFloat() - 0.5f) * N * 0.25f;
            if (Math.abs(ca) > Math.abs(sa)) ey = Math.max(10, Math.min(N - 10, ey + slide));
            else ex = Math.max(10, Math.min(N - 10, ex + slide));
            float[] pts = wander(s[0], s[1], ex, ey, N * 0.07f, r);
            // (A second, finer wiggle: rivers meander.)
            float mf = 0.3f + r.nextFloat() * 0.2f, mp = r.nextFloat() * 6.28f;
            for (int j = 2; j < pts.length - 2; j += 2) {
                float tx = pts[j + 2] - pts[j - 2], ty = pts[j + 3] - pts[j - 1], tl = (float) Math.sqrt(tx * tx + ty * ty) + 0.01f;
                // (Bends that come and go: tight in places, nearly straight in others.)
                float env = 0.25f + 1.5f * fbm(j * 0.05f + k * 7, 3.3f, noiseSeed + 17);
                float m = N * 0.011f * env * (float) Math.sin(j * mf + mp);
                pts[j] += -ty / tl * m;
                pts[j + 1] += tx / tl * m;
            }
            float half = k == 0 ? Math.max(3.5f, N / 170f) : Math.max(2.2f, N / 280f + r.nextFloat() * N / 600f);
            rivers.add(pts);
            riverHalf.add(half);
            stamp(pts, half, river);
        }
        // The towns round the lake, the land side of the shore road, between the rivers: the biggest first.
        int count = N >= 900 ? 6 : N >= 700 ? 5 : 4;
        float start = r.nextFloat() * 6.28f;
        for (int k = 0; k < count; k++) {
            float base = start + k * 6.2832f / count + (r.nextFloat() - 0.5f) * 0.3f;
            int w = Math.round(N * (k == 0 ? 0.32f : 0.2f + r.nextFloat() * 0.05f)), h = Math.round(N * (k == 0 ? 0.24f : 0.16f + r.nextFloat() * 0.05f));
            boolean placed = false;
            while (!placed && w >= N * 0.07f) {
                // (Nudged round the lake out of a river's way, then as close in to the shore road as it goes.)
                for (int tr = 0; tr < 9 && !placed; tr++) {
                    float a = base + ((tr + 1) / 2) * (tr % 2 == 0 ? -0.13f : 0.13f);
                    for (float out = roadOut + 4; out < N * 0.3f && !placed; out += 2) {
                        float[] p = ring(a, out + Math.max(w, h) / 2f);
                        int[] q = {Math.round(p[0] - w / 2f), Math.round(p[1] - h / 2f), Math.round(p[0] + w / 2f), Math.round(p[1] + h / 2f)};
                        if (q[0] < 6 || q[1] < 6 || q[2] > N - 6 || q[3] > N - 6) break;
                        boolean ok = fits(q);
                        for (int[] o : towns) if (ok && q[0] < o[2] + 8 && q[2] > o[0] - 8 && q[1] < o[3] + 8 && q[3] > o[1] - 8) ok = false;
                        if (ok) {
                            towns.add(q);
                            placed = true;
                        }
                    }
                }
                w = w * 7 / 8;
                h = h * 7 / 8;
            }
        }
        // The island village, last of the towns.
        int iw = Math.round(ir * 1.15f);
        int[] iq = {Math.round(ix - iw / 2f), Math.round(iy - iw / 2f), Math.round(ix + iw / 2f), Math.round(iy + iw / 2f)};
        boolean inLake = true;
        for (int y = iq[1] - 3; y <= iq[3] + 3 && inLake; y += 3)
            for (int x = iq[0] - 3; x <= iq[2] + 3; x += 3) {
                float dx = (x - cx) / sx, dy = (y - cy) / sy;
                if (Math.sqrt(dx * dx + dy * dy) > shoreAt((float) Math.atan2(dy, dx)) - 6) inLake = false;
            }
        if (inLake && iw >= 14) towns.add(iq);
        else ir = 0;
    }

    /** Marks the tiles within half of a line of points. */
    void stamp(float[] pts, float half, boolean[] mask) {
        for (int k = 0; k + 3 < pts.length; k += 2) {
            float ax = pts[k], ay = pts[k + 1], dx = pts[k + 2] - ax, dy = pts[k + 3] - ay;
            float len = (float) Math.sqrt(dx * dx + dy * dy);
            int steps = Math.max(1, (int) (len * 2));
            for (int s = 0; s <= steps; s++) {
                float px = ax + dx * s / steps, py = ay + dy * s / steps;
                // (A little wider where it meets the lake.)
                float h = half * (k < 6 ? 1.5f : 1);
                for (int y = City.fl(py - h); y <= City.fl(py + h); y++)
                    for (int x = City.fl(px - h); x <= City.fl(px + h); x++) {
                        if (!in(x, y)) continue;
                        float ox = x + 0.5f - px, oy = y + 0.5f - py;
                        if (ox * ox + oy * oy <= h * h) mask[y * N + x] = true;
                    }
            }
        }
    }

    @Override
    boolean fits(int[] q) {
        // (Clear of the lake and of the shore road round it, and of the rivers and their banks.)
        for (int y = q[1] - 2; y < q[3] + 2; y += 2)
            for (int x = q[0] - 2; x < q[2] + 2; x += 2) {
                float dx = (x - cx) / sx, dy = (y - cy) / sy;
                float d = (float) Math.sqrt(dx * dx + dy * dy);
                if (d < shoreAt((float) Math.atan2(dy, dx)) + roadOut + 3) return false;
            }
        for (int y = q[1] - 6; y < q[3] + 6; y++)
            for (int x = q[0] - 6; x < q[2] + 6; x++) if (in(x, y) && river[y * N + x]) return false;
        return true;
    }

    @Override
    void streets() {
        city.fill(0, 0, N, N, GRASS);
        deep = new boolean[N * N];
        for (int y = 0; y < N; y++)
            for (int x = 0; x < N; x++) {
                int i = y * N + x;
                if (lake(x + 0.5f, y + 0.5f) || river[i]) {
                    city.tiles[i] = WATER;
                    deep[i] = true;
                }
            }
        // Beaches here and there along the lake shore, reeds of trees along the rivers' banks.
        for (int y = 1; y < N - 1; y++)
            for (int x = 1; x < N - 1; x++) {
                int i = y * N + x;
                if (city.tiles[i] != GRASS) continue;
                boolean shore = at(x + 1, y) == WATER || at(x - 1, y) == WATER || at(x, y + 1) == WATER || at(x, y - 1) == WATER;
                if (!shore) continue;
                boolean byRiver = river[y * N + x + 1] || river[y * N + x - 1] || river[i + N] || river[i - N];
                if (byRiver) {
                    if (r.nextFloat() < 0.35f) city.tiles[i] = TREE;
                } else if (fbm(x / 18f, y / 18f, city.cfg.seed + 3) > 0.47f) {
                    city.tiles[i] = SAND;
                    if (fbm(x / 18f, y / 18f, city.cfg.seed + 3) > 0.55f) {
                        // (A wide beach.)
                        for (int k = 0; k < 4; k++) {
                            int bx = x + (k == 0 ? 1 : k == 1 ? -1 : 0), by = y + (k == 2 ? 1 : k == 3 ? -1 : 0);
                            if (at(bx, by) == GRASS) set(bx, by, SAND);
                        }
                    }
                }
            }
        buildTowns();
        // The shore road, right round (bridged over the rivers' mouths).
        int n = Math.max(64, Math.round(6.2832f * R / 4));
        float[] pts = new float[(n + 1) * 2];
        for (int k = 0; k <= n; k++) {
            float[] p = ring(k * 6.2832f / n, roadOut);
            pts[k * 2] = p[0];
            pts[k * 2 + 1] = p[1];
        }
        road(pts);
        int island = ir > 0 ? towns.size() - 1 : -1;
        // Each town down to the shore road, and out to the map's edge from the ones nearest it.
        for (int k = 0; k < towns.size(); k++) {
            if (k == island) continue;
            int[] q = towns.get(k);
            float tx = (q[0] + q[2]) / 2f, ty = (q[1] + q[3]) / 2f;
            float[] d = door(q, cx, cy);
            float[] at = ring(angleOf(d[2], d[3]), roadOut);
            road(new float[]{d[0], d[1], d[2], d[3], at[0], at[1]});
            float m = Math.min(Math.min(tx, N - tx), Math.min(ty, N - ty));
            int side = m == ty ? 0 : m == N - ty ? 1 : m == tx ? 2 : 3;
            if (k < 3 || m < N * 0.12f) toEdge(k, side, N * 0.03f);
        }
        // The causeway: from the shore road out to the island village and on over to the far shore, curving.
        if (island >= 0) {
            int[] q = towns.get(island);
            float ia = angleOf(ix, iy);
            for (int side = 0; side < 2; side++) {
                float a = side == 0 ? ia + (r.nextFloat() - 0.5f) * 0.5f : ia + 3.1416f + (r.nextFloat() - 0.5f) * 0.7f;
                // (Not out of a river's mouth.)
                for (int t = 0; t < 6; t++) {
                    boolean clear = true;
                    for (float ra : riverAngle) if (gap(a, ra) < 0.2f) clear = false;
                    if (clear) break;
                    a += 0.15f;
                }
                float[] s = ring(a, roadOut);
                float[] d = door(q, s[0], s[1]);
                float[] w = wander(d[2], d[3], s[0], s[1], (float) World.hypot(s[0] - d[2], s[1] - d[3]) * 0.12f, r);
                float[] all = new float[w.length + 2];
                all[0] = d[0];
                all[1] = d[1];
                System.arraycopy(w, 0, all, 2, w.length);
                road(all);
            }
        } else {
            float a = sx > sy ? 1.5708f : 0;
            float[] p0 = ring(a, roadOut), p1 = ring(a + 3.1416f, roadOut);
            road(wander(p0[0], p0[1], p1[0], p1[1], R * 0.25f, r));
        }
        promenades();
        piers();
        cabins();
        farms(N / 30, 50);
        roadsideHomes(11);
        woods(431, 0.55f, 0.04f);
    }

    /** A lakefront park between each town and the water: paths, lawns and trees on the lake side of the shore road. */
    void promenades() {
        for (int y = 1; y < N - 1; y++)
            for (int x = 1; x < N - 1; x++) {
                int i = y * N + x;
                if (city.tiles[i] != GRASS && city.tiles[i] != SAND || built[i]) continue;
                float dx = (x + 0.5f - cx) / sx, dy = (y + 0.5f - cy) / sy;
                float a = (float) Math.atan2(dy, dx), d = (float) Math.sqrt(dx * dx + dy * dy) - shoreAt(a);
                if (d < 0 || d > roadOut + 14) continue;
                // (Only facing a town.)
                float[] p = ring(a, roadOut + 10);
                if (townAt(p[0], p[1], 8) < 0) continue;
                if (city.tiles[i] == SAND) {
                    built[i] = true;
                    continue;
                }
                if (d < roadOut - 2) {
                    if (d < 2) city.tiles[i] = PLAZA;
                    else if (r.nextFloat() < 0.12f && clearOf(x, y)) city.tiles[i] = TREE;
                } else if (d > roadOut + 2 && r.nextFloat() < 0.1f && clearOf(x, y)) city.tiles[i] = TREE;
                built[i] = true;
            }
    }

    /** Lake cabins between the shore road and the water, along the stretches between the towns. */
    void cabins() {
        int n = Math.round(6.2832f * R / 9);
        for (int k = 0; k < n; k++) {
            float a = k * 6.2832f / n + (r.nextFloat() - 0.5f) * 0.02f;
            if (r.nextFloat() < 0.25f) continue;
            boolean nearRiver = false;
            for (float ra : riverAngle) if (gap(a, ra) < 0.12f) nearRiver = true;
            if (nearRiver) continue;
            // (On the lake side of the road if there's room, else the land side.)
            float[] p = roadOut >= 9 ? ring(a, roadOut / 2f - 0.5f) : ring(a, roadOut + 5);
            int px = Math.round(p[0]) - 2, py = Math.round(p[1]) - 2;
            if (!in(px - 1, py - 1) || !in(px + 5, py + 5)) continue;
            if (townAt(px, py, 6) >= 0) continue;
            boolean ok = true;
            for (int yy = py - 1; yy < py + 5 && ok; yy++)
                for (int xx = px - 1; xx < px + 5 && ok; xx++) {
                    byte t = at(xx, yy);
                    if (t != GRASS && t != SAND && t != TREE || built[yy * N + xx]) ok = false;
                }
            if (!ok) continue;
            for (int yy = py - 1; yy < py + 5; yy++) for (int xx = px - 1; xx < px + 5; xx++) set(xx, yy, GRASS);
            lotGen.addLot(px, py, 4, 4, HOUSE);
            mark(new int[]{px - 1, py - 1, px + 5, py + 5}, 0);
            // (A drive to the road, and a jetty out into the water.)
            int[] rd = nearestRoad(px + 2, py + 2, 10);
            if (rd != null) landGen.laneTo(px + 2, py + 2, rd[0], rd[1]);
            float[] s = ring(a, -0.5f);
            float jx = cx - s[0], jy = cy - s[1], jl = (float) Math.sqrt(jx * jx + jy * jy);
            for (int j = 0; j < 4; j++) {
                int x = Math.round(s[0] + jx / jl * j), y = Math.round(s[1] + jy / jl * j);
                if (at(x, y) == WATER) {
                    set(x, y, PIER);
                    deep[y * N + x] = false;
                }
            }
        }
    }

    /** Piers out into the lake from the shore by each town, boats tied up and out on the water. */
    void piers() {
        Random br = new Random(city.cfg.seed * 397L + 33);
        for (int[] q : towns) {
            float tx = (q[0] + q[2]) / 2f, ty = (q[1] + q[3]) / 2f;
            float a0 = (float) Math.atan2((ty - cy) / sy, (tx - cx) / sx);
            for (int k = -1; k <= 1; k++) {
                float a = a0 + k * 0.08f;
                float[] s = ring(a, -1);
                float dx = cx - s[0], dy = cy - s[1], dl = (float) Math.sqrt(dx * dx + dy * dy);
                dx /= dl;
                dy /= dl;
                int len = Math.max(6, N / 80);
                for (int j = 0; j < len; j++)
                    for (int wdt = 0; wdt < 2; wdt++) {
                        int x = Math.round(s[0] + dx * j + (Math.abs(dx) > Math.abs(dy) ? 0 : wdt)), y = Math.round(s[1] + dy * j + (Math.abs(dx) > Math.abs(dy) ? wdt : 0));
                        if (at(x, y) == WATER) {
                            set(x, y, PIER);
                            deep[y * N + x] = false;
                        }
                    }
                int bx = Math.round(s[0] + dx * len / 2f + 2), by = Math.round(s[1] + dy * len / 2f + 2);
                if (at(bx, by) == WATER && at(bx + 2, by) == WATER) city.addDecor(D_BOAT, bx * T, by * T, bx * T + 22, by * T + 8, br.nextInt(2));
            }
        }
        for (int k = 0; k < N / 25; k++) {
            int x = br.nextInt(N), y = br.nextInt(N);
            if (at(x, y) == WATER && at(x + 2, y) == WATER && !city.bridge[y * N + x]) city.addDecor(D_BOAT, x * T, y * T, x * T + 28, y * T + 10, br.nextInt(3));
        }
    }

    @Override
    boolean townStations() {
        return true;
    }

    @Override
    void finish() {
        nameCountry(new String[]{" Shore", " Point", " Woods", " Bay", " Hills"});
        // The lake's own name on the water.
        Random nr = new Random(city.cfg.seed * 401L + 31);
        String lakeName = null;
        for (District d : city.districts) {
            if (!in((int) d.x, (int) d.y) || at((int) d.x, (int) d.y) != WATER) continue;
            if (lakeName == null) d.name = lakeName = "Lake " + city.country.districtWords[nr.nextInt(city.country.districtWords.length)];
            else d.unnamed = true;
        }
    }
}
