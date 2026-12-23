package com.instantaxtion.zombiesandbox;
import java.io.*;import java.util.concurrent.*;import java.util.*;
public class Cadence{
 public static void main(String[] args)throws Exception{
   TickPump pump=new TickPump();
   Atlas a=new Atlas(new FileInputStream("res/raw/atlas.zip"),"S12");
   Session sim=Session.fresh(a,5588),reference=Session.fresh(a,5588);
   sim.game.seed(900,10000); reference.game.seed(900,10000);
   try{
     pump.stats=new MapStats(a.p.length,null);
     long start=System.nanoTime(),last=start;
     float balance=0;
     int dropped=0,completed=0,zero=0;
     long[] scratch=new long[8],control=new long[8];
     for(int i=1;i<=80;i++){
       CountDownLatch awake=new CountDownLatch(1);
       float target=24;
       pump.play(sim,balance,last,target,last+33_000_000L,awake::countDown);
       if(i%5==0){Thread.sleep(2);pump.requestBoundary();}
       if(!awake.await(5,TimeUnit.SECONDS))throw new Exception("Stalled");
       if(!pump.finish(scratch))throw new Exception("Lost frame");
       if(pump.completed==0)zero++;
       completed+=pump.completed;
       long now=System.nanoTime();
       if(balance+(now-last)*1e-9*target>12)dropped++;
       balance=pump.credit(now);last=now;
       for(int j=0;j<pump.completed;j++)reference.advance(control);
       if(!Arrays.equals(control,scratch)||completed!=sim.game.tick)throw new Exception("Divergence");
     }
     System.out.println("80 timed draws with 16 interruptions remained deterministic. Simulated ticks "+completed+" skipped empty draws "+zero+" saturated intervals "+dropped);
   }finally{pump.close();}
 }
}
