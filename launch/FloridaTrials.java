package com.instantaxtion.zombiesandbox;

import java.io.FileInputStream;

/** Same opening and seeds in both editions. Counts model simulated people, not unique human players. */
public final class FloridaTrials {
    public static void main(String[] args)throws Exception{
        Atlas map=new Atlas(new FileInputStream("res/raw/atlas.zip"),"S12");
        int site=900;
        if(!map.p[site].name.equals("Miami"))throw new AssertionError("Check opening");
        System.out.println("seed,placed,active,contestedMinutes,alive,zombies,isolated,relief");
        for(int start:new int[]{1,1000,1250,2250,3000,3250,3500,3750,4000,10000})for(int seed=10000;seed<10048;seed++){
            Outbreak sim=new Outbreak(map,seed);
            sim.seed(site,start);
            int contested=0;
            for(int step=1;step<=288;step++){
                sim.step();
                if(step%12==0)Response.audit(sim);
                for(Outbreak.Cell cell:sim.c)if(cell.z>0&&cell.units()>0&&cell.ammo>0){
                    contested+=5;break;
                }
            }
            long[] t=sim.totals();
            System.out.println(seed+","+start+","+(t[1]+t[2]>0?1:0)+","+contested+","+(t[0]+t[1])+","+t[2]+","+sim.collapse.enclaves+","+sim.collapse.deliveries);
        }
    }
}
