package com.instantaxtion.zombiesandbox;

import java.io.FileInputStream;

public class MiamiTrials {
    public static void main(String[] args) throws Exception {
        Atlas atlas;
        try (FileInputStream in = new FileInputStream("res/raw/atlas.zip")) {
            atlas = new Atlas(in, "S12");
        }
        int start = 900;
        if (!atlas.p[start].name.equals("Miami") || atlas.p[start].pop != 39379)
            throw new IllegalArgumentException("Expected the 5.6.0 Miami location");
        System.out.println("Placed | Active at 24h | Guard | Other district");
        for (int count : new int[]{1000, 1250, 1500, 10000}) {
            int active = 0, deployed = 0, spread = 0;
            for (int seed = 10000; seed < 10012; seed++) {
                Outbreak game = new Outbreak(atlas, seed);
                game.seed(start, count);
                boolean guard = false, other = false;
                for (int step = 1; step <= 288; step++) {
                    game.step();
                    for (Outbreak.Trip trip : game.trips) guard |= trip.kind == 3;
                    for (int i = 0; i < game.c.length; i++) {
                        guard |= game.c[i].guard > 0;
                        other |= game.c[i].z > 0 && atlas.p[i].district != atlas.p[start].district;
                    }
                    long[] totals = game.totals();
                    if (totals[1] + totals[2] == 0) break;
                    if (step == 288) active++;
                }
                if (guard) deployed++;
                if (other) spread++;
            }
            System.out.printf("%d | %d | %d | %d%n", count, active, deployed, spread);
        }
    }
}
