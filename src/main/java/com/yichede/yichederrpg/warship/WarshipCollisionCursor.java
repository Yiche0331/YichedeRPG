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
    private final int columns, rows, sectionCount;
    private byte[] spans;
    private int x, y, z, right;

    public WarshipCollisionCursor(int x0, int y0, int z0, int x1, int y1, int z1, EmptySection empty) {
        super(x0,y0,z0,x1,y1,z1);
        minX=x0; minY=y0; minZ=z0; maxX=x1; maxY=y1; maxZ=z1;
        x=right=x0-1; y=y0; z=z0;
        columns=(x1>>4)-(x0>>4)+1;
        rows=(y1>>4)-(y0>>4)+1;
        int depth=(z1>>4)-(z0>>4)+1;
        // Never allocate a dense table for oversized sweeps. Runs fit in a signed byte.
        if (columns>0 && columns<=127 && rows>0 && depth>0 && (long)columns*rows*depth<=8192) {
            sectionCount=columns*rows*depth;
            this.empty=empty;
        } else {
            sectionCount=0;
            this.empty=sparseCache(empty);
        }
    }

    private static EmptySection sparseCache(EmptySection probe) {
        var sections=new Long2ByteOpenHashMap();
        return (x,y,z)->{
            long key=SectionPos.asLong(x,y,z);
            byte known=sections.get(key);
            if (known!=0) return known==1;
            boolean empty=probe.test(x,y,z);
            sections.put(key,(byte)(empty?1:2));
            return empty;
        };
    }

    public static WarshipCollisionCursor create(CollisionGetter world, AABB box) {
        return new WarshipCollisionCursor(Mth.floor(box.minX-1.0E-7)-1,Mth.floor(box.minY-1.0E-7)-1,
                Mth.floor(box.minZ-1.0E-7)-1,Mth.floor(box.maxX+1.0E-7)+1,
                Mth.floor(box.maxY+1.0E-7)+1,Mth.floor(box.maxZ+1.0E-7)+1,
                (x,y,z)->isEmpty(world,x,y,z));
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

    // Positive = possibly occupied, negative = empty, zero = not probed yet.
    // The first X pass probes on demand, so an early hit never loads later sections.
    private int span(int sx, int sy, int sz) {
        if (spans==null) {
            if (sectionCount==0) return empty.test(sx,sy,sz) ? -1 : 1;
            // Delay allocation if the first section is occupied. A hit may stop the scan here.
            if (x==minX && y==minY && z==minZ) {
                if (!empty.test(sx,sy,sz)) return 1;
                spans=new byte[sectionCount];
                spans[0]=-1;
                return emptyPrefix(0,sy,sz);
            }
            spans=new byte[sectionCount];
            spans[0]=1;
        }
        int base=((sz-(minZ>>4))*rows+sy-(minY>>4))*columns;
        int index=base+sx-(minX>>4);
        if (spans[index]!=0) return spans[index];
        return recordSection(base,index,sx,sy,sz);
    }

    // The first column was empty. Stop probing at the first potentially occupied column.
    private int emptyPrefix(int base, int sy, int sz) {
        for (int i=1; i<columns; i++) {
            boolean air=empty.test((minX>>4)+i,sy,sz);
            spans[base+i]=(byte)(air ? -1 : 1);
            if (!air) {
                // Otherwise recordSection merges the row when its final column is reached.
                if (i==columns-1) spans[base]=(byte)-i;
                return -i;
            }
        }
        spans[base]=(byte)-columns;
        return -columns;
    }

    private int recordSection(int base, int index, int sx, int sy, int sz) {
        spans[index]=(byte)(empty.test(sx,sy,sz) ? -1 : 1);
        if (index==base && spans[index]<0) return emptyPrefix(base,sy,sz);
        if (index==base+columns-1) {
            // All columns of this section row are known; coalesce once for subsequent passes.
            for (int i=index-1; i>=base; i--) {
                if ((spans[i]<0)==(spans[i+1]<0)) spans[i]+=spans[i+1];
            }
        }
        return spans[index];
    }

    @Override public boolean advance() {
        if (z>maxZ) return false;
        if (++x<=right) return true;
        while (true) {
            if (x>maxX) { x=minX; y++; }
            if (y>maxY) { y=minY; z++; }
            if (z>maxZ) return false;
            int sx=x>>4;
            int n=span(sx,y>>4,z>>4);
            right=Math.min(maxX,((sx+Math.abs(n))<<4)-1);
            if (n>0) return true;
            // Whole X row empty: the same sections cover the rest of this Y band.
            if (x==minX && right==maxX) y=Math.min(maxY,y|15);
            x=right+1;
        }
    }
    @Override public int nextX(){return x;}
    @Override public int nextY(){return y;}
    @Override public int nextZ(){return z;}
    @Override public int getNextType(){return (x==minX||x==maxX?1:0)+(y==minY||y==maxY?1:0)+(z==minZ||z==maxZ?1:0);}
}
