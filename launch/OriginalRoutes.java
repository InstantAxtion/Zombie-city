package com.instantaxtion.zombiesandbox;

import java.util.Arrays;

/** Reusable reverse Dijkstra search over local links. One destination tree serves all tiers of an incident. */
final class OriginalRoutes {
    final int[] next,cost,heap,position;
    int size;
    OriginalRoutes(int n){next=new int[n];cost=new int[n];heap=new int[n+1];position=new int[n];}
    void place(int i,int x){heap[i]=x;position[x]=i;}
    void offer(int x){
        int i=position[x];if(i==0)i=++size;
        while(i>1&&cost[heap[i/2]]>cost[x]){place(i,heap[i/2]);i/=2;}
        place(i,x);
    }
    int pop(){
        int x=heap[1],tail=heap[size--],i=1;
        while(i*2<=size){
            int k=i*2;if(k<size&&cost[heap[k+1]]<cost[heap[k]])k++;
            if(cost[heap[k]]>=cost[tail])break;
            place(i,heap[k]);i=k;
        }
        if(size>0)place(i,tail);
        position[x]=-1;return x;
    }
    // Only immutable road geometry is shared across searches. Congestion and
    // closures are evaluated when each link is visited.
    int[] start,edge,settled;
    int used;
    double[] cruise,grade;
    boolean[] bridge,remote,water;
    void roads(Atlas m){
        int n=m.p.length;
        start=new int[n+1];settled=new int[n];
        for(int i=0;i<n;i++)start[i+1]=start[i]+m.p[i].near.size();
        edge=new int[start[n]];cruise=new double[edge.length];grade=new double[edge.length];
        bridge=new boolean[edge.length];remote=new boolean[edge.length];water=new boolean[edge.length];
        for(int i=0;i<n;i++){
            int e=start[i];
            for(int j:m.p[i].near){
                double km=m.km(j,i);
                edge[e]=j;water[e]=m.water(j,i);bridge[e]=m.bridge(j,i);remote[e]=km>180;
                cruise[e]=km*60/(remote[e]?390:m.highway(j,i)?88:62);
                grade[e]=1+Math.min(1.5,Math.abs(m.p[j].height-m.p[i].height)/1400.0);
                e++;
            }
        }
    }
    void begin(Outbreak b,int dest){
        if(start==null)roads(b.map);
        Arrays.fill(cost,Integer.MAX_VALUE);Arrays.fill(position,0);size=used=0;
        next[dest]=-1;cost[dest]=0;offer(dest);
    }
    int advance(Outbreak b,int kind){
        int a=pop();settled[used++]=a;
        Outbreak.Cell here=b.c[a];
        for(int e=start[a];e<start[a+1];e++){
            int k=edge[e];
            if(position[k]<0||here.closed||b.c[k].closed)continue;
            if(b.global!=null&&!b.available(k,a,kind))continue;
            int mins;
            if(kind>=Outbreak.POLICE&&!water[e]){
                double delay=1+Math.min(5,(here.load+b.c[k].load)/(bridge[e]?350.0:2400));
                mins=b.collapse.delay(k,a)+Math.max(5,(int)Math.ceil(cruise[e]*delay*grade[e])+(remote[e]?90:0));
            }else{
                if(!b.available(k,a,kind))continue;
                mins=b.minutes(k,a,kind);
            }
            int t=cost[a]+5*((mins+4)/5);
            if(t>=cost[k])continue;
            cost[k]=t;next[k]=a;offer(k);
        }
        return a;
    }
    // Each donor penalty is at least one, except the 40% medical discount.
    // Reuse a partially expanded search for subsequent assistance tiers.
    int donor(Outbreak b,int dest,int kind,long want,int tier){
        int winner=-1;
        float best=Float.MAX_VALUE;
        boolean medicine=kind==Outbreak.SUPPLY&&b.c[dest].overloaded();
        for(int rank=0;rank<used||size>0;rank++){
            int a=rank<used?settled[rank]:advance(b,Outbreak.POLICE);
            if(cost[a]*(medicine?.6f:1)>best)break;
            Outbreak.Cell h=b.c[a];
            if(h.sick>0||h.fatigue>55||h.evac>b.tick)continue;
            long amount=b.stock(a,dest,kind,tier);
            if(amount<=0)continue;
            amount=b.spare(a,kind,tier,amount);
            if(amount<=0)continue;
            float value=cost[a];
            value*=1+(1-Math.min(1,amount/(double)want))*1.4+(h.line?.6:0);
            if(medicine&&h.medicalReserve>0)value*=.6f;
            if(value<best||value==best&&a<winner){winner=a;best=value;}
        }
        return winner;
    }
    void find(Outbreak b,int dest){find(b,dest,Outbreak.POLICE);}
    void find(Outbreak b,int dest,int kind){
        begin(b,dest);
        while(size>0)advance(b,kind);
    }
    int[] path(int a,int dest){
        int n=0;for(int j=a;j!=dest;j=next[j])n++;
        int[] path=new int[n];for(int i=0;i<n;i++)path[i]=a=next[a];return path;
    }
}
