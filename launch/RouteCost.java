package com.instantaxtion.zombiesandbox;
import java.io.*;
import java.lang.management.*;
import java.util.Arrays;

/** Time the two HUD calculations on the same 6.3 simulation, after each pair of ticks. */
class RouteCost {
    public static void main(String[] args)throws Exception{
        ThreadMXBean clock=ManagementFactory.getThreadMXBean();
        Atlas map=new Atlas(new FileInputStream("res/raw/atlas.zip"),"WORLD");
        Session s=Session.fresh(map,1006);
        s.rules(4);
        Outbreak b=s.game;
        for(int i=0;i<50;i++)b.seed(b.global.hubs[i*13],20000);
        OriginalStats before=new OriginalStats(b.c.length,new long[map.regions.size()]);
        MapStats after=new MapStats(b.c.length,new long[map.regions.size()]);
        long full=0,indexed=0;
        long[] t=new long[8];
        for(int i=1;i<=1008;i++){
            s.advance(t);s.advance(t);
            for(int j=0;j<2;j++){
                boolean old=((i+j)&1)==0;
                long start=clock.getCurrentThreadCpuTime();
                if(old)before.update(b);else after.update(b);
                long dt=clock.getCurrentThreadCpuTime()-start;
                if(old)full+=dt;else indexed+=dt;
            }
            if(before.crossings!=after.crossings||before.riskyCrossings!=after.riskyCrossings||
               before.crossFrom!=after.crossFrom||before.crossTo!=after.crossTo||
               before.nextRisk!=after.nextRisk||before.riskEnd!=after.riskEnd||
               before.activeBattles!=after.activeBattles||before.exposedSites!=after.exposedSites||
               !Arrays.equals(before.burden,after.burden)||!Arrays.equals(before.zombieHeat,after.zombieHeat))
                throw new AssertionError("Display disagreement at "+b.tick);
            if(i%144==0){
                System.out.printf(java.util.Locale.US,"day %d trips %d full %.4f indexed %.4f ms%n",
                    i/144,b.trips.size(),full/144e6,indexed/144e6);
                full=indexed=0;
            }
        }
    }
}
