package com.instantaxtion.zombiesandbox;
import java.io.*;
import java.util.*;
public final class Upgrade70 {
    public static void main(String[] args)throws Exception{
        for(String name:args){
            try(ObjectInputStream in=new ObjectInputStream(new BufferedInputStream(new FileInputStream(name)))){
                Session old=(Session)in.readObject();
                Atlas map=new Atlas(new FileInputStream("res/raw/atlas.zip"),old.game.key);
                old.game.attach(map);
                Response.audit(old.game);
                int before=old.game.tick;
                Outbreak restored=Response.restore(old.game);
                for(int i=0;i<36;i++){
                    old.advance(new long[8]);restored.step();
                    Response.audit(old.game);
                    if(!Arrays.equals(old.game.totals(),restored.totals()))throw new AssertionError("Post-upgrade mismatch");
                }
                System.out.println(map.code+" resumed at "+before+" plus 36 steps, matched fresh save");
            }
        }
    }
}
