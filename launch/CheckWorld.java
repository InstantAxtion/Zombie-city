package com.instantaxtion.zombiesandbox;
import java.io.FileInputStream;
public class CheckWorld {
    public static void main(String[] args)throws Exception{
        Atlas a=new Atlas(new FileInputStream("res/raw/atlas.zip"),"WORLD");
        Outbreak b=new Outbreak(a,6106);
        for(int i=0;i<50;i++)b.seed(b.global.hubs[i*13],20000);
        for(int k=0;k<576;k++){
            b.step();
            if(k%12==11)MutualTest.reservations(b);
            if(k%288==287){
                System.out.println("Hour "+b.tick/12+" hosts "+b.mutual.hosts+" delivered "+b.mutual.rescued+" in transit "+b.mutual.aboard+" returned "+b.mutual.turned+" kits "+b.mutual.donated);
                b=Response.restore(b);
                MutualTest.reservations(b);
            }
        }
    }
}
