package com.instantaxtion.zombiesandbox;

import java.io.*;
import java.util.Arrays;

/** Whole-session round trip under a 128 MiB heap. Includes the Android tick handoff. */
public class Endurance {
    public static void main(String[] args)throws Exception{
        String key=args.length==0?"WORLD":args[0];
        Atlas map=new Atlas(new FileInputStream("res/raw/atlas.zip"),key);
        Session sim=Session.fresh(map,1006);
        if(key.equals("WORLD")){
            sim.rules(4);
            for(int i=0;i<50;i++)sim.game.seed(sim.game.global.hubs[i*13],20000);
        }else sim.game.seed(900,10000);
        TickPump pump=new TickPump();
        pump.stats=new MapStats(map.p.length,key.equals("WORLD")?new long[map.regions.size()]:null);
        File file=File.createTempFile("session-",".bin",new File("build/test"));
        long[] scratch=new long[8];
        try{
            for(int tick=1;tick<=8640;tick++){
                pump.submit(sim,1);
                if(!pump.finish(scratch)||sim.game.tick!=tick)throw new AssertionError();
                if(tick%12==0){
                    Response.audit(sim.game);
                    if(pump.stats.tick!=sim.game.tick)throw new AssertionError("Stale field");
                }
                if(tick%288!=0)continue;
                try(ObjectOutputStream out=new ObjectOutputStream(new BufferedOutputStream(new FileOutputStream(file)))){
                    out.writeObject(sim);
                }
                long peak=sim.peak;
                System.out.printf("day %d   living %d   zombies %d   trips %d   isolated %d   deliveries %d   bytes %d%n",
                    tick/288,scratch[0]+scratch[1],scratch[2],sim.game.trips.size(),sim.game.collapse.enclaves,sim.game.collapse.deliveries,file.length());
                try(ObjectInputStream in=new ObjectInputStream(new BufferedInputStream(new FileInputStream(file)))){
                    sim=(Session)in.readObject();
                }
                sim.game.attach(map);
                if(sim.news().count>16||sim.ledger==null)throw new AssertionError("Record retention");
                if(peak!=sim.peak||!Arrays.equals(scratch,sim.game.totals()))throw new AssertionError("Restore");
            }
        }finally{pump.close();file.delete();}
    }
}
