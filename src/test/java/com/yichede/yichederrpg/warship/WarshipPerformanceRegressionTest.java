package com.yichede.yichederrpg.warship;

import com.yichede.yichederrpg.warship.network.RequestWarshipStructurePacket;
import com.yichede.yichederrpg.warship.network.SyncWarshipStructurePacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Cursor3D;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.BlockCollisions;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import java.nio.file.*;
import java.util.*;
import static com.yichede.yichederrpg.warship.MaintenanceRegressionTest.require;

/** Production helper equivalence and work counts, not live TPS/FPS or multiplayer acceptance. */
final class WarshipPerformanceRegressionTest {
    static void run() throws Exception {
        Random random=new Random(186);
        for(int trial=0;trial<150;trial++) {
            int x0=random.nextInt(81)-40,y0=random.nextInt(65)-32,z0=random.nextInt(81)-40;
            int x1=x0+random.nextInt(45),y1=y0+random.nextInt(40),z1=z0+random.nextInt(45);
            Set<Long> empty=new HashSet<>();
            for(int x=x0>>4;x<=x1>>4;x++)for(int y=y0>>4;y<=y1>>4;y++)for(int z=z0>>4;z<=z1>>4;z++)
                if(random.nextBoolean())empty.add(SectionPos.asLong(x,y,z));
            Cursor3D original=new Cursor3D(x0,y0,z0,x1,y1,z1);
            var fast=new WarshipCollisionCursor(x0,y0,z0,x1,y1,z1,(x,y,z)->empty.contains(SectionPos.asLong(x,y,z)));
            while(original.advance()) {
                if(empty.contains(SectionPos.asLong(original.nextX()>>4,original.nextY()>>4,original.nextZ()>>4)))continue;
                require(fast.advance(),"optimized cursor has every nonempty-section cell");
                require(original.nextX()==fast.nextX()&&original.nextY()==fast.nextY()&&original.nextZ()==fast.nextZ()
                        &&original.getNextType()==fast.getNextType(),"native collision order/boundary type, including negative coordinates");
            }
            require(!fast.advance()&&!fast.advance(),"cursor exhaustion stable");
        }
        int[] runs={0};
        var emptyScan=new WarshipCollisionCursor(0,0,0,191,79,191,(x,y,z)->{runs[0]++;return true;});
        require(!emptyScan.advance()&&runs[0]==12*5*12,"192x80x192 visits each section exactly once");
        runs[0]=0;
        var early=new WarshipCollisionCursor(-4,-2,0,191,79,191,(x,y,z)->{runs[0]++;return false;});
        require(early.advance()&&early.nextX()==-4&&runs[0]==1,"early hit does not probe later sections");
        runs[0]=0;
        var prefix=new WarshipCollisionCursor(-17,-2,0,191,79,191,(x,y,z)->{runs[0]++;return x<0;});
        require(prefix.advance()&&prefix.nextX()==0&&runs[0]==3,"empty prefix stops at first occupied section");
        for (int width : new int[]{127,128}) {
            runs[0]=0;
            var wide=new WarshipCollisionCursor(-16,0,0,16*(width-1)-1,2,1,(x,y,z)->{runs[0]++;return true;});
            require(!wide.advance()&&runs[0]==width,"signed span limit and oversized fallback");
        }
        BlockCollisions.class.getDeclaredConstructor(CollisionGetter.class,CollisionContext.class,AABB.class,boolean.class,java.util.function.BiFunction.class);
        require(BlockCollisions.class.getDeclaredField("cursor").getType()==Cursor3D.class,"exact 26.4.1 mixin target field");
        nativeCollisionShapes(random);
        for(int trial=0;trial<1200;trial++) {
            Set<BlockPos> hull=new HashSet<>(Set.of(BlockPos.ZERO));
            List<BlockPos> order=new ArrayList<>(hull);
            for(int i=0;i<100;i++){
                BlockPos p=order.get(random.nextInt(order.size())).relative(Direction.values()[random.nextInt(6)]);
                if(hull.add(p))order.add(p);
            }
            Set<BlockPos> addition=new HashSet<>();
            for(int i=0;i<1+random.nextInt(30);i++)addition.add(new BlockPos(random.nextInt(13)-6,random.nextInt(13)-6,random.nextInt(13)-6));
            Set<BlockPos> all=new HashSet<>(hull);all.addAll(addition);
            require(WarshipRefitRules.additionsConnected(hull,addition)==WarshipRefitRules.connected(all,BlockPos.ZERO),"local addition proof equals complete flood fill");
        }
        for(int size:new int[]{8192,32768}) {
            Set<BlockPos> hull=new HashSet<>();
            for(int x=0;x<32;x++)for(int y=0;y<size/1024;y++)for(int z=0;z<32;z++)hull.add(new BlockPos(x,y,z));
            int[] probes={0};
            Set<BlockPos> counted=new AbstractSet<>() {
                public int size(){return hull.size();} public Iterator<BlockPos> iterator(){throw new AssertionError("addition must not traverse existing hull");}
                public boolean contains(Object pos){probes[0]++;return hull.contains(pos);}
            };
            require(WarshipRefitRules.additionsConnected(counted,Set.of(new BlockPos(32,0,0))),"single extension accepted "+size);
            require(probes[0]<16,"single addition work independent of existing hull size "+size);
        }
        Set<Long> halo=new HashSet<>();WarshipShadowTickets.addRequiredHalo(halo,-1,3);
        require(halo.size()==9&&halo.contains(ChunkPos.pack(-2,2))&&halo.contains(ChunkPos.pack(0,4)),"machine chunk and one-chunk neighbor halo retained");
        require(RequestWarshipStructurePacket.due(0,null)&&!RequestWarshipStructurePacket.due(19,0L)
                &&RequestWarshipStructurePacket.due(20,0L)&&RequestWarshipStructurePacket.due(0,20L),"server duplicate throttle and clock rollback");
        var blocks=new ArrayList<SyncWarshipStructurePacket.RenderBlock>();
        blocks.add(new SyncWarshipStructurePacket.RenderBlock(-1,0,0,1));
        var snapshot=new SyncWarshipStructurePacket(1,7,32,80,32,blocks);blocks.clear();
        require(snapshot.blocks().size()==1,"published full snapshot cannot change with source list");
        boolean immutable=false;try{snapshot.blocks().clear();}catch(UnsupportedOperationException expected){immutable=true;}
        require(immutable,"full snapshot immutable across viewers");
        String entity=Files.readString(Path.of("src/main/java/com/yichede/yichederrpg/warship/SpiritWarshipEntity.java"));
        require(entity.contains("move(MoverType.SELF, velocity)")&&entity.contains("validateRemoval(removal)")
                &&entity.contains("WarshipRefitRules.removalError"),"native movement and complete removal safeguards retained");
        String tickets=Files.readString(Path.of("src/main/java/com/yichede/yichederrpg/warship/WarshipShadowTickets.java"));
        require(tickets.contains("getChunkNow")&&tickets.contains("getFluidTicks().count()")&&tickets.contains("budget < 2")
                &&!tickets.contains("setBlock("),"prune bounded, nonloading and never deletes blocks");
        com.yichede.yichederrpg.warship.client.WarshipGeometryCacheTest.run();
        System.out.println("PASS: warship performance equivalence: 150 collision volumes, 1200 addition plans, 8192/32768 hull local work, immutable snapshots and native model geometry-key fallback. Offline only.");
    }

