package com.instantaxtion.zombiesandbox;
import java.util.*;
import java.time.Duration;
import java.nio.file.*;
import jdk.jfr.*;
import jdk.jfr.consumer.*;

/** Host-side sample of the same Florida run as the paired test. */
public class LateFlorida {
  public static void main(String[] args)throws Exception{
    System.setProperty("map","S12");
    Observe.setup();
    Observe.run(4*288);
    Path path=Paths.get("build/late.jfr");
    try(Recording trace=new Recording()){
      trace.enable("jdk.ExecutionSample").withPeriod(Duration.ofMillis(2)).withStackTrace();
      trace.start();
      for(int j=0;j<3;j++)Observe.run(288);
      trace.stop();
      trace.dump(path);
    }
    int samples=0;
    Map<String,Integer> counts=new HashMap<>();
    try(RecordingFile stream=new RecordingFile(path)){
      while(stream.hasMoreEvents()){
        RecordedEvent e=stream.readEvent();
        if(!e.getEventType().getName().equals("jdk.ExecutionSample")||e.getStackTrace()==null)continue;
        for(RecordedFrame f:e.getStackTrace().getFrames()){
          RecordedMethod m=f.getMethod();
          if(m==null)continue;
          String name=m.getType().getName();
          if(!name.startsWith("com.instantaxtion.zombiesandbox."))continue;
          counts.merge(name.substring(name.lastIndexOf('.')+1)+"."+m.getName(),1,Integer::sum);
          samples++;
          break;
        }
      }
    }
    System.out.println("Application samples "+samples);
    counts.entrySet().stream().sorted(Map.Entry.<String,Integer>comparingByValue().reversed())
        .limit(16).forEach(System.out::println);
  }
}
