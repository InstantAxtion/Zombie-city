package com.instantaxtion.zombiesandbox;
import java.io.*;
import java.util.*;
public final class Survival71 {
    public static void main(String[] args) throws Exception {
        Atlas a=new Atlas(new FileInputStream("res/raw/atlas.zip"),"S12");
        if(!a.p[900].name.equals("Miami"))throw new AssertionError();
        int days=Integer.parseInt(args[0]),amount=Integer.parseInt(args[1]);
        System.out.println("seed tick placed living zombies carriers killed responders_lost reserves police guard ammo present places evac largest survivors near");
        for(int k=2;k<args.length;k++){
            long seed=Long.parseLong(args[k]);
            Session run=Session.fresh(a,seed);Outbreak b=run.game;
            b.seed(900,amount<0?1000:amount);
            long[] t=new long[8];
            for(int step=1;step<=days*288;step++){
                if(amount<0&&step==13)b.seed(900,-amount-1000);
                boolean end=run.advance(t);
                if(step%144==0||step==12||step==48||step==72||end||t[0]+t[1]==0){
                    Response.audit(b);
                    int n=0,big=0,fighting=0,close=0;
                    long ammo=0;
                    for(int i=0;i<b.c.length;i++){
                        Outbreak.Cell s=b.c[i];
                        if(s.living()>0)n++;
                        if(s.living()>b.c[big].living())big=i;
                        if(s.units()>0&&s.z>0)fighting++;
                        if(s.living()>0&&s.z+s.sick+s.incomingDead>0)close++;
                        ammo+=s.ammo;
                    }
                    System.out.printf("%d %d %d %d %d %d %d %d %d %d %d %d %d %d %d %s %d %d%n",seed,b.tick,b.placed,t[0]+t[1],t[2],t[1],t[4],b.losses,t[7],t[5],t[6],ammo,fighting,n,b.evacuated,a.p[big].name.replace(' ','_'),b.c[big].living(),close);
                    if((end&&(step>=13||amount>=0))||t[0]+t[1]==0)break;
                }
            }
        }
    }
}
