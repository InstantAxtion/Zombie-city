package com.instantaxtion.zombiesandbox;

import java.io.FileInputStream;
import java.util.Arrays;

/** Reproducible openings for the 6.3 field guide. No changes after initial placement. */
public final class Openings {
    static void tryOpening(Atlas map,String name,int amount,int bite,int pace,int incubation)throws Exception{
        int site=-1;
        for(int j=0;j<map.p.length;j++)if(map.p[j].name.equals(name)&&
            (site<0||map.p[j].pop>map.p[site].pop))site=j;
        if(site<0){System.out.println("No site "+name);return;}
        Recipe draft=Recipe.capture(Session.fresh(map,63001),site,amount);
        draft.incubation=incubation;draft.pace=pace;draft.bite=bite;
        Recipe r=Recipe.parse(draft.code());
        Session session=Session.fresh(map,r.seed);
        session.game.attach(map);r.start(session);
        long[] totals=new long[8];
        for(int i=0;i<288;i++){
            if(session.advance(totals))break;
        }
        Response.audit(session.game);
        System.out.println(name+"   "+r.code()+"   "+Outbreak.time(session.game.tick)+"   living "+(totals[0]+totals[1])+"   Z "+totals[2]+"   evac "+session.game.evacuated+"   peak "+session.peak);
    }
    public static void main(String[] args)throws Exception{
        Atlas map=new Atlas(new FileInputStream("res/raw/atlas.zip"),"S12");
        tryOpening(map,"Miami",1250,65,65,18);
        tryOpening(map,"Miami",1250,165,250,2);
        tryOpening(map,"Key West",500,140,80,54);
        tryOpening(map,"Orlando",5000,110,0,12);
        tryOpening(map,"Tampa",5000,0,100,6);
        Atlas world=new Atlas(new FileInputStream("res/raw/atlas.zip"),"WORLD");
        tryOpening(world,"London",50000,140,80,54);
    }
}
