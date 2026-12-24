package com.instantaxtion.zombiesandbox;
import java.io.*;
import java.util.zip.*;

/** All maps. Preview a random start, leave the map alone, then load the
 * suggested recipe as a new session. Keep watching after containment. */
public final class Manual701 {
    public static void main(String[] args) throws Exception {
        String file="res/raw/atlas.zip";
        int count=0, contained=0;
        long[] totals=new long[8];
        try(ZipFile all=new ZipFile(file)){
            for(String row:Atlas.index(new FileInputStream(file))){
                String key=row.split("[|]")[0];
                ByteArrayOutputStream bytes=new ByteArrayOutputStream();
                try(ZipOutputStream out=new ZipOutputStream(bytes);
                    InputStream in=all.getInputStream(all.getEntry(key))){
                    out.putNextEntry(new ZipEntry(key));
                    in.transferTo(out);
                }
                Atlas map=new Atlas(new ByteArrayInputStream(bytes.toByteArray()),key);
                Session calm=Session.fresh(map,701);
                Recipe draft=Recipe.parse(new OpeningMixer(map,701).recipe.code());
                for(int tick=1;tick<=288;tick++){
                    boolean stopped=calm.advance(totals);
                    if(calm.game.placed!=0||totals[2]!=0||totals[1]!=0||stopped||calm.ledger!=null||calm.extinctionTick!=0)
                        throw new AssertionError(key+" automatic outbreak or interruption at "+tick);
                    if(tick%72==0)Response.audit(calm.game);
                }
                Session played=Session.fresh(map,draft.seed);
                played.game.attach(map);
                draft.start(played);
                boolean resolved=false;
                for(int tick=1;tick<=72;tick++){
                    boolean stopped=played.advance(totals);
                    if(played.game.placed!=draft.amount || (resolved && (stopped||totals[2]!=0||totals[1]!=0)))
                        throw new AssertionError(key+" placement changed or outbreak restarted at "+tick);
                    if(stopped){resolved=true;contained++;}
                    if(tick%12==0)Response.audit(played.game);
                }
                count++;
                System.out.println(key+" calm=288 placed="+draft.amount+" activeAtHour6="+(totals[2]+totals[1]));
            }
        }
        if(count!=298)throw new AssertionError("Map count "+count);
        System.out.println(count+" maps passed 24 hours unseeded and 6 hours from one confirmed recipe. Contained at 6 hours "+contained);
    }
}
