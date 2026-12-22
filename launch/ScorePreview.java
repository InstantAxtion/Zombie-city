package com.instantaxtion.zombiesandbox;

import java.io.*;

public final class ScorePreview {
    public static void main(String[] args)throws Exception{
        BufferedOutputStream out=new BufferedOutputStream(System.out);
        AtlasScore score=new AtlasScore();
        short[] block=new short[AtlasScore.BLOCK];
        for(int i=0;i<2100;i++){
            boolean menu=i<400;
            if(i==400)score=new AtlasScore();
            float risk=menu?0:Math.min(1,(i-400)/700f);
            float combat=menu?0:Math.min(1,Math.max(0,(i-800)/500f));
            float fade=i>=2050?(2100-i)/50f:i>=380&&i<400?(400-i)/20f:1;
            score.render(block,.34f*fade,.55f*fade,risk,combat,
                !menu&&(i-400)%280==0?1+(i-400)/280%6:0,menu);
            for(short s:block){out.write(s&255);out.write((s>>>8)&255);}
        }
        out.flush();
    }
}
