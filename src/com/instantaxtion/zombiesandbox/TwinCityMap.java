package com.instantaxtion.zombiesandbox;

import java.util.Random;

import static com.instantaxtion.zombiesandbox.City.*;

/**
 * ((2.0) Twin Cities: a broad river winds right across the map, and a city faces another across it, each with its
 * own downtown and police. Only a handful of long bridges join them: the choke points. A riverside park runs along
 * each bank; out past the cities, a town or two in the country and the highways out of the map.
 */
final class TwinCityMap extends TownsMap {
    TwinCityMap(City city) {
        super(city);
    }

    /** The river: across (true: from left to right, the cities above and below it) or down; its middle and half-width at each place along. */
    boolean across;
    float[] mid;
    float half;

    @Override
    void layout() {
        begin(6011);
        across = r.nextBoolean();
        mid = new float[N];
        half = Math.max(9, N * (0.035f + r.nextFloat() * 0.01f));
        float base = N * (0.47f + r.nextFloat() * 0.06f), A = N * 0.018f, f = (float) (Math.PI * 2 / (N * (0.7f + r.nextFloat() * 0.5f))), p = r.nextFloat() * 6.28f;
        for (int i = 0; i < N; i++) mid[i] = base + A * (float) Math.sin(i * f + p) + N * 0.006f * (float) Math.sin(i * 0.02f + p * 2);
        // The cities: each between its bank (with room for the park) and the country, most of the length of the river.
        float lo = Float.MAX_VALUE, hi = 0;
        for (int i = 0; i < N; i++) {
            lo = Math.min(lo, mid[i] - half);
            hi = Math.max(hi, mid[i] + half);
        }
        int park = Math.max(5, N / 90), edge = Math.max(16, N / 14);
        int a0 = edge, a1 = N - edge;
        int[] near = frame(a0, edge + Math.round(N * 0.02f), a1, Math.round(lo) - park);
        int[] far = frame(a0 + Math.round(N * 0.04f * r.nextFloat()), Math.round(hi) + park, a1 - Math.round(N * 0.04f * r.nextFloat()), N - edge - Math.round(N * 0.02f));
        // (The bigger city first: its downtown is the map's.)
        if (r.nextBoolean()) {
            towns.add(near);
            towns.add(far);
        } else {
            towns.add(far);
            towns.add(near);
        }
    }

    /** A rectangle with a along the river and c across it, as tiles {x0, y0, x1, y1}. */
    int[] frame(int a0, int c0, int a1, int c1) {
        return across ? new int[]{a0, c0, a1, c1} : new int[]{c0, a0, c1, a1};
    }

    boolean wet(int x, int y) {
        int a = across ? x : y, c = across ? y : x;
        if (a < 0 || a >= N) return false;
        return Math.abs(c + 0.5f - mid[a]) < half;
    }

    @Override
    void streets() {
        city.fill(0, 0, N, N, GRASS);
        deep = new boolean[N * N];
        for (int y = 0; y < N; y++)
            for (int x = 0; x < N; x++)
                if (wet(x, y)) {
                    city.tiles[y * N + x] = WATER;
                    deep[y * N + x] = true;
                }
        // Sandy shallows and the odd rock along the banks.
        for (int y = 0; y < N; y++)
            for (int x = 0; x < N; x++) {
                if (city.tiles[y * N + x] != GRASS) continue;
                if ((wet(x + 1, y) || wet(x - 1, y) || wet(x, y + 1) || wet(x, y - 1)) && r.nextFloat() < 0.5f) city.tiles[y * N + x] = SAND;
            }
        buildTowns();
        bridges();
        // A town or two out in the country, and roads out of the map from each city and along the river.
        for (int k = 0; k < 2 + r.nextInt(2); k++) {
            int w = Math.round(N * (0.07f + r.nextFloat() * 0.03f)), h = Math.round(N * (0.06f + r.nextFloat() * 0.03f));
            int[] t = findTown(w, h, N / 40, N / 30, -1, -1, 0);
            if (t == null) break;
            towns.add(t);
            townPatch(t[0], t[1], t[2], t[3]);
            mark(t, 0);
            organic(t);
            link(towns.size() - 1, nearestCity(t), N * 0.04f, true);
        }
        for (int c = 0; c < 2; c++) {
            int[] q = towns.get(c);
            boolean nearSide = (across ? q[1] : q[0]) < N / 2;
            toEdge(c, across ? (nearSide ? 0 : 1) : (nearSide ? 2 : 3), N * 0.04f);
            toEdge(c, across ? 2 : 0, N * 0.03f);
            toEdge(c, across ? 3 : 1, N * 0.03f);
        }
        riverPark();
        farms(N / 30, 50);
        roadsideHomes(18);
        woods(377, 0.45f, 0.02f);
        // Boats on the river.
        Random br = new Random(city.cfg.seed * 389L + 31);
        for (int k = 0; k < N / 20; k++) {
            int bx = br.nextInt(N), by = br.nextInt(N);
            if (at(bx, by) == WATER && at(bx + 2, by) == WATER && !city.bridge[by * N + bx]) city.addDecor(D_BOAT, bx * T, by * T, bx * T + 26, by * T + 9, br.nextInt(3));
        }
    }

