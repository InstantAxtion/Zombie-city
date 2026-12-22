package com.instantaxtion.zombiesandbox;
import java.io.*;
public class TransitTest {
 public static void main(String[] args)throws Exception{
  Atlas map=new Atlas(new FileInputStream("res/raw/atlas.zip"),"S12");
  for(int kind:new int[]{Outbreak.PEOPLE,Outbreak.DEAD}){
   Outbreak b=new Outbreak(map,123);
   Session s=new Session(b);
   b.seed(900,1);s.placement();b.c[900].z=0;
   Outbreak.Trip t=new Outbreak.Trip();t.kind=kind;t.n=1;t.infected=kind==Outbreak.PEOPLE?1:0;
   t.turn=4;t.from=900;t.to=901;t.end=15;b.trips.add(t);
   long[] scratch=new long[8];
   for(int i=1;i<=12;i++){
    if(s.advance(scratch)||scratch[1]+scratch[2]!=1)throw new AssertionError("Premature stop at "+i);
   }
   b.trips.remove(t);b.c[900].killed++;
   if(!s.advance(scratch)||s.advance(scratch))throw new AssertionError("Stop not acknowledged once");
  }
  System.out.println("In-transit latent, turned and migrating infection checks passed.");
 }
}
