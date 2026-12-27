package com.yichede.yichederrpg.warship;

import net.minecraft.core.Cursor3D;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;

/** Same order and boundary types as Cursor3D; skips only provably empty section-row spans. */
public final class WarshipCollisionCursor extends Cursor3D {
    @FunctionalInterface public interface EmptySection { boolean test(int x, int y, int z); }
    private final int minX, minY, minZ, maxX, maxY, maxZ;
    private final EmptySection empty;
    private int x, y, z;
    private boolean started, finished;
    private int sectionX=Integer.MIN_VALUE,sectionY,sectionZ;
    private boolean sectionEmpty;
    public WarshipCollisionCursor(int x0, int y0, int z0, int x1, int y1, int z1, EmptySection empty) {
        super(x0,y0,z0,x1,y1,z1);
        minX=x0;minY=y0;minZ=z0;maxX=x1;maxY=y1;maxZ=z1;this.empty=empty;
        x=x0;y=y0;z=z0;
    }
    public static WarshipCollisionCursor create(CollisionGetter world, AABB box) {
        Long2ByteOpenHashMap sections=new Long2ByteOpenHashMap();
        return new WarshipCollisionCursor(Mth.floor(box.minX-1.0E-7)-1,Mth.floor(box.minY-1.0E-7)-1,
                Mth.floor(box.minZ-1.0E-7)-1,Mth.floor(box.maxX+1.0E-7)+1,
                Mth.floor(box.maxY+1.0E-7)+1,Mth.floor(box.maxZ+1.0E-7)+1,
                (x,y,z)->{
                    long key=SectionPos.asLong(x,y,z);byte known=sections.get(key);
                    if(known!=0)return known==1;
                    boolean empty=isEmpty(world,x,y,z);sections.put(key,(byte)(empty?1:2));return empty;
                });
    }
    private static boolean isEmpty(CollisionGetter world,int x,int y,int z) {
        var getter=world.getChunkForCollisions(x,z);
        if(getter==null)return true; // Vanilla also omits unavailable collision chunks.
        // Unknown chunk subclasses may synthesize states outside their section palettes.
        if(getter.getClass()!=LevelChunk.class)return false;
        LevelChunk chunk=(LevelChunk)getter;
        if(y<chunk.getMinSectionY()||y>chunk.getMaxSectionY())return true;
        var section=chunk.getSection(y-chunk.getMinSectionY());
        // Do not assume a third-party block marked isAir has an empty collision shape.
        return section.hasOnlyAir()&&!section.getStates().maybeHas(state->
                !state.is(Blocks.AIR)&&!state.is(Blocks.CAVE_AIR)&&!state.is(Blocks.VOID_AIR));
    }
    @Override public boolean advance() {
        if(finished)return false;
        if(started)x++;else started=true;
        while(true) {
            if(x>maxX){x=minX;y++;}
            if(y>maxY){y=minY;z++;}
            if(z>maxZ){finished=true;return false;}
            int sx=x>>4,sy=y>>4,sz=z>>4;
            if(sx!=sectionX||sy!=sectionY||sz!=sectionZ) {
                sectionX=sx;sectionY=sy;sectionZ=sz;sectionEmpty=empty.test(sx,sy,sz);
            }
            if(!sectionEmpty)return true;
            x=Math.min(maxX,((x>>4)<<4)+15)+1;
        }
    }
    @Override public int nextX(){return x;}
    @Override public int nextY(){return y;}
    @Override public int nextZ(){return z;}
    @Override public int getNextType(){return (x==minX||x==maxX?1:0)+(y==minY||y==maxY?1:0)+(z==minZ||z==maxZ?1:0);}
}