    int nearestCity(int[] t) {
        float best = Float.MAX_VALUE;
        int k = 0;
        for (int c = 0; c < 2; c++) {
            int[] q = towns.get(c);
            float d = (float) Math.hypot((q[0] + q[2] - t[0] - t[2]) / 2f, (q[1] + q[3] - t[1] - t[3]) / 2f);
            if (d < best) {
                best = d;
                k = c;
            }
        }
        return k;
    }

    /** Three to five long bridges, straight across from one city's riverside street to the other's, spread along the river. */
    void bridges() {
        int[] a = towns.get(0), b = towns.get(1);
        int s0 = Math.max(across ? a[0] : a[1], across ? b[0] : b[1]) + 8, s1 = Math.min(across ? a[2] : a[3], across ? b[2] : b[3]) - 8;
        int n = 3 + r.nextInt(3);
        java.util.ArrayList<Integer> laid = new java.util.ArrayList<Integer>();
        for (int k = 0; k < n; k++) {
            float at = s0 + (s1 - s0) * (k + 0.5f + (r.nextFloat() - 0.5f) * 0.4f) / n;
            // ((2.0) Straight across from a street on one bank to a street on the other, carried on over the riverside
            // park to meet them: it used to run between the cities' edges, and its ends stopped in the grass beside
            // the streets, a lane wide, joined on only by a dirt track. Moved along the river a little to where a
            // street comes down to the water on both sides.)
            int best = -1, bl = 0, bh = 0, bcl = 0, bch = 0;
            float bs = Float.MAX_VALUE;
            for (int off = 0; off <= 16; off++)
                for (int sg = -1; sg <= 1; sg += 2) {
                    int c = Math.round(at) + off * sg;
                    if (c < 12 || c >= N - 12) continue;
                    boolean near = false;
                    for (int q : laid) if (Math.abs(q - c) < 10) near = true;
                    if (near) continue;
                    // (On each bank, the street straight on, or one a little to the side, the road angling over to it.)
                    int l = -1, h = -1, cl = c, ch = c;
                    float ls = Float.MAX_VALUE, hs = Float.MAX_VALUE;
                    for (int j = -10; j <= 10; j++) {
                        int cc = c + j;
                        int f = landfall(cc, mid[cc] - half, -1);
                        if (f >= 0 && mid[c] - half - f >= Math.abs(j) * 0.8f) {
                            float sc = (mid[c] - half - f) + Math.abs(j) * 1.5f;
                            if (sc < ls) {
                                ls = sc;
                                l = f;
                                cl = cc;
                            }
                        }
                        f = landfall(cc, mid[cc] + half, 1);
                        if (f >= 0 && f - mid[c] - half >= Math.abs(j) * 0.8f) {
                            float sc = (f - mid[c] - half) + Math.abs(j) * 1.5f;
                            if (sc < hs) {
                                hs = sc;
                                h = f;
                                ch = cc;
                            }
                        }
                    }
                    if (l < 0 || h < 0) continue;
                    float sc = ls + hs + off * 0.6f;
                    if (sc < bs) {
                        bs = sc;
                        best = c;
                        bl = l;
                        bh = h;
                        bcl = cl;
                        bch = ch;
                    }
                }
            float[] pts;
            if (best >= 0) {
                laid.add(best);
                // Straight over the water, from just up the bank on one side to just up it on the other.
                float e0 = Math.min(mid[best] - half - 1.5f, bl + 0.5f), e1 = Math.max(mid[best] + half + 1.5f, bh + 0.5f);
                float[] cs = {bl + 0.5f, e0, e1, bh + 0.5f}, as = {bcl + 0.5f, best + 0.5f, best + 0.5f, bch + 0.5f};
                pts = new float[8];
                for (int q = 0; q < 4; q++) {
                    pts[q * 2] = across ? as[q] : cs[q];
                    pts[q * 2 + 1] = across ? cs[q] : as[q];
                }
            } else {
                // From the riverside street of the near city to that of the far one (each is the ring's inner row).
                int[] lo = (across ? a[1] : a[0]) < (across ? b[1] : b[0]) ? a : b, hi = lo == a ? b : a;
                float c0 = (across ? lo[3] : lo[2]) - 1.5f, c1 = (across ? hi[1] : hi[0]) + 1.5f;
                pts = across ? new float[]{at, c0, at, c1} : new float[]{c0, at, c1, at};
            }
            road(pts);
        }
        if (city.bridgeKind != null) {
            byte[] kinds = {BK_STEEL, BK_STONE, BK_CONCRETE};
            // (Each bridge its own kind: by where it is along the river.)
            for (int i = 0; i < N * N; i++)
                if (city.bridge[i]) city.bridgeKind[i] = kinds[((across ? i % N : i / N) / Math.max(1, N / 7)) % kinds.length];
        }
    }

