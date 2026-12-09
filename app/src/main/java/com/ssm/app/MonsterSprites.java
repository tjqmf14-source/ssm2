package com.ssm.app;

import android.graphics.Bitmap;
import android.util.LruCache;

/** Shared immutable sprite cache. Keep Paint filtering disabled when displaying these bitmaps. */
public final class MonsterSprites {
    private MonsterSprites() {}
    private static final LruCache<String,Bitmap> CACHE=new LruCache<String,Bitmap>(3*1024*1024){
        @Override protected int sizeOf(String key,Bitmap value){return value.getByteCount();}
    };
    public static Bitmap mob(int stage,int variant,int frame){return get(0,Math.floorMod(stage,10),Math.floorMod(variant,3),frame&3);}
    public static Bitmap midBoss(int stage,int frame){return get(1,Math.floorMod(stage,10),0,frame&3);}
    public static Bitmap boss(int stage,int frame){return get(2,Math.floorMod(stage,10),0,frame&3);}
    public static Bitmap raidDragon(int frame){return get(3,0,0,frame&3);}
    public static Bitmap goldGoblin(int frame){return get(4,0,0,frame&3);}
    private static synchronized Bitmap get(int kind,int stage,int variant,int frame){
        String key=kind+":"+stage+":"+variant+":"+frame;
        Bitmap cached=CACHE.get(key);if(cached!=null)return cached;
        int[][] grid=kind==0?MonsterArt.mob(stage,variant,frame):kind==1?MonsterArt.midBoss(stage,frame):kind==2?MonsterArt.boss(stage,frame):kind==4?MonsterArt.goldGoblin(frame):MonsterArt.raidDragon(frame);
        int height=grid.length,width=grid[0].length;int[] pixels=new int[width*height];
        for(int y=0;y<height;y++)System.arraycopy(grid[y],0,pixels,y*width,width);
        Bitmap result=Bitmap.createBitmap(pixels,width,height,Bitmap.Config.ARGB_8888);result.setDensity(Bitmap.DENSITY_NONE);CACHE.put(key,result);return result;
    }
}
