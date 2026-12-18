package com.instantaxtion.zombiesandbox;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static com.instantaxtion.zombiesandbox.City.*;

/**
 * ((2.0) The maps of separate towns out in open country, joined by long roads: County Roads, Twin Cities, Mountain
 * Valley and Lake Country. What they share: towns laid out as patches of streets (the first the biggest), roads that
 * wind from one to the next (a bridge where one crosses water), roads out to the map's edges, farms down their lanes,
 * woods, and the districts put into the towns.
 */
abstract class TownsMap extends WaterMap {
    TownsMap(City city) {
        super(city);
    }

    int N;
    Random r;
    /** The towns {x0, y0, x1, y1} (tiles), the biggest first. */
    final List<int[]> towns = new ArrayList<int[]>();
    /** Ground taken (towns, farms, the map's own places): the woods and farms keep off it. */
    boolean[] built;
    /** Water a road crosses on a bridge (null: none on this map). */
    boolean[] deep;
    /** The roads between towns {a, b}, for the map's own uses. */
    final List<int[]> links = new ArrayList<int[]>();

    void begin(long salt) {
        N = city.w;
        r = new Random(city.cfg.seed * salt + 29);
    }

    /** Whether a town may stand on q {x0, y0, x1, y1} (the map's own ground: not in the lake, not on the mountain). */
    boolean fits(int[] q) {
        return true;
    }

    /**
     * A town w by h somewhere it fits, gap tiles clear of every other one and margin in from the edges; null if there's
     * no room left. Near (nx, ny) if that's given (>= 0), within spread tiles of it.
     */
    int[] findTown(int w, int h, int margin, int gap, float nx, float ny, float spread) {
        for (int t = 0; t < 400; t++) {
            int x0, y0;
            if (nx >= 0) {
                x0 = Math.round(nx - w / 2f + (r.nextFloat() * 2 - 1) * spread);
                y0 = Math.round(ny - h / 2f + (r.nextFloat() * 2 - 1) * spread);
            } else {
                x0 = margin + r.nextInt(Math.max(1, N - 2 * margin - w));
                y0 = margin + r.nextInt(Math.max(1, N - 2 * margin - h));
            }
            if (x0 < margin || y0 < margin || x0 + w > N - margin || y0 + h > N - margin) continue;
            int[] q = {x0, y0, x0 + w, y0 + h};
            boolean ok = fits(q);
            for (int[] o : towns)
                if (ok && q[0] < o[2] + gap && q[2] > o[0] - gap && q[1] < o[3] + gap && q[3] > o[1] - gap) ok = false;
            if (ok) return q;
        }
        return null;
    }

    /** Lays out every town's streets. */
    void buildTowns() {
        if (built == null) built = new boolean[N * N];
        // ((2.0) Country towns grew a street at a time: streets jog at the junctions, more estates of crescents and closes.)
        gen.townJog = 0.4f;
        gen.estateBoost = 0.25f;
        for (int[] q : towns) {
            int D = band(q);
            if (D > 0) {
                // ((2.0) The town's own grid in the middle, its suburbs round it.)
                int[] core = {q[0] + D, q[1] + D, q[2] - D, q[3] - D};
                townPatch(core[0], core[1], core[2], core[3]);
                mark(q, 0);
                estates(q, core);
                banded.add(q);
            } else {
                townPatch(q[0], q[1], q[2], q[3]);
                mark(q, 0);
                organic(q);
            }
            city.settlements.add(new float[]{(q[0] + q[2]) / 2f * T, (q[1] + q[3]) / 2f * T});
        }
    }

    /** How ragged the towns' edges are, 0 to 1. */
    float ragged() {
        return 1;
    }

    void organic(int[] q) {
        organic(q, -1);
    }

