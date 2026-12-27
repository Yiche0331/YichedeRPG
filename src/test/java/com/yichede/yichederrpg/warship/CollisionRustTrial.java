package com.yichede.yichederrpg.warship;

import com.yichede.yichederrpg.compute.TrialBench;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import net.minecraft.core.Cursor3D;
import net.minecraft.core.SectionPos;
import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;
import java.util.Random;
import static java.lang.foreign.ValueLayout.*;

/** Same section occupancy, block order and cursor boundary types. No synthetic native world. */
public final class CollisionRustTrial {
    private record Box(int x, int y, int z, int w, int h, int d) {}
    private static final int OLD = 0, JAVA = 1, RUST = 2, EAGER_JAVA = 3;
    private final MethodHandle runs;

    private CollisionRustTrial(SymbolLookup library) {
        runs = Linker.nativeLinker().downcallHandle(library.findOrThrow("yiche_trial_section_runs"),
                FunctionDescriptor.of(JAVA_INT, JAVA_INT, JAVA_INT, ADDRESS), Linker.Option.critical(true));
    }

    public static void run(SymbolLookup symbols) {
        var trial = new CollisionRustTrial(symbols);
        trial.equivalence();
        var large = new Box(-97, -5, -111, 192, 80, 192);
        var medium = new Box(-33, 90, -34, 68, 18, 68);
        trial.bench("small-air", new Box(-5, 65, 31, 12, 8, 16), (x,y,z) -> true, false, 128);
        trial.bench("medium-air", medium, (x,y,z) -> true, false, 8);
        trial.bench("large-air", large, (x,y,z) -> true, false, 1);
        trial.bench("islands", large, (x,y,z) -> Math.floorMod(x * 13 + y * 7 + z * 11, 83) != 0, false, 1);
        trial.bench("near-ground", medium, (x,y,z) -> y >= 6, false, 1);
        trial.bench("solid", medium, (x,y,z) -> false, false, 1);
        trial.bench("early", large, (x,y,z) -> false, true, 256);
    }

    private void bench(String id, Box box, WarshipCollisionCursor.EmptySection empty, boolean early, int reps) {
        TrialBench.compare("ship-old-" + id, reps, () -> scan(box,empty,early,OLD), () -> scan(box,empty,early,RUST));
        TrialBench.compare("ship-plan-" + id, reps, () -> scan(box,empty,early,JAVA), () -> scan(box,empty,early,RUST));
        TrialBench.compare("ship-eager-" + id, reps, () -> scan(box,empty,early,EAGER_JAVA), () -> scan(box,empty,early,RUST));
    }

    private long scan(Box box, WarshipCollisionCursor.EmptySection empty, boolean early, int mode) {
        Cursor3D cursor = create(box, empty, mode);
        // Keep HotSpot's type profiles independent; the game never mixes all three at a call site.
        return switch (mode) {
            case OLD -> scanOld((Legacy)cursor, early);
            case JAVA -> scanJava((WarshipCollisionCursor)cursor, early);
            default -> scanNative((Runs)cursor, early);
        };
    }

    private static long scanOld(Legacy cursor, boolean early) {
        long sum = 0;
        while (cursor.advance()) {
            sum = 31 * sum + cursor.nextX() * 37 + cursor.nextY() * 17 + cursor.nextZ() + cursor.getNextType();
            if (early) break;
        }
        return sum;
    }

    private static long scanJava(WarshipCollisionCursor cursor, boolean early) {
        long sum = 0;
        while (cursor.advance()) {
            sum = 31 * sum + cursor.nextX() * 37 + cursor.nextY() * 17 + cursor.nextZ() + cursor.getNextType();
            if (early) break;
        }
        return sum;
    }

    private static long scanNative(Runs cursor, boolean early) {
        long sum = 0;
        while (cursor.advance()) {
            sum = 31 * sum + cursor.nextX() * 37 + cursor.nextY() * 17 + cursor.nextZ() + cursor.getNextType();
            if (early) break;
        }
        return sum;
    }

    private Cursor3D create(Box b, WarshipCollisionCursor.EmptySection probe, int mode) {
        if (mode == RUST) return new Runs(b, probe, runs);
        if (mode == EAGER_JAVA) return new Runs(b, probe, null);
        if (mode == JAVA) return new WarshipCollisionCursor(b.x,b.y,b.z,b.x+b.w-1,b.y+b.h-1,b.z+b.d-1,probe);
        var cache = new Long2ByteOpenHashMap();
        return new Legacy(b.x, b.y, b.z, b.x+b.w-1, b.y+b.h-1, b.z+b.d-1,
                (x,y,z) -> {
                    long key = SectionPos.asLong(x,y,z);
                    byte known = cache.get(key);
                    if (known != 0) return known == 1;
                    boolean empty = probe.test(x,y,z);
                    cache.put(key, (byte)(empty ? 1 : 2));
                    return empty;
                });
    }

