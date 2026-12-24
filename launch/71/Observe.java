package com.instantaxtion.zombiesandbox;

import java.io.*;
import java.util.Arrays;
import java.lang.management.*;

/** Simulate two clock ticks per HUD update under each release's interactive session. */
public final class Observe {
    static final ThreadMXBean cpu=ManagementFactory.getThreadMXBean();
    static Session session;
    static MapStats stats;
    public static void setup()throws Exception{
        String key=System.getProperty("map","WORLD");
        Atlas atlas=new Atlas(new FileInputStream("res/raw/atlas.zip"),key);
        Outbreak b=new Outbreak(atlas,1006);
        session=new Session(b);
        if(key.equals("WORLD")){
            session.rules(4);
            for(int i=0;i<50;i++)b.seed(b.global.hubs[i*13],20000);
        }else b.seed(900,10000);
        stats=new MapStats(b.c.length,b.global==null?null:new long[atlas.regions.size()]);
    }
    public static void run(int steps){
        long[] totals=new long[8],samples=new long[steps/2];
        long sum=0;
        Outbreak b=session.game;
        for(int i=0;i<samples.length;i++){
            long t=cpu.getCurrentThreadCpuTime();
            session.advance(totals);
            session.advance(totals);
            stats.update(b);
            samples[i]=cpu.getCurrentThreadCpuTime()-t;
            sum+=samples[i];
        }
        Arrays.sort(samples);
        System.out.printf(java.util.Locale.US,"%d %d %.3f %.3f %d %d %d %d%n",
             b.tick,b.trips.size(),sum/steps/1e6,samples[(int)(samples.length*.95)]/1e6,
             Arrays.hashCode(totals),stats.exposedSites,stats.nextRisk,stats.crossings);
    }
}
