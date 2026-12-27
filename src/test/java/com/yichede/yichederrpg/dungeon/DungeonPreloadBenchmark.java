package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.dungeon.DungeonManager.DungeonType;
import com.yichede.yichederrpg.warship.MaintenanceRegressionTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.feature.EndSpikeFeature;
import net.minecraft.world.level.levelgen.feature.EndSpikeFeature.EndSpike;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.IntFunction;

import static com.yichede.yichederrpg.dungeon.DungeonFootprintTest.require;

/** Offline, synthetic chunk latencies. Reflectively audit the reference masks against the
 * optional local 1.1.195 binary. No Minecraft client, level, server, chunk IO, or real block writes. */
public final class DungeonPreloadBenchmark {
    private static volatile List<?> sink;
    private static final Map<DungeonType, MethodHandle> BASELINE = new HashMap<>();
    private static final int LONG_LIVED = 1_000_000;
    private static final int WORLD_BOTTOM = -80; // dungeon_end.json
    private static final BlockPos END = DragonArena.entry(BlockPos.ZERO);

    private static DungeonFootprints.Plan entry(DungeonType type, BlockPos p, boolean prepared) {
        var base = DungeonFootprints.entry(type,p,prepared);
        return type == DungeonType.END ? DungeonFootprints.withDragon(base,DragonArena.at(195,0,0)) : base;
    }

    public static void main(String[] args) throws Exception {
        MaintenanceRegressionTest.bootstrapRegistries();
        var hook = MappedRegistry.class.getDeclaredMethod("unfreeze", boolean.class);
        hook.setAccessible(true);
        hook.invoke(BuiltInRegistries.BLOCK, false);
        DungeonTemplateTest.registerHerbs();
        com.yichede.yichederrpg.warship.DungeonTerrainRemakeRegressionTest.registerEventCore();
        auditReference();
        var spikes = spikes();
        System.out.println("END bottom " + DimensionType.MIN_Y + " -> " + WORLD_BOTTOM + " spikes=" + spikes.size());
        for (var type : DungeonType.values()) compare(type, spikes);
        for (boolean dedicated : new boolean[]{false, true}) {
            int oldTotal = 0, newTotal = 0;
            for (int i = 0; i < 256; i++) {
                int x = (i & 15) - 4096, z = (i >> 4) + 4096;
                var old = BudgetedTerrainWork.chunks(x,z,28);
                var mask = DungeonFootprints.encounter(x,z,true,dedicated);
                require(old.containsAll(mask), "cave mask outside baseline");
                oldTotal += old.size();
                newTotal += mask.size();
            }
            System.out.printf("CAVE_EVENT dedicated=%s alignments=256 total=%d->%d%n", dedicated, oldTotal, newTotal);
        }
        for (boolean warm : new boolean[]{false, true}) for (int latency : new int[]{1, 5, 20}) {
            var old = new Replay(false, latency, LONG_LIVED, false, 25_000_000).survey(warm);
            var current = new Replay(true, latency, LONG_LIVED, false, 25_000_000).survey(warm);
            require(old.digest == current.digest && current.steps == 25 && current.ticks <= old.ticks, "outer support");
            System.out.printf("SURVEY warm=%s d=%d %s -> %s%n", warm, latency, old.row(), current.row());
        }
        for(boolean revised:new boolean[]{false,true}) {
            teams(revised,25_000_000L,5,LONG_LIVED,false);
            teams(revised,25_000_000L,5,60,false);
            teams(revised,46_000_000L,5,60,true);
        }
        for (var type : List.of(DungeonType.PLAINS, DungeonType.HERB_REALM, DungeonType.ANCIENT_CAVE)) measure(type);
        System.out.println("PASS dungeon preparation replay; no MC IO, world writes, actual registration, selection or teleport");
    }

    @SuppressWarnings("unchecked")
    private static List<EndSpike> spikes() throws Exception {
        var field = EndSpikeFeature.class.getDeclaredField("SPIKE_CACHE");
        field.setAccessible(true);
        return ((com.google.common.cache.LoadingCache<Long,List<EndSpike>>) field.get(null)).getUnchecked(195L);
    }