    private void equivalence() {
        Random rng = new Random(194);
        for (int t=0; t<220; t++) {
            int salt = rng.nextInt();
            var box = new Box(rng.nextInt(100)-60, rng.nextInt(50)-30, rng.nextInt(60)-50,
                    1+rng.nextInt(73), 1+rng.nextInt(32), 1+rng.nextInt(46));
            WarshipCollisionCursor.EmptySection empty = (x,y,z) -> ((x*13+y*7+z*11+salt)&7)<5;
            var original = create(box,empty,OLD);
            var java = create(box,empty,JAVA);
            var eager = create(box,empty,EAGER_JAVA);
            var rust = create(box,empty,RUST);
            while (original.advance()) {
                same(original, java);
                same(original, eager);
                same(original, rust);
            }
            if (java.advance() || eager.advance() || rust.advance() || rust.advance()) throw new AssertionError("collision cursor exhaustion");
        }
        System.out.println("PASS: collision traversal and boundary types in 220 signed volumes");
    }

    /** 1.1.193 baseline, including the per-scan hash table in create(). */
    private static final class Legacy extends Cursor3D {
        private final int minX, minY, minZ, maxX, maxY, maxZ;
        private final WarshipCollisionCursor.EmptySection empty;
        private int x, y, z;
        private boolean started, finished;
        private int sectionX=Integer.MIN_VALUE,sectionY,sectionZ;
        private boolean sectionEmpty;
        Legacy(int x0, int y0, int z0, int x1, int y1, int z1, WarshipCollisionCursor.EmptySection empty) {
            super(x0,y0,z0,x1,y1,z1);
            minX=x0;minY=y0;minZ=z0;maxX=x1;maxY=y1;maxZ=z1;this.empty=empty;
            x=x0;y=y0;z=z0;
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

    private static final class Runs extends Cursor3D {
        private final Box b;
        private final int x1, y1, z1, columns, rows;
        private final WarshipCollisionCursor.EmptySection probe;
        private final MethodHandle rust;
        private final byte[] plans;
        private int x, y, z, right;
        Runs(Box b, WarshipCollisionCursor.EmptySection probe, MethodHandle rust) {
            super(b.x,b.y,b.z,b.x+b.w-1,b.y+b.h-1,b.z+b.d-1);
            this.b=b;
            this.probe=probe;
            this.rust=rust;
            x=b.x-1; y=b.y; z=b.z;
            x1=b.x+b.w-1; y1=b.y+b.h-1; z1=b.z+b.d-1; right=x;
            columns=(x1>>4)-(b.x>>4)+1;
            rows=(y1>>4)-(b.y>>4)+1;
            plans=new byte[columns*rows*((z1>>4)-(b.z>>4)+1)];
        }

        private void fill(int base) {
            int mask=0;
            for (int i=0; i<columns; i++)
                if (!probe.test((b.x>>4)+i,y>>4,z>>4)) mask |= 1<<i;
            if (rust==null) {
                int n=0;
                for (int i=columns-1; i>=0; i--) {
                    n=(mask & (1<<i))==0 ? Math.min(0,n)-1 : Math.max(0,n)+1;
                    plans[base+i]=(byte)n;
                }
                return;
            }
            try {
                MemorySegment out=MemorySegment.ofArray(plans).asSlice(base,columns);
                int status=(int)rust.invokeExact(mask,columns,out);
                if (status!=0) throw new AssertionError(status);
            } catch (Throwable failure) { throw new AssertionError(failure); }
        }

        @Override public boolean advance() {
            if (z>z1) return false;
            if (++x<=right) return true;
            while (true) {
                if (x>x1) {x=b.x; y++;}
                if (y>y1) {y=b.y; z++;}
                if (z>z1) return false;
                int base=(((z>>4)-(b.z>>4))*rows+(y>>4)-(b.y>>4))*columns;
                if (plans[base]==0) fill(base);
                int n=plans[base+(x>>4)-(b.x>>4)];
                right=Math.min(x1,(((x>>4)+Math.abs(n))<<4)-1);
                if (n>0) return true;
                if (x==b.x && right==x1) y=Math.min(y1,y|15);
                x=right+1;
            }
        }
        @Override public int nextX(){return x;}
        @Override public int nextY(){return y;}
        @Override public int nextZ(){return z;}
        @Override public int getNextType(){
            return (x==b.x||x==x1?1:0)+(y==b.y||y==y1?1:0)+(z==b.z||z==z1?1:0);
        }
    }

    private static void same(Cursor3D original, Cursor3D other) {
        if (!other.advance() || original.nextX()!=other.nextX() || original.nextY()!=other.nextY()
                || original.nextZ()!=other.nextZ() || original.getNextType()!=other.getNextType())
            throw new AssertionError("collision candidate order");
    }
}
