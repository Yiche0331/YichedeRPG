package com.yichede.yichederrpg.dungeon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A walkable garden ruin; native blocks only, built by the existing budgeted dungeon edit queue. */
public final class HerbRealmArenaLayout {
    public static final int HALF_WIDTH = 26;
    public static final int FRONT = -18;
    public static final int BACK = 24;
    public static final int CEILING = 17;
    private HerbRealmArenaLayout() {}

    public static boolean inside(int x, int z) {
        return Math.abs(x) <= HALF_WIDTH && z >= FRONT && z <= BACK
                && Math.abs(x) + Math.abs(z - 3) <= 39;
    }

    private static final class Arena {
        static final DungeonTemplate<HerbRealmDungeon.Edit> TEMPLATE = new DungeonTemplate<>(
                buildEdits(BlockPos.ZERO), HerbRealmDungeon.Edit::new);
    }

    public static List<HerbRealmDungeon.Edit> createEdits(BlockPos floorCenter) {
        return Arena.TEMPLATE.at(floorCenter);
    }

    static List<HerbRealmDungeon.Edit> buildEdits(BlockPos floorCenter) {
        Map<BlockPos, BlockState> plan = new LinkedHashMap<>();
        for (int x = -HALF_WIDTH; x <= HALF_WIDTH; x++) for (int z = FRONT; z <= BACK; z++) {
            if (!inside(x, z)) continue;
            put(plan, x, -1, z, Blocks.BEDROCK);
            for (int y = 1; y < CEILING; y++) put(plan, x, y, z, Blocks.AIR);
            // Keep containment, but remove the oppressive solid bedrock roof from the view.
            put(plan, x, CEILING, z, Blocks.BARRIER);
            boolean edge = !inside(x-1,z) || !inside(x+1,z) || !inside(x,z-1) || !inside(x,z+1);
            boolean entrance = Math.abs(x) <= 2 && z == FRONT;
            int radius2 = x*x + z*z;
            Block ground;
            if (Math.abs(x) <= 2 || radius2 >= 144 && radius2 <= 196)
                ground = Math.floorMod(x*7+z*11,9)==0 ? Blocks.MOSSY_STONE_BRICKS : Blocks.STONE_BRICKS;
            else if (radius2 <= 49) ground = Math.floorMod(x*3+z,7)==0 ? Blocks.MOSSY_STONE_BRICKS : Blocks.SMOOTH_STONE;
            else ground = Math.floorMod(x*11+z*5,13)<4 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK;
            put(plan,x,0,z,ground);
            if (edge && !entrance) {
                // Opaque retaining rock at player height; an invisible upper boundary preserves an open sky.
                int height = 4 + Math.floorMod(x*3+z*7,3);
                for (int y=1;y<CEILING;y++) put(plan,x,y,z,y<=height
                        ? (y==height ? Blocks.MOSS_BLOCK : (y%3==0 ? Blocks.MOSSY_COBBLESTONE : Blocks.TUFF)) : Blocks.BARRIER);
            }
        }

        // Flush light inlays never interrupt movement or hide a ground-based warning.
        for (int x : new int[]{-12,0,12}) for (int z : new int[]{-12,0,12}) {
            put(plan,x,0,z,Blocks.SEA_LANTERN);
        }
        for (int z=-15;z<=18;z+=3) for (int x:new int[]{-3,3}) put(plan,x,0,z,Blocks.COPPER_BLOCK.waxed().oxidized());

        // Four distinct peripheral clusters; the central 31x21 fighting area stays completely clear.
        tree(plan,-21,-7,7,false);
        tree(plan,21,1,9,true);
        tree(plan,-17,18,8,true);
        tree(plan,16,19,6,false);
        node(plan,-19,7,4);
        node(plan,19,-10,3);
        node(plan,-9,20,3);
        node(plan,8,21,5);

        // Low garden beds remain outside the core fighting area and the entrance/portal axis.
        for (int x=-23;x<=23;x++) for (int z=-15;z<=21;z++) {
            if (!inside(x,z) || Math.abs(x)<17 || Math.floorMod(x*17+z*31,23)!=0) continue;
            BlockPos above = new BlockPos(x,1,z);
            if (plan.get(above)!=Blocks.AIR.defaultBlockState()) continue;
            put(plan,x,0,z,Blocks.MOSS_BLOCK);
            put(plan,x,1,z,Math.floorMod(x+z,3)==0 ? Blocks.FLOWERING_AZALEA : Blocks.AZALEA);
        }

        // Gatekeeper emergence and the existing rear portal/return landing remain unobstructed.
        for (int x=-3;x<=3;x++) for (int z=-4;z<=18;z++) for (int y=1;y<=5;y++) put(plan,x,y,z,Blocks.AIR);
        // A visible arch surrounds (but does not occupy) the existing portal at local z=14.
        for (int x:new int[]{-4,4}) for (int y=1;y<=6;y++) put(plan,x,y,14,
                y==3 ? Blocks.COPPER_BLOCK.waxed().oxidized() : Blocks.MOSSY_STONE_BRICKS);
        for (int x=-4;x<=4;x++) put(plan,x,7,14,Math.abs(x)==4 ? Blocks.SEA_LANTERN : Blocks.STONE_BRICKS);
        for (int x=-3;x<=3;x++) for (int z=12;z<=17;z++) put(plan,x,0,z,Blocks.SMOOTH_STONE);

        // The visible stone may be mined under existing dungeon rules. A hidden outer shell prevents
        // that from opening a route into the void or bypassing the guardian via the field behind it.
        for (int x=-HALF_WIDTH-1;x<=HALF_WIDTH+1;x++) for (int z=FRONT-1;z<=BACK+1;z++) {
            if (inside(x,z) || z<FRONT && Math.abs(x)<=2) continue;
            if (inside(x-1,z)||inside(x+1,z)||inside(x,z-1)||inside(x,z+1))
                for (int y=0;y<=CEILING;y++) put(plan,x,y,z,Blocks.BARRIER);
        }

        return plan.entrySet().stream().map(entry -> new HerbRealmDungeon.Edit(
                floorCenter.offset(entry.getKey()),entry.getValue(),2)).toList();
    }