    /**
     * ((2.0) Going out from the water at a along the river (dir -1 or 1 across it, from c = bank): where the first street
     * is, or -1 if a building, a yard or a fence comes first, or no street within 45 tiles.
     */
    int landfall(int a, float bank, int dir) {
        int c = Math.round(bank);
        for (int k = 0; k < 45; k++, c += dir) {
            int x = across ? a : c, y = across ? c : a;
            if (x < 0 || y < 0 || x >= N || y >= N) return -1;
            byte t = city.tiles[y * N + x];
            if (t == ROAD && (city.bridge == null || !city.bridge[y * N + x]) && !wet(x, y)) return c;
            if (t == BUILDING || t == LOT || t == FENCE || t == BASE || t == RAIL || t == PIER || t == STATUE) return -1;
        }
        return -1;
    }

    /** Along each bank between the city and the water: grass and trees, a riverside path of plaza here and there. */
    void riverPark() {
        for (int y = 0; y < N; y++)
            for (int x = 0; x < N; x++) {
                int i = y * N + x;
                if (city.tiles[i] != GRASS || built[i]) continue;
                int a = across ? x : y, c = across ? y : x;
                float d = Math.abs(c + 0.5f - mid[a]) - half;
                if (d > 0 && d < Math.max(5, N / 90) && townNear(x, y)) {
                    if (d < 2 && r.nextFloat() < 0.9f) city.tiles[i] = PLAZA;
                    else if (r.nextFloat() < 0.18f && clearOf(x, y)) city.tiles[i] = TREE;
                    built[i] = true;
                }
            }
    }

    boolean townNear(int x, int y) {
        int a = across ? x : y;
        for (int c = 0; c < 2; c++) {
            int[] q = towns.get(c);
            if (a >= (across ? q[0] : q[1]) && a < (across ? q[2] : q[3])) return true;
        }
        return false;
    }

    @Override
    boolean fits(int[] q) {
        for (int y = q[1] - 4; y < q[3] + 4; y++)
            for (int x = q[0] - 4; x < q[2] + 4; x++) if (wet(x, y)) return false;
        return true;
    }

    @Override
    int districtType(int k, float x, float y, int was) {
        int t = townAt(x, y, 0);
        // (Both cities have a downtown of their own.)
        if (k == 1) return DT_DOWNTOWN;
        if (t == 1 && k < 6 && was != DT_DOWNTOWN && new Random(city.cfg.seed * 13L + k).nextFloat() < 0.3f) return DT_DOWNTOWN;
        return super.districtType(k, x, y, was);
    }

    @Override
    float[] districtSpot(int k, float x, float y, Random rr) {
        // (The second district is the second city's downtown.)
        if (k == 1) {
            int[] q = towns.get(1);
            return new float[]{(q[0] + q[2]) / 2f, (q[1] + q[3]) / 2f};
        }
        return super.districtSpot(k, x, y, rr);
    }

    @Override
    boolean townStations() {
        return true;
    }

    @Override
    void finish() {
        nameCountry(new String[]{" Fields", " Bend", " Bottoms", " Woods"});
    }
}
