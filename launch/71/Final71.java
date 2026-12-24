package com.instantaxtion.zombiesandbox;
import java.io.*;
import java.util.*;
/** Verify the report against the time and size of the last decline, including
 * anyone still in transit, instead of sampling the map at the next hour. */
public final class Final71 {
    public static void main(String[] args)throws Exception{
        Atlas a=new Atlas(new FileInputStream("res/raw/atlas.zip"),"S12");
        long[] t=new long[8];
        for(int seed:new int[]{5,7,1,2,3,4,6,8}){
            Session run=Session.fresh(a,seed);
            Outbreak b=run.game;
            b.seed(900,1000);
            long left=a.population;
            for(int step=1;step<=6048;step++){
                if(step==13)b.seed(900,14000);
                boolean end=run.advance(t);
                BattleRecord r=b.battles;
                if(b.placed!=(step<=12?1000:15000))throw new AssertionError("Unrequested placement");
                if(r.healthy+r.infected+r.turned!=b.evacuated)throw new AssertionError("Arrival accounting");
                if(step%36==0)Response.audit(b);
                if((step>=13&&end)||t[0]+t[1]==0){
                    if(t[0]+t[1]==0){
                        if(r.recordedEnd!=step||r.lossTick!=step||r.lossSite<0||
                            run.extinctionTick!=step||r.fatalities+r.conversions!=left)
                            throw new AssertionError("Last losses at "+step+" in "+seed+" left "+left);
                    }
                    long places=0;
                    for(Outbreak.Cell s:b.c)places+=s.arrivals;
                    if(places!=b.evacuated)throw new AssertionError("Destinations");
                    if(r.strongest<0||r.holdSite<0||r.stopped==0)throw new AssertionError("Missing battle");
                    System.out.printf("seed %d tick %d living %d final %s from %s turned %d inTransit %d deaths %d most %s neutralized %d longest %s minutes %d arrivals %d healthy %d infected %d turned %d posts %d delays %d refused %d localSupply %d guard %d%n",
                            seed,b.tick,t[0]+t[1],r.recordedEnd==0?"-":a.p[r.lossSite].name,r.recordedEnd==0||r.roadFrom<0?"-":a.p[r.roadFrom].name,
                            r.recordedEnd==0?0:r.conversions,r.recordedEnd==0?0:r.onRoad,r.recordedEnd==0?0:r.fatalities,a.p[r.strongest].name,r.stopped,
                            a.p[r.holdSite].name,r.longest*5,places,r.healthy,r.infected,r.turned,r.posts,r.delays,r.screened,r.rounds,r.backup);
                    break;
                }
                left=t[0]+t[1];
            }
        }
    }
}