    private static List<ChunkPos> legacy(DungeonType type, BlockPos p, boolean prepared) {
        int x = p.getX(), z = p.getZ();
        if (prepared && type != DungeonType.ANCIENT_CAVE) {
            var neighbors = new ArrayList<ChunkPos>();
            neighbors.add(new ChunkPos(x>>4, z>>4));
            for (int a=-1; a<=1; a++) for (int b=-1; b<=1; b++)
                if (a!=0 || b!=0) neighbors.add(new ChunkPos((x>>4)+a, (z>>4)+b));
            return neighbors;
        }
        return switch(type) {
            case END -> box(x-23,z-9,x+7,z+9);
            case HERB_REALM -> box(x-64,z-16,x+64,z+196);
            case ANCIENT_CAVE -> box(x-24,z-16,x+24,z+48);
            default -> box(x-23,z-23,x+23,z+23);
        };
    }
    private static List<ChunkPos> box(int left,int top,int right,int bottom) {
        var ordered = new LinkedHashSet<ChunkPos>();
        for(int x=left>>4;x<=right>>4;x++) for(int z=top>>4;z<=bottom>>4;z++) ordered.add(new ChunkPos(x,z));
        return new ArrayList<>(ordered);
    }

    private static void auditReference() throws Exception {
        String file = System.getProperty("test.baselineJar");
        if (file == null) {
            System.out.println("Using frozen 1.1.195 masks; -PbaselineJar=... enables an additional binary audit.");
            return;
        }
        String name = DungeonManager.class.getName();
        try (var loader = new URLClassLoader(new URL[]{Path.of(file).toUri().toURL()}, DungeonManager.class.getClassLoader()) {
            @Override protected Class<?> loadClass(String requested, boolean resolve) throws ClassNotFoundException {
                if (!requested.equals(name) && !requested.startsWith(name + "$")) return super.loadClass(requested,resolve);
                var found = findLoadedClass(requested);
                if (found == null) found = findClass(requested);
                if (resolve) resolveClass(found);
                return found;
            }
        }) {
            var original = loader.loadClass(name);
            var typeClass = loader.loadClass(name + "$DungeonType");
            var point = loader.loadClass(name + "$ChunkCoord");
            var ctor = point.getDeclaredConstructor(int.class, int.class);
            ctor.setAccessible(true);
            int checked = 0;
            for (var method : List.of("createSpawnPreloadChunks","createPreparedEntryPreloadChunks","createEndArenaPreloadChunks")) {
                boolean arena = method.equals("createEndArenaPreloadChunks");
                var m = arena ? original.getDeclaredMethod(method) : original.getDeclaredMethod(method,typeClass,BlockPos.class);
                m.setAccessible(true);
                for (Object t : typeClass.getEnumConstants()) {
                    DungeonType type = DungeonType.valueOf(t.toString());
                    if (arena && type != DungeonType.END) continue;
                    if (method.equals("createSpawnPreloadChunks"))
                        BASELINE.put(type, MethodHandles.lookup().unreflect(m).bindTo(t));
                    for (int i=0;i<(arena?1:256);i++) {
                        var p = new BlockPos(-4096+(i&15),80,4096+(i>>4));
                        var expected = arena ? box(-146,-146,146,146) : legacy(type,p,method.contains("Prepared"));
                        var actual = (List<?>) (arena ? m.invoke(null) : m.invoke(null,t,p));
                        require(actual.size()==expected.size(),"legacy size");
                        for(int j=0;j<expected.size();j++) {
                            var cp=expected.get(j);
                            require(ctor.newInstance(cp.x(),cp.z()).equals(actual.get(j)),"legacy order");
                        }
                        checked++;
                    }
                }
            }
            System.out.println("PASS reference JAR: "+checked+" ordered 1.1.195 lists");
        }
    }

    private record Result(int ticks,int requests,int cold,int misses,int renewals,int peak,long steps,long digest) {
        String row() { return ticks+"/"+requests+"/"+cold+"/"+misses+"/"+renewals+"/"+peak+"/"+steps; }
    }
    private record Loading(ChunkPos position, int done, CompletableFuture<Object> future) {}
    private static final class Replay implements TerrainWindow.Access {
        final int delay, lifetime, stride, cap, editCap;
        final boolean revised, pool;
        final long nanos;
        final List<Loading> pending = new ArrayList<>(4);
        final Map<ChunkPos,Integer> expiry = new HashMap<>();
        TerrainTickBudget budget;
        TerrainWindow window;
        int tick, requests, cold, misses, renewals, peak;
        long steps, digest;

