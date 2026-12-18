package com.instantaxtion.zombiesandbox;

import java.util.Map;
import java.util.Random;

import static com.instantaxtion.zombiesandbox.City.*;

/**
 * ((2.0) Mountain Valley: a long valley between two ranges of mountains no one can cross, pine forest on their lower
 * slopes and a river down the valley floor. The town stands in the middle of it, smaller towns up and down the valley,
 * all on the one valley road that leaves the map at each end - the only ways out. A switchback lane climbs to the ski
 * lodge in a clearing high on the mountainside.
 */
final class ValleyMap extends TownsMap {
    ValleyMap(City city) {
        super(city);
    }

    /** The valley: along x (true) or y; its middle and the floor's half-width at each place along; the river's middle. */
    boolean across;
    float[] mid, floor, river;
    float riverHalf;
    int riverSide;
    int[] lodge;

    @Override
    void layout() {
        begin(6013);
        across = r.nextBoolean();
        mid = new float[N];
        floor = new float[N];
        river = new float[N];
        riverSide = r.nextBoolean() ? 1 : -1;
        float base = N * (0.47f + r.nextFloat() * 0.06f), f = (float) (Math.PI * 2 / (N * (0.9f + r.nextFloat() * 0.6f))), p = r.nextFloat() * 6.28f;
        for (int i = 0; i < N; i++) {
            mid[i] = base + N * 0.05f * (float) Math.sin(i * f + p);
            floor[i] = N * (0.24f + 0.03f * (float) Math.sin(i * f * 1.7f + p * 2)) + N * 0.012f * (fbm(i / 40f, 3, city.cfg.seed) - 0.5f);
            // (The river keeps to one side of the valley, wandering a little: the town has the rest of the floor.)
            river[i] = mid[i] + riverSide * floor[i] * (0.72f + 0.12f * (float) Math.sin(i * f * 2.3f + p * 3));
        }
        riverHalf = Math.max(2.5f, N / 300f);
        // The towns: the main one in the middle of the valley, smaller ones up and down it (on the wider side of the river).
        float[] along = {0.5f, 0.17f, 0.83f, 0.33f, 0.67f};
        int count = N >= 900 ? 5 : N >= 700 ? 4 : 3;
        for (int k = 0; k < count; k++) {
            int a = Math.round(N * along[k]);
            float lo = mid[a] - floor[a], hi = mid[a] + floor[a];
            boolean riverLow = river[a] < mid[a];
            float c0 = riverLow ? river[a] + riverHalf + 6 : lo + 6, c1 = riverLow ? hi - 6 : river[a] - riverHalf - 6;
            int len = k == 0 ? Math.round(N * 0.36f) : Math.round(N * 0.16f);
            int depth = Math.round(Math.min(c1 - c0, k == 0 ? N * 0.34f : N * 0.2f));
            // (Narrower until it fits between the river and the slopes, the way the valley wanders.)
            for (int t = 0; t < 8; t++, depth = depth * 7 / 8, len = len * 15 / 16) {
                int cc = Math.round((c0 + c1) / 2f - depth / 2f);
                int[] q = frame(a - len / 2, cc, a + len / 2, cc + depth);
                if (depth >= 20 && fits(q)) {
                    towns.add(q);
                    break;
                }
            }
            if (towns.isEmpty()) towns.add(frame(a - len / 2, Math.round(mid[a] - 20), a + len / 2, Math.round(mid[a] + 20)));
        }
    }

    int[] frame(int a0, int c0, int a1, int c1) {
        return across ? new int[]{a0, c0, a1, c1} : new int[]{c0, a0, c1, a1};
    }

    /** How far (tiles) x, y is up the mountainside from the valley floor's edge: below zero on the floor. */
    float up(int x, int y) {
        int a = across ? x : y, c = across ? y : x;
        if (a < 0 || a >= N) return 0;
        return Math.abs(c + 0.5f - mid[a]) - floor[a];
    }

    boolean inRiver(int x, int y) {
        int a = across ? x : y, c = across ? y : x;
        if (a < 0 || a >= N) return false;
        return Math.abs(c + 0.5f - river[a]) < riverHalf;
    }

    @Override
    boolean fits(int[] q) {
        for (int y = q[1] - 3; y < q[3] + 3; y += 2)
            for (int x = q[0] - 3; x < q[2] + 3; x += 2) if (up(x, y) > -4 || inRiver(x, y)) return false;
        return true;
    }

    @Override
    boolean avoids(float[] pts) {
        for (int k = 0; k < pts.length; k += 2) if (up((int) pts[k], (int) pts[k + 1]) > -2) return false;
        return true;
    }

