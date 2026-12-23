package com.instantaxtion.zombiesandbox;
import java.io.*;
import java.util.*;
class One{
 public static void main(String[] args)throws Exception{
   Atlas a=new Atlas(new FileInputStream("res/raw/atlas.zip"),"S12");
   int runs=0,live=0;
   for(int seed=1;seed<=8;seed++)for(int city:new int[]{0,348,549,772,1027,1097}){
    Outbreak b=new Outbreak(a,seed); b.seed(city,1);
    long peak=1;long [] t=new long[8];
    for(int i=1;i<=288;i++){
      b.step();b.totals(t);peak=Math.max(peak,t[2]);
      if(t[1]+t[2]==0)break;
    }
    Response.audit(b);
    if(t[1]+t[2]>0)live++;
    runs++;
    System.out.println(city+" "+a.p[city].name+" "+seed+" "+b.c[city].readiness+" "+b.tick+" "+peak+" "+t[2]+" "+t[1]);
   }
   System.out.println("runs "+runs+" day1active "+live);
 }
}