        Replay(boolean revised,int delay,int lifetime,boolean pool,long nanos) {
            this.revised=revised; this.pool=pool; this.delay=delay; this.lifetime=lifetime; this.nanos=nanos;
            cap=pool?2:4; editCap=pool?180:700; stride=pool && nanos>22_000_000?3:1;
        }
        void turn() {
            tick+=stride;
            if(tick>500_000) throw new AssertionError("stalled");
            budget=new TerrainTickBudget(nanos,false,false);
            pending.removeIf(load -> {
                if (load.done>tick) return false;
                load.future.complete(null);
                return true;
            });
        }

        @Override public CompletableFuture<?> request(ChunkPos p) {
            if(!budget.requestPreparationChunk(pending.size(),4))return null;
            requests++;
            boolean resident=loaded(p);
            expiry.put(p,tick+lifetime);
            if(resident)return CompletableFuture.completedFuture(null);
            cold++;
            var f=new CompletableFuture<Object>();
            pending.add(new Loading(p,tick+delay,f));
            peak=Math.max(peak,pending.size());
            require(pending.size()<=cap,"in flight");
            return f;
        }
        @Override public CompletableFuture<?> recover(ChunkPos p) {
            var result=request(p);
            if(result!=null)misses++;
            return result;
        }
        void buildTurn(){
            do turn();while(window!=null && !window.readyAfterPause(this,tick,cap));
        }
        @Override public void renew(ChunkPos p) {
            require(loaded(p),"no renewal of cold chunk");
            renewals++;
            expiry.put(p,tick+lifetime);
        }
        @Override public boolean loaded(ChunkPos p) {
            if(expiry.getOrDefault(p,0)<=tick)return false;
            for(var task:pending)if(task.position.equals(p))return false;
            return true;
        }
        void preload(DungeonFootprints.Plan plan) {
            window=new TerrainWindow(plan);
            do turn(); while(!window.advance(this,tick,cap));
        }
        void old(List<ChunkPos> list) {
            List<CompletableFuture<?>> active=new ArrayList<>();
            int n=0;
            do {
                turn();
                active.removeIf(CompletableFuture::isDone);
                while(n<list.size() && active.size()<cap) {
                    var future=request(list.get(n));
                    if(future==null)break;
                    active.add(future);n++;
                }
            }while(n<list.size() || !active.isEmpty());
        }
        boolean ready(ChunkPos p) {
            if (loaded(p))return true;
            if(pending.isEmpty()) {
                if(request(p)!=null)misses++;
            }
            return false;
        }

        void edits(List<? extends DungeonTemplate.Edit> edits) {
            int index=0;
            while(index<edits.size()) {
                buildTurn();
                int allowed=budget.claimPreparation(Math.min(editCap,edits.size()-index));
                int start=index, end=index+allowed;
                while(index<end) {
                    var e=edits.get(index);
                    var pos=e.pos();
                    if(!ready(new ChunkPos(pos.getX()>>4,pos.getZ()>>4)))break;
                    index++;steps++;
                    digest=31*digest+pos.asLong()+e.flags();
                }
                if(window!=null)window.advanced(index-start);
            }
        }

