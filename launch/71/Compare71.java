import java.io.*;
import java.net.*;
import java.lang.reflect.*;
class Compare71{
 public static void main(String[] args)throws Exception{
  String[] names={System.getProperty("base"),"."};
  Method[] m=new Method[2];
  for(int i=0;i<2;i++){
   ClassLoader l=new URLClassLoader(new URL[]{new File(names[i]+"/build/test").toURI().toURL()},ClassLoader.getPlatformClassLoader());
   Class<?> c=l.loadClass("com.instantaxtion.zombiesandbox.Observe");
   c.getMethod("setup").invoke(null);
   m[i]=c.getMethod("run",int.class);
  }
  for(int day=0;day<7;day++){
   for(int r=0;r<2;r++){
    int i=(day+r+Integer.getInteger("offset",0))%2;
    System.out.print((i==0? "7.0.1 ": "7.1.0 "));
    m[i].invoke(null,288);
   }
  }
 }
}