    /**
     * ((2.0) No town is a rectangle: the blocks out past a rounded, uneven edge are left as fields, and the streets
     * that only served them go too. The middle of each side stays, so the roads in still meet a street.
     */
    void organic(int[] q, int from) {
        int w = q[2] - q[0], h = q[3] - q[1];
        if (w < 40 || h < 40) return;
        float cx = (q[0] + q[2]) / 2f, cy = (q[1] + q[3]) / 2f, hw = w / 2f, hh = h / 2f;
        long seed = city.cfg.seed * 919L + q[0] * 31L + q[1];
        float power = 2f + r.nextFloat() * 0.8f;
        boolean[] gone = new boolean[w * h];
        int removed = 0;
        for (int k = city.blocks.size() - 1; k >= 0; k--) {
            int[] b = city.blocks.get(k);
            float bx = (b[0] + b[2]) / 2f, by = (b[1] + b[3]) / 2f;
            if (bx < q[0] || bx >= q[2] || by < q[1] || by >= q[3]) continue;
            if (from >= 0 && k < from) continue;
            float u = (bx - cx) / hw, v = (by - cy) / hh;
            float a = (float) Math.atan2(v, u);
            float d = (float) Math.pow(Math.pow(Math.abs(u), power) + Math.pow(Math.abs(v), power), 1 / power);
            float lim = 0.97f + 0.24f * (fbm((float) Math.cos(a) * 1.4f + 5, (float) Math.sin(a) * 1.4f + 5, seed) - 0.5f) * 2;
            if (d < lim + (1 - ragged()) * 0.35f) continue;
            city.blocks.remove(k);
            removed++;
            for (int y = b[1]; y < b[3]; y++)
                for (int x = b[0]; x < b[2]; x++)
                    if (x >= q[0] && y >= q[1] && x < q[2] && y < q[3]) {
                        gone[(y - q[1]) * w + (x - q[0])] = true;
                        set(x, y, GRASS);
                        // (Open country again: farms, homes and woods can have it.)
                        if (built != null) built[y * N + x] = false;
                    }
        }
        if (removed == 0) return;
        // The streets left serving nothing: any road with no town ground (kept block, lots, yards) close by.
        int[] sum = new int[(w + 1) * (h + 1)];
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                byte t = at(q[0] + x, q[1] + y);
                int g = !gone[y * w + x] && t != ROAD && t != GRASS && t != TREE && t != WATER ? 1 : 0;
                sum[(y + 1) * (w + 1) + x + 1] = g + sum[y * (w + 1) + x + 1] + sum[(y + 1) * (w + 1) + x] - sum[y * (w + 1) + x];
            }
        int R = 4;
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                int gx = q[0] + x, gy = q[1] + y;
                if (at(gx, gy) != ROAD) continue;
                int x0 = Math.max(0, x - R), y0 = Math.max(0, y - R), x1 = Math.min(w, x + R + 1), y1 = Math.min(h, y + R + 1);
                int n = sum[y1 * (w + 1) + x1] - sum[y0 * (w + 1) + x1] - sum[y1 * (w + 1) + x0] + sum[y0 * (w + 1) + x0];
                if (n == 0) {
                    set(gx, gy, GRASS);
                    int i = gy * city.w + gx;
                    if (built != null) built[i] = false;
                    city.roadDir[i] = 0;
                    city.mainRoad[i] = false;
                    if (city.boulevard != null) city.boulevard[i] = false;
                }
            }
        for (int i = city.streets.size() - 1; i >= 0; i--) {
            City.Street st = city.streets.get(i);
            if (st.x1 <= q[0] || st.x0 >= q[2] || st.y1 <= q[1] || st.y0 >= q[3]) continue;
            boolean any = false;
            for (int y = st.y0; y < st.y1 && !any; y++)
                for (int x = st.x0; x < st.x1 && !any; x++) if (at(x, y) == ROAD) any = true;
            if (!any) city.streets.remove(i);
        }
    }

    /** The towns laid out with suburbs round them. */
    final List<int[]> banded = new ArrayList<int[]>();

    /** How deep the band of suburbs round town q is (0: too small a town for any). */
    int band(int[] q) {
        int m = Math.min(q[2] - q[0], q[3] - q[1]);
        int D = Math.max(40, Math.min(56, Math.round(m * 0.2f)));
        return m - 2 * D >= 60 ? D : 0;
    }

    boolean isBanded(int[] q) {
        for (int[] b : banded) if (b == q) return true;
        return false;
    }

    /**
     * ((2.0) The suburbs: the band between the town's grid and its edge cut into estates (crescents, closes, homes
     * round a green, winding lanes, terraces), side streets between them, a street straight out through the middle of
     * each side for the roads in. Some of the outer estates were never built: fields.
     */
    void estates(int[] q, int[] c) {
        for (int side = 0; side < 4; side++) {
            boolean across = side < 2;
            // The band's run along the side, and its depth.
            int a0 = across ? q[0] : c[1], a1 = across ? q[2] : c[3];
            int d0 = side == 0 ? q[1] : side == 1 ? c[3] : side == 2 ? q[0] : c[2];
            int d1 = side == 0 ? c[1] : side == 1 ? q[3] : side == 2 ? c[0] : q[2];
            int span = a1 - a0, m = Math.max(2, 2 * Math.round(span / 2f / 57f));
            int pw = (span - 5 * (m - 1)) / m;
            while (pw < 38 && m > 2) {
                m -= 2;
                pw = (span - 5 * (m - 1)) / m;
            }
            if (pw < 30) continue;
            int off = (span - m * pw - 5 * (m - 1)) / 2;
            boolean[] keep = new boolean[m];
            for (int j = 0; j < m; j++) {
                int p0 = a0 + off + j * (pw + 5), p1 = p0 + pw;
                int x0 = across ? p0 : d0, x1 = across ? p1 : d1, y0 = across ? d0 : p0, y1 = across ? d1 : p1;
                boolean corner = across && (j == 0 || j == m - 1);
                keep[j] = all(x0, y0, x1 - x0, y1 - y0, GRASS, TREE, SAND) && r.nextFloat() >= (corner ? 0.4f : 0.1f);
            }
            // The side streets (the middle one always: the road in), out from the town's grid to the edge.
            for (int j = 0; j + 1 < m; j++) {
                int p0 = a0 + off + (j + 1) * (pw + 5) - 5, p1 = p0 + 5;
                if (j != m / 2 - 1) {
                    // (Between two estates a strip of green with a row of trees down it, not a street to nowhere.)
                    if (!(keep[j] || keep[j + 1])) continue;
                    for (int t = d0 + 1; t < d1 - 1; t += 3) {
                        int x = across ? p0 + 2 : t, y = across ? t : p0 + 2;
                        if (at(x, y) == GRASS) set(x, y, TREE);
                    }
                    continue;
                }
                if (across) {
                    if (!all(p0, d0, 5, d1 - d0, GRASS, TREE, SAND, ROAD)) continue;
                    gen.carve(new Street(p0, d0, p1, d1, true, true));
                } else {
                    if (!all(d0, p0, d1 - d0, 5, GRASS, TREE, SAND, ROAD)) continue;
                    gen.carve(new Street(d0, p0, d1, p1, false, true));
                }
            }
            for (int j = 0; j < m; j++) {
                int p0 = a0 + off + j * (pw + 5), p1 = p0 + pw;
                int x0 = across ? p0 : d0, x1 = across ? p1 : d1, y0 = across ? d0 : p0, y1 = across ? d1 : p1;
                if (!keep[j]) {
                    for (int y = y0; y < y1; y++) for (int x = x0; x < x1; x++) if (in(x, y)) built[y * N + x] = false;
                    continue;
                }
                city.fill(x0, y0, x1 - x0, y1 - y0, SIDEWALK);
                boolean made = false;
                for (int t = 0; t < 6 && !made; t++) made = landGen.neighbourhood(x0, y0, x1, y1, 0.6f);
                if (!made) {
                    // (No estate would go here: it stays a field.)
                    city.fill(x0, y0, x1 - x0, y1 - y0, GRASS);
                    for (int y = y0; y < y1; y++) for (int x = x0; x < x1; x++) if (in(x, y)) built[y * N + x] = false;
                }
            }
        }
        // (The fields at the ends of each side, past the last estate.)
        for (int y = q[1]; y < q[3]; y++)
            for (int x = q[0]; x < q[2]; x++)
                if (in(x, y) && city.tiles[y * N + x] == GRASS) built[y * N + x] = false;
    }

    void mark(int[] q, int pad) {
        for (int y = q[1] - pad; y < q[3] + pad; y++)
            for (int x = q[0] - pad; x < q[2] + pad; x++) if (in(x, y)) built[y * N + x] = true;
    }

    int townAt(float x, float y, int pad) {
        for (int k = 0; k < towns.size(); k++) {
            int[] q = towns.get(k);
            if (x >= q[0] - pad && y >= q[1] - pad && x < q[2] + pad && y < q[3] + pad) return k;
        }
        return -1;
    }

    /**
     * Where a road leaves town q towards (tx, ty): {inside x, y on the ring street, outside x, y a few tiles out}, from
     * the side that faces it, somewhere along the middle of that side.
     */
    float[] door(int[] q, float tx, float ty) {
        float cx = (q[0] + q[2]) / 2f, cy = (q[1] + q[3]) / 2f;
        float dx = tx - cx, dy = ty - cy;
        float hw = (q[2] - q[0]) / 2f, hh = (q[3] - q[1]) / 2f;
        boolean horiz = Math.abs(dx) / Math.max(1, hw) > Math.abs(dy) / Math.max(1, hh);
        // (Into a town with suburbs down the street through the middle of the side.)
        float along = isBanded(q) ? 0.5f : 0.5f + (r.nextFloat() - 0.5f) * 0.4f;
        if (horiz) {
            float y = q[1] + 4 + (q[3] - q[1] - 8) * along;
            float xi = dx > 0 ? q[2] - 1.5f : q[0] + 1.5f, xo = dx > 0 ? q[2] + 6 : q[0] - 6;
            // ((2.0) In over the fields to the first street, where the edge of town is ragged.)
            for (int s = 0; s < (q[2] - q[0]) / 2 && at(City.fl(xi), City.fl(y)) != ROAD; s++) xi += dx > 0 ? -1 : 1;
            return new float[]{xi, y, xo, y};
        }
        float x = q[0] + 4 + (q[2] - q[0] - 8) * along;
        float yi = dy > 0 ? q[3] - 1.5f : q[1] + 1.5f, yo = dy > 0 ? q[3] + 6 : q[1] - 6;
        for (int s = 0; s < (q[3] - q[1]) / 2 && at(City.fl(x), City.fl(yi)) != ROAD; s++) yi += dy > 0 ? -1 : 1;
        return new float[]{x, yi, x, yo};
    }

    /** A winding road between towns a and b, clear of the others; false if none could be found clear. */
    boolean link(int a, int b, float wob, boolean force) {
        int[] qa = towns.get(a), qb = towns.get(b);
        float[] da = door(qa, (qb[0] + qb[2]) / 2f, (qb[1] + qb[3]) / 2f), db = door(qb, (qa[0] + qa[2]) / 2f, (qa[1] + qa[3]) / 2f);
        float[] best = null;
        for (int t = 0; t < 8 && best == null; t++) {
            float[] mid = wander(da[2], da[3], db[2], db[3], wob * (1 - t / 10f), r);
            if (clearOfTowns(mid, a, b) && avoids(mid)) best = mid;
        }
        if (best == null) {
            if (!force) return false;
            best = wander(da[2], da[3], db[2], db[3], 0, r);
        }
        road(join(new float[]{da[0], da[1]}, best, new float[]{db[0], db[1]}));
        links.add(new int[]{a, b});
        return true;
    }

    /** Whether a road along pts keeps clear of the map's own no-go ground (the mountain, say). */
    boolean avoids(float[] pts) {
        return true;
    }

    boolean clearOfTowns(float[] pts, int a, int b) {
        for (int k = 0; k < pts.length; k += 2) {
            int t = townAt(pts[k], pts[k + 1], 4);
            if (t >= 0 && t != a && t != b) return false;
        }
        return true;
    }

    static float[] join(float[]... parts) {
        int n = 0;
        for (float[] p : parts) n += p.length;
        float[] out = new float[n];
        int at = 0;
        for (float[] p : parts) {
            System.arraycopy(p, 0, out, at, p.length);
            at += p.length;
        }
        return out;
    }

    /** A road along pts: a bridge where it's over the water in deep. */
    void road(float[] pts) {
        causeway(pts, 0, deep);
    }

    /**
     * The roads between the towns: each joined to the nearest already joined (a tree of them, the short way), then a
     * few more between neighbours, so a town isn't only reached one way.
     */
    void network(float wob, float extra) {
        int n = towns.size();
        boolean[] in = new boolean[n];
        in[0] = true;
        for (int done = 1; done < n; done++) {
            int bi = -1, bj = -1;
            float bd = Float.MAX_VALUE;
            for (int i = 0; i < n; i++) {
                if (!in[i]) continue;
                for (int j = 0; j < n; j++) {
                    if (in[j]) continue;
                    float d = dist(i, j);
                    if (d < bd) {
                        bd = d;
                        bi = i;
                        bj = j;
                    }
                }
            }
            if (bj < 0) break;
            in[bj] = true;
            link(bi, bj, wob, true);
        }
        // (And a few more: a town and its second nearest, if that isn't far.)
        for (int i = 0; i < n; i++) {
            if (r.nextFloat() > extra) continue;
            int best = -1;
            float bd = Float.MAX_VALUE;
            for (int j = 0; j < n; j++) {
                if (j == i || linked(i, j)) continue;
                float d = dist(i, j);
                if (d < bd) {
                    bd = d;
                    best = j;
                }
            }
            if (best >= 0 && bd < N * 0.45f) link(i, best, wob, false);
        }
    }

    boolean linked(int i, int j) {
        for (int[] l : links) if ((l[0] == i && l[1] == j) || (l[0] == j && l[1] == i)) return true;
        return false;
    }

    float dist(int i, int j) {
        int[] a = towns.get(i), b = towns.get(j);
        return (float) Math.hypot((a[0] + a[2] - b[0] - b[2]) / 2f, (a[1] + a[3] - b[1] - b[3]) / 2f);
    }

    /** A road from town k out to the map's edge on side (0 top, 1 bottom, 2 left, 3 right): the ways in and out. */
    void toEdge(int k, int side, float wob) {
        int[] q = towns.get(k);
        float cx = (q[0] + q[2]) / 2f, cy = (q[1] + q[3]) / 2f;
        float ex = side == 2 ? -8 : side == 3 ? N + 8 : cx + (r.nextFloat() - 0.5f) * N * 0.2f;
        float ey = side == 0 ? -8 : side == 1 ? N + 8 : cy + (r.nextFloat() - 0.5f) * N * 0.2f;
        ex = Math.max(-8, Math.min(N + 8, ex));
        ey = Math.max(-8, Math.min(N + 8, ey));
        float[] d = door(q, ex, ey);
        float[] mid = null;
        for (int t = 0; t < 8 && mid == null; t++) {
            float[] m = wander(d[2], d[3], ex, ey, wob * (1 - t / 10f), r);
            if (clearOfTowns(m, k, k) && avoids(m)) mid = m;
        }
        if (mid == null) mid = wander(d[2], d[3], ex, ey, 0, r);
        road(join(new float[]{d[0], d[1]}, mid));
    }

    /** The nearest road tile to (x, y) within reach tiles: {x, y}, or null. */
    int[] nearestRoad(int x, int y, int reach) {
        for (int d = 1; d <= reach; d++)
            for (int k = -d; k <= d; k++) {
                int[][] c = {{x + k, y - d}, {x + k, y + d}, {x - d, y + k}, {x + d, y + k}};
                for (int[] p : c) if (in(p[0], p[1]) && at(p[0], p[1]) == ROAD) return p;
            }
        return null;
    }

    /** Farms out in the country, each down a lane to the nearest road. */
    void farms(int want, int reach) {
        for (int t = 0, made = 0; t < want * 12 && made < want; t++) {
            int fw = 22 + r.nextInt(12), fh = 16 + r.nextInt(10);
            int x = 6 + r.nextInt(Math.max(1, N - fw - 12)), y = 6 + r.nextInt(Math.max(1, N - fh - 12));
            boolean ok = true;
            for (int yy = y - 4; yy < y + fh + 4 && ok; yy++)
                for (int xx = x - 4; xx < x + fw + 4 && ok; xx++) if (!in(xx, yy) || at(xx, yy) != GRASS || built[yy * N + xx]) ok = false;
            if (!ok) continue;
            int[] rd = nearestRoad(x + fw / 2, y + fh / 2, reach);
            if (rd == null) continue;
            landGen.farm(x, y, fw, fh);
            mark(new int[]{x, y, x + fw, y + fh}, 0);
            int ex = rd[0] < x ? x - 1 : rd[0] >= x + fw ? x + fw : x + fw / 2, ey = rd[1] < y ? y - 1 : rd[1] >= y + fh ? y + fh : y + fh / 2;
            landGen.laneTo(ex, ey, rd[0], rd[1]);
            made++;
        }
    }

    /** Houses strung along the roads in the country, a few tiles back from them. */
    void roadsideHomes(int every) {
        for (int y = 8; y < N - 8; y += every)
            for (int x = 8; x < N - 8; x += every) {
                int px = x + r.nextInt(every), py = y + r.nextInt(every);
                if (!in(px, py) || at(px, py) != GRASS || built[py * N + px]) continue;
                int[] rd = nearestRoad(px, py, 6);
                if (rd == null || World.hypot(rd[0] - px, rd[1] - py) < 3) continue;
                if (!all(px - 1, py - 1, 6, 6, GRASS)) continue;
                boolean clear = true;
                for (int yy = py - 1; yy < py + 5 && clear; yy++) for (int xx = px - 1; xx < px + 5; xx++) if (built[yy * N + xx]) clear = false;
                if (!clear) continue;
                lotGen.addLot(px, py, 4, 4, HOUSE);
                mark(new int[]{px - 2, py - 2, px + 6, py + 6}, 0);
            }
    }

    /** Woods on the open ground: thick in patches, scattered between. */
    void woods(long salt, float thick, float scattered) {
        long seed = city.cfg.seed * salt + 7;
        for (int i = 0; i < N * N; i++) {
            if (city.tiles[i] != GRASS || built[i]) continue;
            int x = i % N, y = i / N;
            float wood = fbm(x / 34f, y / 34f, seed);
            if (r.nextFloat() < (wood > 0.55f ? thick : wood > 0.47f ? thick * 0.3f : scattered) && clearOf(x, y)) city.tiles[i] = TREE;
        }
    }

    boolean clearOf(int x, int y) {
        for (int dy = -2; dy <= 2; dy++)
            for (int dx = -2; dx <= 2; dx++) {
                byte t = at(x + dx, y + dy);
                if (t == ROAD || t == PIER || t == BUILDING || t == SIDEWALK || t == PLAZA || t == LOT || t == DIRT) return false;
            }
        return true;
    }

    @Override
    float[] districtSpot(int k, float x, float y, Random rr) {
        if (towns.isEmpty()) return new float[]{x, y};
        int[] q;
        if (k == 0) q = towns.get(0);
        else {
            // (Into a town, by its size: the big town gets most of them.)
            float total = 0;
            for (int[] t : towns) total += (t[2] - t[0]) * (t[3] - t[1]);
            float pick = rr.nextFloat() * total;
            q = towns.get(towns.size() - 1);
            for (int[] t : towns) {
                pick -= (t[2] - t[0]) * (t[3] - t[1]);
                if (pick <= 0) {
                    q = t;
                    break;
                }
            }
        }
        return new float[]{q[0] + 3 + rr.nextFloat() * (q[2] - q[0] - 6), q[1] + 3 + rr.nextFloat() * (q[3] - q[1] - 6)};
    }

    @Override
    int districtType(int k, float x, float y, int was) {
        int t = townAt(x, y, 0);
        if (t < 0) return DT_PARKSIDE;
        if (t == 0) return was;
        // (The small towns: an old main street, homes, a works on the edge; no towers.)
        int[] q = towns.get(t);
        boolean small = (q[2] - q[0]) * (q[3] - q[1]) < N * N / 60;
        if (was == DT_DOWNTOWN) return small ? DT_OLDTOWN : DT_MIDTOWN;
        if (was == DT_CAMPUS && small) return DT_SUBURB;
        return was;
    }

    @Override
    float spread() {
        return 0.45f;
    }

    /** Whether every town but the first has a police station of its own (the first gets the city's). */
    boolean townStations() {
        return false;
    }

    @Override
    void places(boolean[] used) {
        if (!townStations()) return;
        for (int t = 1; t < towns.size(); t++) {
            int[] q = towns.get(t);
            float cx = (q[0] + q[2]) / 2f, cy = (q[1] + q[3]) / 2f;
            int best = -1;
            float bd = Float.MAX_VALUE;
            for (int k = 0; k < city.blocks.size(); k++) {
                int[] b = city.blocks.get(k);
                if (used[k] || b.length > 4 || b[2] - b[0] - 2 < 6 || b[3] - b[1] - 2 < 6) continue;
                if (b[0] < q[0] || b[1] < q[1] || b[2] > q[2] || b[3] > q[3]) continue;
                float d = (float) Math.hypot((b[0] + b[2]) / 2f - cx, (b[1] + b[3]) / 2f - cy);
                if (d < bd) {
                    bd = d;
                    best = k;
                }
            }
            if (best < 0) continue;
            used[best] = true;
            int[] b = city.blocks.get(best);
            int first = city.facilities.size();
            city.fill(b[0], b[1], b[2] - b[0], b[3] - b[1], SIDEWALK);
            lotGen.serviceBuilding(b[0] + 1, b[1] + 1, Math.min(14, b[2] - b[0] - 2), Math.min(12, b[3] - b[1] - 2), STATION, first + 1);
            // (Named for its town: the district at its middle.)
            String place = null;
            float pd = Float.MAX_VALUE;
            for (District d : city.districts) {
                float dd = (float) Math.hypot(d.x - cx, d.y - cy);
                if (dd < pd && townAt(d.x, d.y, 0) == t) {
                    pd = dd;
                    place = d.name;
                }
            }
            for (int f = first; f < city.facilities.size(); f++) {
                Facility fa = city.facilities.get(f);
                fa.satellite = true;
                if (place != null) fa.name = place + " Police";
            }
        }
    }

    /** The districts out in the country named for it. */
    void nameCountry(String[] ends) {
        boolean[] town = new boolean[N * N];
        for (int[] q : towns)
            for (int y = Math.max(0, q[1] - 6); y < Math.min(N, q[3] + 6); y++)
                for (int x = Math.max(0, q[0] - 6); x < Math.min(N, q[2] + 6); x++) town[y * N + x] = true;
        nameWild(town, ends);
    }
}
