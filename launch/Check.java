package com.instantaxtion.zombiesandbox;
import java.util.*;
import java.io.*;
import java.lang.management.*;
class Check{
 static final ThreadMXBean cpu=ManagementFactory.getThreadMXBean();
 public static void main(String[] args)throws Exception{
   for(String name:new String[]{"S12","ID","WORLD"}){
    Atlas a=new Atlas(new FileInputStream("res/raw/atlas.zip"),name);
    Outbreak b=new Outbreak(a,1);
    OriginalRoutes left=new OriginalRoutes(b.c.length);
    Routes right=new Routes(b.c.length);
    Random rng=new Random(1413);
    long l=0,r=0;
    int n=name.equals("S12")?1200:60;
    for(int sample=0;sample<n;sample++){
      if(sample%25==0){
       for(int i=0;i<b.c.length;i++){
         b.c[i].closed=rng.nextInt(75)==0;
         b.c[i].load=rng.nextInt(4)==0?rng.nextInt(10000):0;
         b.c[i].cordon=rng.nextInt(27)==0;
         b.collapse.power[i]=(byte)(rng.nextInt(5)==0?rng.nextInt(100):100);
       }
       if(b.global!=null)b.global.borders=rng.nextBoolean();
      }
      int dest=rng.nextInt(b.c.length),kind=rng.nextInt(5);
      long t=cpu.getCurrentThreadCpuTime();
      if(sample%2==0)left.find(b,dest,kind);else right.find(b,dest,kind);
      long u=cpu.getCurrentThreadCpuTime();
      if(sample%2==0)right.find(b,dest,kind);else left.find(b,dest,kind);
      long v=cpu.getCurrentThreadCpuTime();
      if(kind>=Outbreak.POLICE&&sample>200){l+=sample%2==0?u-t:v-u;r+=sample%2==0?v-u:u-t;}
      if(!Arrays.equals(left.cost,right.cost)||!Arrays.equals(left.next,right.next)||!Arrays.equals(left.settled,right.settled))throw new AssertionError(name+" map "+sample);
    }
    System.out.println(name+" equal "+n+" paired full searches. old CPU "+l+" new CPU "+r);
   }
 }
}
