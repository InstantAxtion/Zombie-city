package com.instantaxtion.zombiesandbox;
import java.io.*;

/** Compile separately against each archived release and run with a 128 MiB heap. */
public class Miami70{
    public static void main(String[] args)throws Exception{
        Atlas map=new Atlas(new FileInputStream("res/raw/atlas.zip"),"S12");
        int place=900;
        if(!"Miami".equals(map.p[place].name))throw new AssertionError("Initial place");
        System.out.println("size seed police peak active carriers contactMinutes guardPeak elapsedMinutes");
        for(int quantity:new int[]{1,1000,1250,1500,2000,2500,3000,5000,10000}){
            for(int seed=1;seed<=8;seed++){
                Session run=Session.fresh(map,seed);
                Outbreak game=run.game;
                game.attach(map);
                Outbreak.Cell site=game.c[place];
                long police=site.police,maxGuard=0;
                int minutes=0;
                game.seed(place,quantity);
                run.placement();
                long[] t=new long[8];
                for(int tick=0;tick<288;tick++){
                    boolean contained=run.advance(t);
                    if(site.units()>0&&site.z>0&&site.attack>game.tick)minutes+=5;
                    maxGuard=Math.max(maxGuard,site.guard);
                    if(contained)break;
                }
                Response.audit(game);
                if(game.placed!=quantity)throw new AssertionError("Unexpected placement");
                System.out.printf("%d %d %d %d %d %d %d %d %d%n",quantity,seed,police,run.peak,t[2],t[1],minutes,maxGuard,game.tick*5);
            }
        }
    }
}
