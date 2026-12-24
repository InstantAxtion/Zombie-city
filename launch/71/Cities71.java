package com.instantaxtion.zombiesandbox;
import java.io.*;
/** Other cities, one confirmed placement. Observe even after local clearance. */
class Cities71 {
    public static void main(String[] args)throws Exception{
        Atlas a=new Atlas(new FileInputStream("res/raw/atlas.zip"),"S12");
        System.out.println("site city seed tick residents regionLiving zombies infected killed losses containedTick");
        for(int site:new int[]{348,549,1097,1027,900}){
            for(int seed=1;seed<=8;seed++){
                Session s=Session.fresh(a,seed);
                Outbreak b=s.game;
                b.seed(site,15000);
                long[] totals=new long[8];
                for(int tick=1;tick<=864;tick++){
                    s.advance(totals);
                    if(tick%72==0)Response.audit(b);
                    if(b.placed!=15000)throw new AssertionError("placement");
                }
                System.out.printf("%d %s %d %d %d %d %d %d %d %d %d%n",site,a.p[site].name.replace(' ','_'),seed,b.tick,
                     b.c[site].living(),totals[0]+totals[1],totals[2],totals[1],totals[4],b.losses,s.containedAt);
            }
        }
    }
}