    private static void nativeCollisionShapes(Random random) throws Exception {
        var states=List.of(net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),
                net.minecraft.world.level.block.Blocks.STONE_SLAB.defaultBlockState(),
                net.minecraft.world.level.block.Blocks.OAK_FENCE.defaultBlockState(),
                net.minecraft.world.level.block.Blocks.STONE_STAIRS.defaultBlockState(),
                net.minecraft.world.level.block.Blocks.PISTON.defaultBlockState(),
                net.minecraft.world.level.block.Blocks.MOVING_PISTON.defaultBlockState(),
                net.minecraft.world.level.block.Blocks.WATER.defaultBlockState());
        Map<BlockPos,net.minecraft.world.level.block.state.BlockState> terrain=new HashMap<>();
        Set<Long> nonempty=new HashSet<>();
        for(int i=0;i<800;i++) {
            BlockPos pos=new BlockPos(random.nextInt(65)-32,random.nextInt(9)-4,random.nextInt(65)-32);
            terrain.put(pos,states.get(random.nextInt(states.size())));
            nonempty.add(SectionPos.asLong(pos.getX()>>4,pos.getY()>>4,pos.getZ()>>4));
        }
        CollisionGetter world=new CollisionGetter() {
            public net.minecraft.world.level.border.WorldBorder getWorldBorder(){return new net.minecraft.world.level.border.WorldBorder();}
            public net.minecraft.world.level.BlockGetter getChunkForCollisions(int x,int z){return this;}
            public List<net.minecraft.world.phys.shapes.VoxelShape> getEntityCollisions(net.minecraft.world.entity.Entity e,AABB box){return List.of();}
            public net.minecraft.world.level.block.entity.BlockEntity getBlockEntity(BlockPos pos){return null;}
            public net.minecraft.world.level.block.state.BlockState getBlockState(BlockPos pos){return terrain.getOrDefault(pos,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());}
            public net.minecraft.world.level.material.FluidState getFluidState(BlockPos pos){return getBlockState(pos).getFluidState();}
            public int getHeight(){return 512;}public int getMinY(){return -256;}
        };
        var field=BlockCollisions.class.getDeclaredField("cursor");field.setAccessible(true);
        for(int i=0;i<40;i++) {
            double x=random.nextInt(41)-20+.1,z=random.nextInt(41)-20+.1;
            AABB box=new AABB(x,-20,z,x+20,20,z+20);
            var original=new BlockCollisions<net.minecraft.world.phys.shapes.VoxelShape>(world,CollisionContext.empty(),box,false,(p,s)->s);
            var fast=new BlockCollisions<net.minecraft.world.phys.shapes.VoxelShape>(world,CollisionContext.empty(),box,false,(p,s)->s);
            field.set(fast,new WarshipCollisionCursor((int)Math.floor(box.minX-1.0E-7)-1,(int)Math.floor(box.minY-1.0E-7)-1,
                    (int)Math.floor(box.minZ-1.0E-7)-1,(int)Math.floor(box.maxX+1.0E-7)+1,
                    (int)Math.floor(box.maxY+1.0E-7)+1,(int)Math.floor(box.maxZ+1.0E-7)+1,
                    (sx,sy,sz)->!nonempty.contains(SectionPos.asLong(sx,sy,sz))));
            var before=new ArrayList<net.minecraft.world.phys.shapes.VoxelShape>();original.forEachRemaining(before::add);
            var after=new ArrayList<net.minecraft.world.phys.shapes.VoxelShape>();fast.forEachRemaining(after::add);
            require(before.stream().map(s->s.toAabbs()).toList().equals(after.stream().map(s->s.toAabbs()).toList()),
                    "actual native shapes/order retained for solids, slabs, fences, stairs, piston and fluid states");
            for(Direction.Axis axis:Direction.Axis.values())for(double movement:new double[]{-2,-.1,.1,2})
                require(net.minecraft.world.phys.shapes.Shapes.collide(axis,box,before,movement)
                        ==net.minecraft.world.phys.shapes.Shapes.collide(axis,box,after,movement),"native movement clipping identical");
        }
    }
}
