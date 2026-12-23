import java.io.File;
import java.net.URL;
import java.net.URLClassLoader;
import java.lang.reflect.Method;

/** A different launch order each day. Separate class loaders isolate releases. */
public class Compare701 {
    public static void main(String[] args) throws Exception {
        String[] names={"6.4.0","7.0.0","7.0.1"};
        Method[] run=new Method[names.length];
        for(int i=0;i<names.length;i++){
            URL path=new File(args[i]+"/build/test").toURI().toURL();
            ClassLoader loader=new URLClassLoader(new URL[]{path},ClassLoader.getPlatformClassLoader());
            Class<?> bench=loader.loadClass("com.instantaxtion.zombiesandbox.Observe");
            bench.getMethod("setup").invoke(null);
            run[i]=bench.getMethod("run",int.class);
        }
        for(int day=0;day<7;day++){
            for(int index=0;index<names.length;index++){
                int i=(index+day+Integer.getInteger("offset",0))%names.length;
                System.out.print(names[i]+" ");
                run[i].invoke(null,288);
            }
        }
    }
}