        void island(List<EndSpike> spikes,boolean boundedY) {
            turn(); // ClearEndArenaTask
            if(!revised)old(box(-146,-146,146,146));
            int left=0;
            for (int baseX = -128; baseX < 128; baseX += 16) {
                for (int x=Math.max(-122,baseX);x<=Math.min(122,baseX+15);x++)
                    for (int z=-122;z<=122;z++) {
                        int square=x*x+z*z;
                        if (square>122*122)continue;
                        double k=Math.sqrt(square)/122;
                        int floor=60-(int)Math.round(k*k*22)-5;
                        left=column(x,z,floor,76,left);
                    }
            }
            for (var spike:spikes) {
                int cx=spike.getCenterX(),cz=spike.getCenterZ(),r=spike.getRadius();
                left=0;
                for(int x=cx-r;x<=cx+r;x++)for(int z=cz-r;z<=cz+r;z++)
                    left=column(x,z,boundedY?WORLD_BOTTOM:DimensionType.MIN_Y,spike.getHeight()+10,left);
                buildTurn();
                if (spike.isGuarded()) {
                    int used=0;
                    for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)for(int y=0;y<=3;y++){
                        if(Math.abs(x)!=2 && Math.abs(z)!=2 && y!=3)continue;
                        while(!ready(new ChunkPos((cx+x)>>4,(cz+z)>>4)))buildTurn();
                        used++;
                    }
                    require(budget.claimPreparation(used)==used,"cage cap");
                    steps+=used;
                }
                while(!ready(new ChunkPos(cx>>4,cz>>4)))turn();
                require(budget.claimPreparation(2)==2,"crystal cap");
                steps+=2;
            }
        }
        int column(int x,int z,int low,int high,int left) {
            var chunk=new ChunkPos(x>>4,z>>4);
            int count=high-low+1;
            // Hash the in-world part only: lower coordinates cannot be written.
            digest=31*digest+BlockPos.asLong(x, Math.max(WORLD_BOTTOM, low), z)*61L+high;
            while(count>0){
                if(left==0) {buildTurn();left=budget.claimPreparation(700);}
                if(!ready(chunk)){left=0;continue;}
                int take=Math.min(left,count);
                steps+=take;count-=take;left-=take;
            }
            return left;
        }

        Result survey(boolean warm) {
            // The center already passed its surface test. As in EndOuterSupportScan, check
            // the first support point in the same turn that the last survey future settles.
            int x = -4096, z = 4096;
            var plan = DungeonFootprints.outerSupport(x,z);
            expiry.put(new ChunkPos(x >> 4, z >> 4), lifetime);
            if (warm) for (var cp : plan.chunks()) expiry.put(cp, lifetime);
            if (revised) preload(plan); else turn();
            for (int i = -8; i <= 8; i += 4) for (int j = -8; j <= 8; j += 4) {
                if (steps != 0) buildTurn();
                var cp = new ChunkPos((x + i) >> 4, (z + j) >> 4);
                while (!ready(cp)) buildTurn();
                digest = digest * 31 + BlockPos.asLong(x+i, 80, z+j);
                steps++;
            }
            return new Result(tick,requests,cold,misses,renewals,peak,steps,digest);
        }

