package com.instantaxtion.zombiesandbox;
import java.io.*;
import java.util.*;
class Stress{
 static int fingerprint(Outbreak b){
  int k=Arrays.hashCode(b.totals());
  for(Outbreak.Cell c:b.c){k=k*31+Long.hashCode(c.safe);k=k*31+Long.hashCode(c.z);k=k*31+c.readiness;k=k*31+Long.hashCode(c.sick);k=k*31+Long.hashCode(c.police);k=k*31+Long.hashCode(c.guard);k=k*31+Long.hashCode(c.inbound);}
  for(Outbreak.Trip t:b.trips){k=k*31+t.from;k=k*31+t.to;k=k*31+t.end;k=k*31+t.kind;k=k*31+Long.hashCode(t.n);k=k*31+Long.hashCode(t.infected);}
  return k;
 }
 public static void main(String[] args)throws Exception{
  Atlas a=new Atlas(new FileInputStream("res/raw/atlas.zip"),"S12");
  Outbreak b=new Outbreak(a,7);int maxTrips=0;
  b.seed(900,100000L);
  Outbreak copy=null;
  for(int i=1;i<=288*16;i++){
   if(i==576||i==1523||i==2500)copy=Response.restore(b);
   b.step();
   if(copy!=null){
    copy.step();
    if(fingerprint(copy)!=fingerprint(b))throw new AssertionError("Save mismatch "+i);
    if(i==678||i==1625||i==2602)copy=null;
   }
   maxTrips=Math.max(maxTrips,b.trips.size());
   if(i%12==0){Response.audit(b);TransitAudit.count(b);}
   if(i%288==0)System.out.println(i/288+" "+Arrays.toString(b.totals())+" "+b.trips.size()+" trips");
  }
  System.out.println("peak trips "+maxTrips+" pursued "+b.flow.pursued+" flanked "+b.flow.flanked+" deployments "+b.deployments);
  b=new Outbreak(a,7);
  for(int i=0;i<500;i++)b.seed(i*3,1000000000L);
  for(int i=0;i<72;i++){b.step();Response.audit(b);TransitAudit.count(b);}
  System.out.println("Large brush 500 billion: "+Arrays.toString(b.totals())+" "+b.trips.size()+" trips");
 }
}
