package com.instantaxtion.zombiesandbox;
import java.io.*;
class FirstDay {
 static void check(Atlas a,Recipe r,long seed) throws Exception{
   Session s=Session.fresh(a,seed);Outbreak b=s.game;b.attach(a);
   r.start(s);
   int site=b.firstSite,external=-1,peakSites=0;long[] t=new long[8];String band="";
   for(int i=1;i<=288;i++){
      boolean end=s.advance(t);if(i%12==0)Response.audit(b);if(b.placed!=r.amount)throw new AssertionError();int sites=0;
      for(int j=0;j<b.c.length;j++)if(b.c[j].z+b.c[j].sick>0){sites++;if(external<0&&j!=site)external=i*5;}
      peakSites=Math.max(sites,peakSites);
      if(i==12||i==72||i==288||end)band+=" "+i*5+"m="+t[2]+"Z+"+t[1]+"I";
      if(end)break;
   }
   System.out.printf("site %d size %d seed %d endTick %d peakZ %d exposedSitesMax %d firstOutsideMin %d now %s%n",site,b.firstAmount,seed,s.containedAt,s.peak,peakSites,external,band);
 }
 public static void main(String[] args)throws Exception{
  Atlas fl=new Atlas(new FileInputStream("res/raw/atlas.zip"),"S12"),world=new Atlas(new FileInputStream("res/raw/atlas.zip"),"WORLD");
  for(Starts.Page p:Starts.pages){
   System.out.print(p.city+" "+p.name+" ");Recipe r=p.recipe();check(r.key.equals("S12")?fl:world,r,r.seed);
  }
 }
}
