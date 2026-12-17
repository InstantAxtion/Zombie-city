package com.instantaxtion.zombiesandbox;

import static com.instantaxtion.zombiesandbox.City.*;

/**
 * ((2.0) County Roads: a whole county at state scale. The county seat, a few market towns and a scatter of villages
 * spread out over farmland and woods, every one joined to its neighbours by long winding county roads, and two state
 * routes right across the map through the seat. Each town has its own police and fire; help from the next town is a
 * long drive away.
 */
final class CountyMap extends TownsMap {
    CountyMap(City city) {
        super(city);
    }

    @Override
    void layout() {
        begin(6007);
        // The county seat near the middle, then the market towns, then the villages wherever there's room.
        int seat = Math.round(N * (0.39f + r.nextFloat() * 0.03f));
        int[] q = findTown(seat, Math.round(seat * (0.8f + r.nextFloat() * 0.25f)), N / 6, 0, N / 2f, N / 2f, N * 0.12f);
        if (q == null) q = new int[]{N / 2 - seat / 2, N / 2 - seat / 2, N / 2 + seat / 2, N / 2 + seat / 2};
        towns.add(q);
        int markets = 5 + r.nextInt(2);
        for (int k = 0; k < markets; k++) {
            int w = Math.round(N * (0.21f + r.nextFloat() * 0.05f)), h = Math.round(N * (0.19f + r.nextFloat() * 0.06f));
            int[] t = findTown(w, h, N / 30, N / 16, -1, -1, 0);
            if (t != null) towns.add(t);
        }
        int villages = 8 + r.nextInt(4);
        for (int k = 0; k < villages; k++) {
            int w = Math.round(N * (0.09f + r.nextFloat() * 0.04f)), h = Math.round(N * (0.08f + r.nextFloat() * 0.04f));
            int[] t = findTown(w, h, N / 30, N / 18, -1, -1, 0);
            if (t != null) towns.add(t);
        }
    }

    @Override
    void streets() {
        city.fill(0, 0, N, N, GRASS);
        buildTowns();
        // The state routes: across the map each way, through the seat.
        for (int side = 0; side < 4; side++) toEdge(0, side, N * 0.06f);
        network(N * 0.05f, 0.45f);
        // And a county road from each of the outermost towns to the edge nearest it, so there's more than one way out.
        for (int k = 1; k < towns.size(); k++) {
            int[] t = towns.get(k);
            float cx = (t[0] + t[2]) / 2f, cy = (t[1] + t[3]) / 2f;
            float m = Math.min(Math.min(cx, N - cx), Math.min(cy, N - cy));
            if (m > N * 0.16f || r.nextFloat() < 0.4f) continue;
            int side = m == cy ? 0 : m == N - cy ? 1 : m == cx ? 2 : 3;
            toEdge(k, side, N * 0.03f);
        }
        farms(N / 9, 60);
        roadsideHomes(14);
        woods(311, 0.5f, 0.02f);
    }

    @Override
    boolean townStations() {
        return true;
    }

    @Override
    void finish() {
        nameCountry(new String[]{" Fields", " Farms", " Woods", " Prairie", " Hollow"});
    }
}
