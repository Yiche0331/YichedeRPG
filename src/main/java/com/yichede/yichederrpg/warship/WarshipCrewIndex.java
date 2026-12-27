package com.yichede.yichederrpg.warship;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import java.util.*;

/** Main-thread broad phase. Exact per-tick deck tests and carry remain in WarshipEvents. */
public final class WarshipCrewIndex {
    private record Cells(int x0,int z0,int x1,int z1) {}
    private static final Map<Level,Map<Long,Set<SpiritWarshipEntity>>> GRID=new IdentityHashMap<>();
    private static final Map<SpiritWarshipEntity,Cells> MEMBERS=new IdentityHashMap<>();
    private static final Map<ServerPlayer,SpiritWarshipEntity> CURRENT=new WeakHashMap<>();
    private static final Set<SpiritWarshipEntity> DIRTY=Collections.newSetFromMap(new IdentityHashMap<>());
    private WarshipCrewIndex() {}
    public static void clear(){GRID.clear();MEMBERS.clear();CURRENT.clear();DIRTY.clear();}
    public static void invalidate(SpiritWarshipEntity ship){if(!ship.level().isClientSide())DIRTY.add(ship);}
    public static void leave(ServerPlayer player){CURRENT.remove(player);}
    public static void aboard(ServerPlayer player,SpiritWarshipEntity ship){CURRENT.put(player,ship);}
    public static void remove(SpiritWarshipEntity ship) {
        DIRTY.remove(ship);
        Cells old=MEMBERS.remove(ship);var grid=GRID.get(ship.level());
        if(old!=null&&grid!=null)visit(old,key->{var bucket=grid.get(key);if(bucket!=null){bucket.remove(ship);if(bucket.isEmpty())grid.remove(key);}});
        CURRENT.values().removeIf(value->value==ship);
        if(grid!=null&&grid.isEmpty())GRID.remove(ship.level());
    }
    public static void update(SpiritWarshipEntity ship) {
        DIRTY.remove(ship);
        if(ship.level().isClientSide()||ship.isRemoved())return;
        var b=ship.hullBounds();
        // Rotation-independent envelope includes both previous and current positions, also after asymmetric expansion.
        double rx=Math.max(Math.abs(b.minX()-ship.shipWidth()/2.0),Math.abs(b.maxX()+1-ship.shipWidth()/2.0))+3;
        double rz=Math.max(Math.abs(b.minZ()-ship.shipDepth()/2.0),Math.abs(b.maxZ()+1-ship.shipDepth()/2.0))+3;
        double radius=Math.hypot(rx,rz);var move=ship.lastShipMovement();
        Cells cells=new Cells(cell(Math.min(ship.getX(),ship.getX()-move.x)-radius),cell(Math.min(ship.getZ(),ship.getZ()-move.z)-radius),
                cell(Math.max(ship.getX(),ship.getX()-move.x)+radius),cell(Math.max(ship.getZ(),ship.getZ()-move.z)+radius));
        if(cells.equals(MEMBERS.get(ship)))return;
        remove(ship);MEMBERS.put(ship,cells);
        var grid=GRID.computeIfAbsent(ship.level(),ignored->new HashMap<>());
        visit(cells,key->grid.computeIfAbsent(key,ignored->Collections.newSetFromMap(new IdentityHashMap<>())).add(ship));
    }
    public static List<SpiritWarshipEntity> candidates(ServerPlayer player,AABB legacySearch) {
        for(var ship:List.copyOf(DIRTY))update(ship);
        var grid=GRID.get(player.level());if(grid==null)return List.of();
        var bucket=grid.get(ChunkPos.pack(cell(player.getX()),cell(player.getZ())));
        if(bucket==null)return List.of();
        SpiritWarshipEntity cached=CURRENT.get(player);
        if(bucket.size()==1&&cached!=null&&bucket.contains(cached)&&!cached.isRemoved()
                &&cached.level()==player.level()&&cached.getBoundingBox().intersects(legacySearch))return List.of(cached);
        var candidates=bucket.stream().filter(ship->!ship.isRemoved()&&player.level().getEntity(ship.getId())==ship
                &&ship.getBoundingBox().intersects(legacySearch)).toList();
        // Overlapping ships retain the native query's tie order, not hash-map iteration order.
        return candidates.size()>1?player.level().getEntitiesOfClass(SpiritWarshipEntity.class,legacySearch):candidates;
    }
    private static int cell(double coordinate){return (int)Math.floor(coordinate/64.0);}
    private static void visit(Cells cells,java.util.function.LongConsumer action){
        for(int x=cells.x0;x<=cells.x1;x++)for(int z=cells.z0;z<=cells.z1;z++)action.accept(ChunkPos.pack(x,z));
    }
}