    @Override
    void streets() {
        city.fill(0, 0, N, N, GRASS);
        deep = new boolean[N * N];
        long seed = city.cfg.seed * 71L + 13;
        float forest = Math.max(14, N * 0.06f);
        for (int y = 0; y < N; y++)
            for (int x = 0; x < N; x++) {
                int i = y * N + x;
                float u = up(x, y) + 10 * (fbm(x / 22f, y / 22f, seed) - 0.5f);
                if (u > forest) city.tiles[i] = ROCK;
                else if (u > 0) city.tiles[i] = r.nextFloat() < 0.75f ? TREE : GRASS;
                if (inRiver(x, y)) {
                    city.tiles[i] = WATER;
                    deep[i] = true;
                }
            }
        // Snow-capped: the high rock (see finish) is rock all the same - nobody climbs it.
        buildTowns();
        // The valley road: from one end of the map through each town in turn to the other end.
        java.util.List<Integer> order = new java.util.ArrayList<Integer>();
        for (int k = 0; k < towns.size(); k++) order.add(k);
        java.util.Collections.sort(order, new java.util.Comparator<Integer>() {
            @Override
            public int compare(Integer a, Integer b) {
                int[] qa = towns.get(a), qb = towns.get(b);
                return Float.compare(across ? qa[0] : qa[1], across ? qb[0] : qb[1]);
            }
        });
        toEdge(order.get(0), across ? 2 : 0, N * 0.02f);
        toEdge(order.get(order.size() - 1), across ? 3 : 1, N * 0.02f);
        for (int k = 0; k + 1 < order.size(); k++) link(order.get(k), order.get(k + 1), N * 0.02f, true);
        // A back road on the far side of the river between the main town and its neighbours.
        if (order.size() >= 3) link(order.get(0), order.get(order.size() - 1), N * 0.03f, false);
        skiLodge();
        farms(N / 40, 40);
        roadsideHomes(16);
        // The valley floor's own woods: light.
        woods(419, 0.35f, 0.02f);
    }

    /** A clearing high on the mountainside above the main town, and a switchback lane up to it. */
    void skiLodge() {
        int[] t = towns.get(0);
        int a = across ? (t[0] + t[2]) / 2 : (t[1] + t[3]) / 2;
        boolean high = r.nextBoolean();
        float edgeC = high ? mid[a] + floor[a] : mid[a] - floor[a];
        int c = Math.round(edgeC + (high ? 1 : -1) * Math.max(16, N * 0.05f));
        int L = 24, S = 16;
        int[] q = frame(a - L / 2, high ? c : c - S, a + L / 2, high ? c + S : c);
        if (q[0] < 4 || q[1] < 4 || q[2] > N - 4 || q[3] > N - 4) return;
        for (int y = q[1] - 2; y < q[3] + 2; y++) for (int x = q[0] - 2; x < q[2] + 2; x++) set(x, y, GRASS);
        for (int y = q[1]; y < q[3]; y++) for (int x = q[0]; x < q[2]; x++) set(x, y, SIDEWALK);
        lodge = q;
        mark(q, 2);
        // The lane: zig-zagging down to the valley road.
        int lx = across ? a : (high ? q[0] - 1 : q[2]), ly = across ? (high ? q[1] - 1 : q[3]) : a;
        int[] rd = nearestRoad(across ? a : Math.round(mid[a]), across ? Math.round(mid[a]) : a, N / 3);
        if (rd == null) return;
        int zig = 0;
        int x = lx, y = ly;
        for (int leg = 0; leg < 12; leg++) {
            int dc = across ? rd[1] - y : rd[0] - x;
            if (Math.abs(dc) < 8 || up(x, y) < -2) break;
            int step = Math.min(Math.abs(dc), 10) * Integer.signum(dc);
            int side = (zig++ % 2 == 0 ? 1 : -1) * 8;
            int nx = across ? x + side : x + step, ny = across ? y + step : y + side;
            carveLane(x, y, nx, ny);
            x = nx;
            y = ny;
        }
        landGen.laneTo(x, y, rd[0], rd[1]);
    }

    /** A straight dirt lane through anything but water (the forest and rock cleared for it). */
    void carveLane(int x0, int y0, int x1, int y1) {
        int n = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        for (int s = 0; s <= n; s++) {
            int x = x0 + Math.round((x1 - x0) * s / (float) Math.max(1, n)), y = y0 + Math.round((y1 - y0) * s / (float) Math.max(1, n));
            for (int d = 0; d < 2; d++) {
                int px = x + (Math.abs(x1 - x0) >= Math.abs(y1 - y0) ? 0 : d), py = y + (Math.abs(x1 - x0) >= Math.abs(y1 - y0) ? d : 0);
                if (!in(px, py) || at(px, py) == WATER) continue;
                if (at(px, py) == ROCK || at(px, py) == TREE || at(px, py) == GRASS) set(px, py, DIRT);
                built[py * N + px] = true;
            }
        }
    }

    @Override
    void places(boolean[] used) {
        if (lodge == null) return;
        if (gen.lmRnd == null) {
            gen.lmRnd = new Random(city.cfg.seed * 7919L + 36);
            gen.lmCount = new int[Landmarks.all().size()];
        }
        int[] in = {lodge[0] + 1, lodge[1] + 1, lodge[2] - 1, lodge[3] - 1};
        if (gen.placeParcel(in, "Grand Hotel"))
            for (Map.Entry<int[], String> e : city.lotNames.entrySet()) {
                int[] l = e.getKey();
                if (l[0] >= lodge[0] && l[1] >= lodge[1] && l[0] < lodge[2] && l[1] < lodge[3]) e.setValue("Ski Lodge");
            }
    }

    @Override
    void finish() {
        nameCountry(new String[]{" Peak", " Ridge", " Pass", " Pines", " Falls"});
        if (city.treeKind != null)
            for (int i = 0; i < N * N; i++) if (city.tiles[i] == TREE && r.nextFloat() < 0.8f) city.setTreeKind(i, Country.TK_PINE);
    }

    /** (The valley's towns fill the floor between the river and the slopes: only their ends are ragged.) */
    @Override
    float ragged() {
        return 0.45f;
    }
}