        Result prepared(DungeonType type) {
            var p=type==DungeonType.END?END:new BlockPos(-4096,80,4096);
            if(revised)preload(entry(type,p,true));else old(legacy(type,p,true));
            if(type==DungeonType.HERB_REALM){
                var boss=HerbRealmDungeon.arenaFloorCenter(p);
                waitFor(box(boss.getX()-2,boss.getZ()-2,boss.getX()+2,boss.getZ()+2));
            } else if(type==DungeonType.END) {
                waitFor(List.of(new ChunkPos(0,0),new ChunkPos(p.getX()>>4,p.getZ()>>4)));
            }
            buildTurn(); // registration
            waitFor(box(p.getX()-1,p.getZ()-1,p.getX()+1,p.getZ()+1));
            return new Result(tick,requests,cold,misses,renewals,peak,steps,digest);
        }
        void waitFor(List<ChunkPos> needed) {
            do {
                buildTurn();
                boolean ok=true;
                for (var cp:needed)if(!ready(cp)){ok=false;break;}
                if(ok)return;
            }while(true);
        }
        Result run(DungeonType type,List<EndSpike> spikes,boolean boundedY) {
            var p=type==DungeonType.END?END:new BlockPos(-4096,80,4096);
            if(!revised)old(legacy(type,p,false));
            // Only the legacy build wrote the island from the server preparation queue.
            // Current chunk generation is measured separately, not priced as block edits.
            if(type==DungeonType.END && !revised)island(spikes,boundedY);
            if(revised)preload(entry(type,p,false));
            edits(DungeonSpawnPlatformLayout.create(type,p));
            if(type==DungeonType.HERB_REALM)edits(HerbRealmDungeon.createPreparationEdits(p,new Random(195)));
            if(type==DungeonType.ANCIENT_CAVE)edits(AncientCaveArenaLayout.createPlacements(AncientCaveArenaLayout.centerForSpawn(p)));
            if(!pool && type == DungeonType.END)
                waitFor(List.of(new ChunkPos(0,0),new ChunkPos(p.getX()>>4,p.getZ()>>4)));
            if(!pool && type == DungeonType.HERB_REALM) {
                var boss=HerbRealmDungeon.arenaFloorCenter(p);
                waitFor(box(boss.getX()-2,boss.getZ()-2,boss.getX()+2,boss.getZ()+2));
            }
            return new Result(tick,requests,cold,misses,renewals,peak,steps,digest);
        }
    }

    private static void compare(DungeonType type,List<EndSpike> spikes) {
        BlockPos p=type==DungeonType.END?END:new BlockPos(-4096,80,4096);
        var fresh=entry(type,p,false);
        var ready=entry(type,p,true);
        System.out.printf("PLAN %s spawn=%d->%d hot=%d prepared=%d->%d%n",type,legacy(type,p,false).size(),
                fresh.chunks().size(),fresh.hot(),legacy(type,p,true).size(),ready.chunks().size());
        for(int latency:new int[]{1,5,20}) {
            var a=new Replay(false,latency,LONG_LIVED,false,25_000_000).prepared(type);
            var b=new Replay(true,latency,LONG_LIVED,false,25_000_000).prepared(type);
            if (type == DungeonType.END)
                require(b.misses == 0 && b.requests <= ready.chunks().size(), "local activation footprint");
            else require(b.ticks <= a.ticks && b.requests <= a.requests && b.misses == 0, "slot regression: "+type);
            System.out.printf("PREPARED %s d=%d %s -> %s%n",type,latency,a.row(),b.row());
        }
        for(boolean pool:new boolean[]{false,true})for(int delay:new int[]{1,5,20})
            for(int keep:new int[]{LONG_LIVED,60}){
                var a=new Replay(false,delay,keep,pool,25_000_000).run(type,spikes,false);
                var b=new Replay(true,delay,keep,pool,25_000_000).run(type,spikes,true);
                if (type != DungeonType.END) require(a.digest==b.digest && a.steps==b.steps,"world work changed");
                require(b.ticks <= a.ticks && b.misses <= a.misses && b.requests <= a.requests, "preparation regression: "+type);
                String extra="";
                if(type==DungeonType.END) {
                    var c=new Replay(false,delay,keep,pool,25_000_000).run(type,spikes,true);
                    require(c.digest==a.digest && c.steps>b.steps,"legacy End work");
                    extra=" Y_ONLY="+c.row();
                }
                System.out.printf("TRACE %s %s d=%d keep=%d %s -> %s%s%n",type,pool?"POOL":"ENTRY",
                        delay,keep,a.row(),b.row(),extra);
            }
    }

    // A real queue of independent job cursors sharing one outstanding set. No future is
    // completed by the waiting job itself or cancelled when another job finishes.
    private static final class Team {
        final List<ChunkPos> mask;
        final List<CompletableFuture<?>> active = new ArrayList<>();
        final TerrainWindow window;
        final List<? extends DungeonTemplate.Edit> platform, plot;
        int preloaded, stage, offset;
        CompletableFuture<?> waiting;

        Team(int id, boolean revised) {
            var origin = new BlockPos(4096 * (id + 1), 80, -4096);
            var type = DungeonType.HERB_REALM;
            mask = legacy(type,origin,false);
            window = revised ? new TerrainWindow(DungeonFootprints.entry(type,origin,false)) : null;
            platform = DungeonSpawnPlatformLayout.create(type,origin);
            plot = HerbRealmDungeon.createPreparationEdits(origin,new Random(195 + id));
        }

        boolean turn(Replay r) {
            if (window != null && stage != 0 && !window.readyAfterPause(r,r.tick,4)) return false;
            if (stage == 0) {
                if (window != null) {
                    if(window.advance(r,r.tick,4))stage++;
                } else {
                    active.removeIf(CompletableFuture::isDone);
                    while(preloaded < mask.size() && active.size() < 4) {
                        var future = r.request(mask.get(preloaded));
                        if (future == null) break;
                        active.add(future);
                        preloaded++;
                    }
                    if (preloaded == mask.size() && active.isEmpty()) stage++;
                }
                return false;
            }
            var edits = stage == 1 ? platform : plot;
            int limit = r.budget.claimPreparation(Math.min(700,edits.size()-offset));
            if (waiting != null && !waiting.isDone()) return false;
            int first = offset;
            while (offset < first + limit) {
                var e = edits.get(offset);
                var chunk = new ChunkPos(e.pos().getX()>>4,e.pos().getZ()>>4);
                if (!r.loaded(chunk)) {
                    waiting=r.request(chunk);
                    if (waiting!=null) r.misses++;
                    break;
                }
                offset++;
                r.steps++;
            }
            if (window!=null)window.advanced(offset-first);
            if (offset==edits.size()) {
                offset=0;
                stage++;
            }
            return stage==3;
        }
    }

    private static void teams(boolean revised, long nanos, int latency, int lifetime, boolean pause) {
        Replay r = new Replay(revised,latency,lifetime,false,nanos);
        ArrayDeque<Team> queue = new ArrayDeque<>();
        for(int i=0;i<4;i++) queue.addLast(new Team(i,revised));
        int[] completed = new int[4];
        while(!queue.isEmpty()) {
            r.turn();
            if (pause && r.tick>600 && r.tick<=700)continue;
            // Safeguard an encounter slice and one request every fourth busy tick.
            if (nanos>35_000_000 && r.tick%4==0) r.budget = new TerrainTickBudget(nanos,true,true);
            var job = queue.removeFirst();
            if(job.turn(r))completed[3-queue.size()]=r.tick;
            else queue.addLast(job);
            require(r.budget.editsUsed() <= r.budget.limit() && r.peak <= 4,"global cap");
        }
        require(r.steps==4L*(741+55430) && r.pending.isEmpty(),"all four jobs finished");
        System.out.printf("TEAMS revised=%s ms=%d d=%d keep=%d pause=%s results=%s reloads=%d renewals=%d peak=%d%n",
                revised,nanos/1_000_000,latency,lifetime,pause,Arrays.toString(completed),r.misses,r.renewals,r.peak);
    }

    private static List<?> reference(DungeonType type, MethodHandle binary, BlockPos p) {
        if (binary == null) return legacy(type, p, false);
        try {
            return (List<?>) binary.invokeExact(p);
        } catch (Throwable error) {
            throw new AssertionError("Cannot time archived preload planner", error);
        }
    }

    private static void measure(DungeonType type) {
        var centers = new BlockPos[64];
        for(int i=0;i<centers.length;i++)centers[i]=new BlockPos(4096*(i+1),80,-4096*(i+1));
        for(var origin:centers) require(DungeonFootprints.entry(type,origin,false).equals(
                DungeonFootprints.buildUncached(type,origin,false)),"cache equivalence");
        int warm=60, rounds=121;
        var time=new double[3][rounds];
        var archived = BASELINE.get(type);
        IntFunction<List<?>> legacy=i->reference(type,archived,centers[i&63]);
        IntFunction<List<ChunkPos>> uncached=i->DungeonFootprints.buildUncached(type,centers[i&63],false).chunks();
        IntFunction<List<ChunkPos>> cached=i->DungeonFootprints.entry(type,centers[i&63],false).chunks();
        for(int r=0;r<rounds+warm;r++)for(int j=0;j<3;j++) {
            int mode=(j+r)%3;
            var fn=mode==0?legacy:mode==1?uncached:cached;
            int batch=mode==1?16:512;
            long start=System.nanoTime();
            for(int i=0;i<batch;i++) sink=fn.apply(i+r);
            long elapsed=System.nanoTime()-start;
            if(r>=warm)time[mode][r-warm]=elapsed/(1000.0*batch);
        }
        System.out.print("CPU "+type+" baseline="+(archived==null?"replay":"jar"));
        for(var a:time) {Arrays.sort(a);System.out.printf(Locale.ROOT," %.4f/%.4f",a[60],a[114]);}
        System.out.println();
    }
}