    private static void tree(Map<BlockPos,BlockState> plan,int x,int z,int height,boolean flowering) {
        for (int y=1;y<=height;y++) put(plan,x,y,z,Blocks.OAK_LOG);
        int sign=x<0?-1:1;
        for (int n=1;n<=3;n++) {
            plan.put(new BlockPos(x+sign*n,height-1,z),Blocks.OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.X));
            put(plan,x,height-2,z+n,Blocks.OAK_LOG);
        }
        BlockState leaves=(flowering?Blocks.FLOWERING_AZALEA_LEAVES:Blocks.AZALEA_LEAVES)
                .defaultBlockState().setValue(LeavesBlock.PERSISTENT,true);
        for (int dx=-3;dx<=3;dx++) for (int dz=-3;dz<=3;dz++) for (int dy=-1;dy<=2;dy++) {
            if (dx*dx+dz*dz+dy*dy*2>13 || !inside(x+dx,z+dz)) continue;
            BlockPos pos=new BlockPos(x+dx,height+dy,z+dz);
            if (plan.get(pos)==Blocks.AIR.defaultBlockState()) plan.put(pos,leaves);
        }
        for (int dx=-1;dx<=1;dx++) for (int dz=-1;dz<=1;dz++) if (Math.abs(dx)+Math.abs(dz)==1)
            put(plan,x+dx,1,z+dz,Blocks.MOSSY_COBBLESTONE);
    }

    private static void node(Map<BlockPos,BlockState> plan,int x,int z,int height) {
        for (int dx=-1;dx<=1;dx++) for (int dz=-1;dz<=1;dz++) put(plan,x+dx,0,z+dz,Blocks.MOSSY_STONE_BRICKS);
        for (int y=1;y<height;y++) put(plan,x,y,z,y==1?Blocks.CHISELED_STONE_BRICKS:Blocks.COPPER_BLOCK.waxed().oxidized());
        put(plan,x,height,z,Blocks.SEA_LANTERN);
        put(plan,x,height+1,z,Blocks.MOSSY_STONE_BRICK_SLAB);
    }

    private static void put(Map<BlockPos,BlockState> plan,int x,int y,int z,Block block) {
        plan.put(new BlockPos(x,y,z),block.defaultBlockState());
    }
}
