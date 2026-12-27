package com.yichede.yichederrpg.dungeon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Final block plans: geometry is separate from encounter objectives, rewards and entity ownership. */
public final class DungeonEncounterLayouts {
    private static final Map<Theme, DungeonTemplate<AncientCaveArenaLayout.Placement>> THEMES = new ConcurrentHashMap<>();

    private DungeonEncounterLayouts() {}

    public enum Theme {
        BANDIT_CAMP, ABANDONED_FARM, MONSTER_LAIR, DESERT_RUIN, MUMMY_AMBUSH,
        BURIED_TREASURE, FROZEN_ALTAR, WANDERER_OUTPOST, SNOWSTORM_ZONE,
        UNSTABLE_CORE, GREED_ALTAR, RIFT_SEAL_SEQUENCE, LOST_WARDEN_RESCUE,
        RIFT_STALKER_HUNT, VOLATILE_ZONE
    }

    /** Bounded search, shared by all initial waves, reinforcements and finales. */
    public static java.util.Optional<BlockPos> findStandingPosition(BlockPos preferred,
            java.util.function.Predicate<BlockPos> canStand) {
        for (int dy = 0; dy <= 4; dy++) for (int radius = 0; radius <= 5; radius++) {
            for (int x = -radius; x <= radius; x++) for (int z = -radius; z <= radius; z++) {
                if (Math.max(Math.abs(x), Math.abs(z)) != radius) continue;
                BlockPos candidate = preferred.offset(x, dy, z);
                if (canStand.test(candidate)) return java.util.Optional.of(candidate);
            }
        }
        return java.util.Optional.empty();
    }

    public static List<AncientCaveArenaLayout.Placement> create(Theme theme, BlockPos center) {
        return THEMES.computeIfAbsent(theme, key -> new DungeonTemplate<>(
                build(key, BlockPos.ZERO), AncientCaveArenaLayout.Placement::new)).at(center);
    }

    static List<AncientCaveArenaLayout.Placement> build(Theme theme, BlockPos center) {
        Plan p = new Plan(center);
        // Keep the existing 27x27 clearing envelope. No additional chunks or fluid simulation.
        p.box(-13, 0, -13, 13, 9, 13, Blocks.AIR);
        switch (theme) {
            case BANDIT_CAMP -> banditCamp(p);
            case ABANDONED_FARM -> abandonedFarm(p);
            case MONSTER_LAIR -> monsterLair(p);
            case DESERT_RUIN -> desertRuin(p);
            case MUMMY_AMBUSH -> mummyAmbush(p);
            case BURIED_TREASURE -> buriedTreasure(p);
            case FROZEN_ALTAR -> frozenAltar(p);
            case WANDERER_OUTPOST -> wandererOutpost(p);
            case SNOWSTORM_ZONE -> snowstormZone(p);
            case UNSTABLE_CORE -> unstableCore(p);
            case GREED_ALTAR -> greedAltar(p);
            case RIFT_SEAL_SEQUENCE -> riftSealSequence(p);
            case LOST_WARDEN_RESCUE -> lostWardenRescue(p);
            case RIFT_STALKER_HUNT -> riftStalkerHunt(p);
            case VOLATILE_ZONE -> volatileZone(p);
        }
        return p.result();
    }

    private static void banditCamp(Plan p) {
        p.ground(Blocks.COARSE_DIRT, Blocks.ROOTED_DIRT);
        // Broken western palisade, two differently sized canvas shelters, open eastern approach.
        for (int z = -9; z <= 9; z += 2) p.box(-10, 0, z, -10, 2 + Math.floorMod(z, 3), z, Blocks.SPRUCE_LOG);
        p.box(-9, 1, -10, 3, 1, -10, Blocks.SPRUCE_FENCE);
        for (int z = -8; z <= -3; z++) for (int x = -8; x <= -3; x++) {
            int y = 4 - Math.abs(x + 6) / 2;
            p.put(x, y, z, Blocks.WOOL.pick(DyeColor.RED));
        }
        for (int x : new int[]{-8,-3}) p.box(x,0,-8,x,2,-8,Blocks.OAK_FENCE);
        for (int z = 5; z <= 9; z++) for (int x = 2; x <= 7; x++)
            p.put(x, 3 + (x < 5 ? 0 : -1), z, Blocks.WOOL.pick(DyeColor.BROWN));
        p.box(2,0,9,2,2,9,Blocks.OAK_FENCE);p.box(7,0,9,7,2,9,Blocks.OAK_FENCE);
        p.box(-8,0,5,-6,0,8,Blocks.HAY_BLOCK);
        p.box(7,0,-8,9,0,-6,Blocks.OAK_PLANKS);
        p.box(8,1,-8,8,4,-8,Blocks.OAK_LOG);p.put(8,5,-8,Blocks.LANTERN);
        p.put(0,-1,0,Blocks.CAMPFIRE);
        p.pedestals(Blocks.OAK_PLANKS, 0, new int[][]{{-5,-1},{3,-5},{5,2}});
    }

    private static void abandonedFarm(Plan p) {
        p.ground(Blocks.GRASS_BLOCK, Blocks.COARSE_DIRT);
        // L-shaped ruined dwelling and a separate low barn, not another fenced arena.
        p.box(-10,0,-9,-3,0,-9,Blocks.MOSSY_COBBLESTONE);
        p.box(-10,0,-8,-10,2,-2,Blocks.OAK_PLANKS);
        p.box(-9,0,-3,-7,1,-3,Blocks.MOSSY_COBBLESTONE);
        p.box(-8,3,-9,-3,3,-7,Blocks.OAK_SLAB);
        p.box(-4,0,-9,-4,2,-9,Blocks.OAK_LOG);
        for(int x:new int[]{4,9})p.box(x,0,-9,x,3,-5,Blocks.SPRUCE_LOG);
        for(int x=3;x<=10;x++)p.put(x,4,-8,Blocks.SPRUCE_SLAB);
        for(int z=2;z<=9;z++)for(int x=-8;x<=8;x++) {
            if(Math.floorMod(x,4)==0) p.put(x,-1,z,Blocks.MOSS_BLOCK);
            else if(Math.floorMod(x+z,3)==0) p.put(x,-1,z,Blocks.PODZOL);
        }
        // Dry irrigation troughs remain flush and do not spill into neighbouring terrain.
        p.box(-1,-1,2,0,-1,10,Blocks.CLAY);
        p.box(9,0,5,10,1,6,Blocks.HAY_BLOCK);p.put(-9,0,6,Blocks.COMPOSTER);
        p.pedestals(Blocks.ROOTED_DIRT,0,new int[][]{{-6,5},{1,7},{6,3}});
    }

    private static void monsterLair(Plan p) {
        p.ground(Blocks.MOSSY_COBBLESTONE,Blocks.MOSS_BLOCK);
        // Three asymmetric ribs form a broad, open-front nest; no webs across fighting lanes.
        for(int z:new int[]{-8,-3,5}) {
            p.box(-9,0,z,-8,3,z,Blocks.TUFF);
            p.box(-7,4,z,-5,4,z,Blocks.BONE_BLOCK);
            p.box(8,0,z,9,2,z,Blocks.TUFF);
            p.box(5,3,z,7,3,z,Blocks.BONE_BLOCK);
        }
        p.box(-7,0,-10,7,2,-10,Blocks.MOSSY_COBBLESTONE);
        p.box(-3,3,-10,1,5,-10,Blocks.TUFF);
        for(int x:new int[]{-7,6})p.put(x,2,-9,Blocks.COBWEB);
        p.box(-1,-1,-1,1,-1,1,Blocks.SCULK);
        p.pedestals(Blocks.ROOTED_DIRT,0,new int[][]{{-4,-3},{3,-4},{4,4}});
    }

    private static void desertRuin(Plan p) {
        p.ground(Blocks.SMOOTH_SANDSTONE,Blocks.SANDSTONE);
        // Processional colonnade leading to a broken sun gate.
        for(int x:new int[]{-9,9})for(int z:new int[]{-7,0,7}) {
            p.box(x,0,z,x,4,z,Blocks.CUT_SANDSTONE);
            p.box(x-1,5,z,x+1,5,z,Blocks.CHISELED_SANDSTONE);
        }
        p.box(-7,0,-10,-5,5,-10,Blocks.CUT_SANDSTONE);
        p.box(5,0,-10,7,7,-10,Blocks.CUT_SANDSTONE);
        p.box(-5,6,-10,2,6,-10,Blocks.CHISELED_SANDSTONE);
        for(int z=-9;z<=10;z++)p.box(-1,-1,z,1,-1,z,Blocks.RED_SANDSTONE);
        p.box(-2,-1,-2,2,-1,2,Blocks.CHISELED_SANDSTONE);
        p.pedestals(Blocks.CUT_SANDSTONE,0,new int[][]{{-5,0},{5,0},{0,5}});
    }

    private static void mummyAmbush(Plan p) {
        p.ground(Blocks.CUT_SANDSTONE,Blocks.SMOOTH_SANDSTONE);
        // Three long sarcophagi with independently broken barrel-vault ribs above them.
        for(int x:new int[]{-4,0,4}) {
            p.box(x,0,-2,x,0,2,Blocks.CHISELED_SANDSTONE);
            p.put(x,1,-2,Blocks.SANDSTONE_SLAB);
            p.put(x,1,2,Blocks.RED_SANDSTONE_SLAB);
        }
        for(int z:new int[]{-8,7}) {
            p.box(-9,0,z,-9,3,z,Blocks.RED_SANDSTONE);
            p.box(9,0,z,9,3,z,Blocks.RED_SANDSTONE);
            p.box(-8,4,z,-5,4,z,Blocks.SANDSTONE);
            p.box(5,4,z,8,4,z,Blocks.SANDSTONE);
            p.box(-4,5,z,4,5,z,Blocks.CHISELED_SANDSTONE);
        }
        p.box(-10,0,-10,10,2,-10,Blocks.SANDSTONE);
        p.put(-6,1,-9,Blocks.SOUL_LANTERN);p.put(6,1,-9,Blocks.SOUL_LANTERN);
    }

    private static void buriedTreasure(Plan p) {
        p.ground(Blocks.SANDSTONE,Blocks.SMOOTH_SANDSTONE);
        // Open excavation trench with timber shoring, a gantry and a side spoil bank.
        p.box(-4,-1,-3,4,-1,3,Blocks.CUT_SANDSTONE);
        p.box(-3,-2,-2,3,-2,2,Blocks.SANDSTONE);
        for(int x:new int[]{-5,5})p.box(x,0,-4,x,4,-4,Blocks.STRIPPED_SPRUCE_LOG);
        p.box(-5,5,-4,5,5,-4,Blocks.SPRUCE_PLANKS);
        p.box(0,3,-4,0,4,-4,Blocks.IRON_BARS);
        for(int z=5;z<=9;z++)p.box(-9,0,z,-7,Math.floorMod(z,3),z,Blocks.SANDSTONE);
        p.box(7,0,-7,9,0,-5,Blocks.SPRUCE_PLANKS);
        p.put(8,1,-6,Blocks.CARTOGRAPHY_TABLE);
        // The original buried reward chest stays at (0,-1,0); its lid is deliberately clear.
        p.put(0,-2,0,Blocks.CHISELED_SANDSTONE);
    }

    private static void frozenAltar(Plan p) {
        p.ground(Blocks.SNOW_BLOCK,Blocks.PACKED_ICE);
        // Crescent glacier enclosing four reachable crystal pedestals and an inlaid altar.
        for(int x=-10;x<=10;x++)for(int z=-10;z<=-7;z++) {
            int h=2+Math.floorMod(x*3+z,5);
            p.box(x,0,z,x,h,z,Math.floorMod(x,4)==0?Blocks.BLUE_ICE:Blocks.PACKED_ICE);
        }
        p.box(-2,-1,-2,2,-1,2,Blocks.BLUE_ICE);p.put(0,-1,0,Blocks.SEA_LANTERN);
        for(int x:new int[]{-5,5})for(int z:new int[]{-5,5}) {
            p.box(x,0,z,x,2,z,Blocks.BLUE_ICE);
            p.put(x,1,z-1,Blocks.AMETHYST_BLOCK);
        }
    }

    private static void wandererOutpost(Plan p) {
        p.ground(Blocks.SNOW_BLOCK,Blocks.COARSE_DIRT);
        // A northern longhouse with a real open doorway, opposed to a southern signal mast.
        p.box(-8,0,-9,4,2,-9,Blocks.SPRUCE_PLANKS);
        p.box(-8,0,-8,-8,2,-5,Blocks.SPRUCE_LOG);
        p.box(4,0,-8,4,2,-5,Blocks.SPRUCE_LOG);
        p.box(-8,0,-4,-4,2,-4,Blocks.SPRUCE_PLANKS);
        p.box(0,0,-4,4,2,-4,Blocks.SPRUCE_PLANKS);
        for(int z=-10;z<=-3;z++)for(int x=-9;x<=5;x++)
            p.put(x,3+(3-Math.abs(z+6))/2,z,Blocks.SPRUCE_SLAB);
        p.box(8,0,8,8,6,8,Blocks.STRIPPED_SPRUCE_LOG);
        p.box(5,5,8,8,5,8,Blocks.SPRUCE_FENCE);p.put(5,4,8,Blocks.LANTERN);
        p.box(-9,0,6,-7,0,8,Blocks.SPRUCE_LOG);
        p.put(1,-1,1,Blocks.CAMPFIRE);
        p.pedestals(Blocks.SPRUCE_PLANKS,0,new int[][]{{-6,3},{3,-5},{6,5}});
    }

    private static void snowstormZone(Plan p) {
        p.ground(Blocks.SNOW_BLOCK,Blocks.PACKED_ICE);
        // Offset wind-carved ridges leave two broad diagonal routes, not random powder traps.
        for(int z=-10;z<=10;z++) {
            int x=-9+Math.floorMod(z+10,5)/2;
            p.box(x,0,z,x,1+Math.floorMod(z,3),z,Blocks.SNOW_BLOCK);
            if(z<-3||z>3)p.box(9,0,z,10,2+Math.floorMod(z,4),z,Blocks.BLUE_ICE);
        }
        for(int x=-5;x<=5;x++)p.put(x,-1,x+2,Blocks.BLUE_ICE);
        p.pedestals(Blocks.BLUE_ICE,0,new int[][]{{-6,0},{6,0},{0,-6},{0,6}});
        p.put(-10,0,-11,Blocks.POWDER_SNOW);p.put(11,0,9,Blocks.POWDER_SNOW);
    }

    private static void unstableCore(Plan p) {
        p.ground(Blocks.POLISHED_DEEPSLATE,Blocks.DEEPSLATE_TILES);
        // Open four-way reactor yard: conduits flush with the floor and split service towers.
        for(int v=-10;v<=10;v++) {
            p.put(v,-1,0,Blocks.COPPER_BLOCK.waxed().oxidized());
            p.put(0,-1,v,Blocks.COPPER_BLOCK.waxed().oxidized());
        }
        for(int x:new int[]{-8,8})for(int z:new int[]{-8,8}) {
            p.box(x-1,0,z-1,x+1,2,z+1,Blocks.DEEPSLATE_BRICKS);
            p.box(x,3,z,x,5,z,Blocks.COPPER_BLOCK.waxed().oxidized());
            p.put(x,6,z,Blocks.AMETHYST_BLOCK);
        }
        p.put(0,0,0,Blocks.CRYING_OBSIDIAN);
    }

    private static void greedAltar(Plan p) {
        p.ground(Blocks.BLACKSTONE,Blocks.POLISHED_BLACKSTONE_BRICKS);
        // Three open treasure niches, fanning away from an unobstructed central court.
        for(int x=-9;x<=9;x++)if(Math.abs(x)>=5)p.box(x,0,-9,x,3,-9,Blocks.POLISHED_BLACKSTONE_BRICKS);
        p.box(-10,0,-8,-10,4,2,Blocks.BLACKSTONE);
        p.box(10,0,-8,10,2,2,Blocks.BLACKSTONE);
        for(int x:new int[]{-8,0,8}) {
            p.box(x,0,-7,x,1,-7,Blocks.GILDED_BLACKSTONE);
            p.put(x,2,-7,Blocks.GOLD_BLOCK);
        }
        for(int i=0;i<=7;i++){p.put(-i,-1,i,Blocks.GILDED_BLACKSTONE);p.put(i,-1,i,Blocks.GILDED_BLACKSTONE);}
        p.pedestals(Blocks.CHISELED_POLISHED_BLACKSTONE,0,new int[][]{{-3,0},{0,-3},{3,0}});
        p.put(0,-1,0,Blocks.GOLD_BLOCK);
    }

    private static void riftSealSequence(Plan p) {
        p.ground(Blocks.SMOOTH_STONE,Blocks.POLISHED_DEEPSLATE);
        // Broken observatory: numbered inlaid tracks and diagonally split high arches.
        for(int v=-7;v<=7;v++) {
            p.put(v,-1,-7,Blocks.AMETHYST_BLOCK);p.put(v,-1,7,Blocks.AMETHYST_BLOCK);
            p.put(-7,-1,v,Blocks.AMETHYST_BLOCK);p.put(7,-1,v,Blocks.AMETHYST_BLOCK);
        }
        p.box(-10,0,-8,-10,6,-8,Blocks.CHISELED_DEEPSLATE);
        p.box(-10,6,-8,-5,6,-8,Blocks.POLISHED_DEEPSLATE);
        p.box(10,0,8,10,4,8,Blocks.CHISELED_DEEPSLATE);
        p.box(5,4,8,10,4,8,Blocks.POLISHED_DEEPSLATE);
        int[][] seals={{-5,-5},{5,-5},{5,5},{-5,5}};
        p.pedestals(Blocks.POLISHED_DEEPSLATE,0,seals);
        for(int i=0;i<seals.length;i++)for(int n=0;n<=i;n++)p.put(seals[i][0]-1+n,-1,seals[i][1]+1,Blocks.SEA_LANTERN);
    }

    private static void lostWardenRescue(Plan p) {
        p.ground(Blocks.ROOTED_DIRT,Blocks.COARSE_DIRT);
        // A breached prison with a three-wide east exit directly towards the evacuation pad.
        p.box(-4,0,-4,4,2,-4,Blocks.IRON_BARS);p.box(-4,0,4,4,2,4,Blocks.IRON_BARS);
        p.box(-4,0,-3,-4,2,3,Blocks.IRON_BARS);
        p.box(4,0,-3,4,2,-2,Blocks.IRON_BARS);p.box(4,0,2,4,2,3,Blocks.IRON_BARS);
        for(int x:new int[]{-5,5})for(int z:new int[]{-5,5})p.box(x,0,z,x,3,z,Blocks.SPRUCE_LOG);
        p.box(-5,4,-5,5,4,-5,Blocks.SPRUCE_PLANKS);
        p.box(5,-1,-1,10,-1,1,Blocks.STONE_BRICKS);
        p.box(8,-1,-1,10,-1,1,Blocks.EMERALD_BLOCK);
        p.box(-10,0,7,-7,1,9,Blocks.HAY_BLOCK);
    }

    private static void riftStalkerHunt(Plan p) {
        p.ground(Blocks.MOSS_BLOCK,Blocks.PODZOL);
        // Twisted grove: asymmetric trunks and a fallen log flank an open tracking loop.
        for(int[] t:new int[][]{{-9,-7,5},{8,-9,7},{-8,8,4},{9,6,6}}) {
            p.box(t[0],0,t[1],t[0],t[2],t[1],Blocks.DARK_OAK_LOG);
            p.box(t[0]-1,0,t[1],t[0]+1,0,t[1],Blocks.ROOTED_DIRT);
            for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)if(Math.abs(x)+Math.abs(z)<=3)
                p.put(t[0]+x,t[2]+1,t[1]+z,Blocks.DARK_OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT,true));
        }
        for(int x=-4;x<=3;x++)p.put(x,0,-10,Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.X));
        p.pedestals(Blocks.MOSS_BLOCK,0,new int[][]{{-5,-3},{4,-5},{2,5}});
    }

    private static void volatileZone(Plan p) {
        p.ground(Blocks.POLISHED_BASALT,Blocks.BLACKSTONE);
        // Cooling foundry: basalt chimneys and isolated hot cracks, solid safe traversal lanes.
        for(int[] v:new int[][]{{-9,-8,5},{8,-7,7},{-8,8,3},{9,8,5}}) {
            p.box(v[0]-1,0,v[1]-1,v[0]+1,v[2],v[1]+1,Blocks.BASALT);
            p.put(v[0],v[2]+1,v[1],Blocks.MAGMA_BLOCK);
        }
        for(int x=-10;x<=10;x++)if(Math.abs(x)>4) {
            p.put(x,-1,x/2,Blocks.MAGMA_BLOCK);p.put(x,-1,x/2+1,Blocks.CRYING_OBSIDIAN);
        }
        p.pedestals(Blocks.CHISELED_POLISHED_BLACKSTONE,0,new int[][]{{-5,0},{4,-4},{3,5}});
    }

    /** Cave shell shared only by the dedicated cave and the same cave encounter in natural terrain. */
    private static final class CaveShell {
        static final DungeonTemplate<AncientCaveArenaLayout.Placement> TEMPLATE = new DungeonTemplate<>(
                buildShell(BlockPos.ZERO), AncientCaveArenaLayout.Placement::new);
    }

    public static List<AncientCaveArenaLayout.Placement> caveShell(BlockPos center) {
        return CaveShell.TEMPLATE.at(center);
    }

    static List<AncientCaveArenaLayout.Placement> buildShell(BlockPos center) {
        Plan p=new Plan(center);
        p.box(-16,0,-16,16,12,16,Blocks.AIR);
        for(int x=-15;x<=15;x++)for(int z=-13;z<=15;z++) {
            if(Math.abs(x)+Math.abs(z-1)>24)continue;
            p.box(x,-2,z,x,-1,z,Blocks.POLISHED_DEEPSLATE);
            p.put(x,0,z,Math.abs(x)<=3||Math.abs(z)<=3?Blocks.POLISHED_BLACKSTONE_BRICKS:Blocks.DEEPSLATE_TILES);
            boolean edge=Math.abs(x)==15||z==-13||z==15||Math.abs(x)+Math.abs(z-1)==24;
            if(edge&&!(z<=-10&&Math.abs(x)<=2)) {
                int height=6+Math.floorMod(x*7+z*3,4);
                p.box(x,1,z,x,height,z,Blocks.TUFF);
                if(Math.floorMod(x+z,4)==0)p.put(x,height,z,Blocks.AMETHYST_BLOCK);
            }
        }
        // Complete the upper wall and seal the vault in the existing 33x33x13 edit envelope.
        // The entrance stays open. Nothing protrudes into the seals or the six-block boss clearance.
        for (int x=-15; x<=15; x++) for (int z=-13; z<=15; z++) {
            int edge = Math.min(Math.min(15-Math.abs(x),14-Math.abs(z-1)),24-Math.abs(x)-Math.abs(z-1));
            if (edge < 0) continue;
            int ceiling = 12 - Math.max(0, 3 - edge);
            p.put(x,ceiling,z,Math.floorMod(x*11+z*5,13)==0 ? Blocks.TUFF : Blocks.DEEPSLATE);
            if (edge == 0 && !(z <= -10 && Math.abs(x)<=2)) {
                int start = 7 + Math.floorMod(x*7+z*3,4);
                for (int y=start; y<ceiling; y++)
                    p.put(x,y,z,Math.floorMod(x+z+y,5)==0 ? Blocks.CALCITE : Blocks.DEEPSLATE);
            }
        }
        // High ribbed vault; the entire inner combat court retains at least six blocks of headroom.
        for(int z:new int[]{-6,3,10})for(int x=-12;x<=12;x++) {
            int y=11-Math.abs(x)/4;
            p.put(x,y,z,Blocks.DEEPSLATE_BRICKS);
            if(Math.abs(x)>9)p.box(x,1,z,x,y-1,z,Blocks.DEEPSLATE_BRICKS);
        }
        for(int x:new int[]{-6,6})for(int z:new int[]{-5,5})p.put(x,0,z,Blocks.SEA_LANTERN);
        // Four original seal sockets remain (0,3,-8), (8,3,0), (0,3,8), (-8,3,0).
        p.pedestals(Blocks.POLISHED_BLACKSTONE,2,new int[][]{{0,-8},{8,0},{0,8},{-8,0}});
        for(int[] s:new int[][]{{0,-8},{8,0},{0,8},{-8,0}})p.put(s[0],2,s[1],Blocks.GILDED_BLACKSTONE);
        p.box(-3,0,-11,-3,5,-11,Blocks.POLISHED_BLACKSTONE_BRICKS);
        p.box(3,0,-11,3,5,-11,Blocks.POLISHED_BLACKSTONE_BRICKS);
        p.box(-3,6,-11,3,6,-11,Blocks.CHISELED_DEEPSLATE);
        p.put(-3,7,-11,Blocks.SOUL_LANTERN);p.put(3,7,-11,Blocks.SOUL_LANTERN);
        return p.result();
    }

    private static final class Plan {
        private final BlockPos center;
        private final Map<BlockPos,AncientCaveArenaLayout.Placement> edits=new LinkedHashMap<>();
        Plan(BlockPos center){this.center=center;}
        void put(int x,int y,int z,Block block){put(x,y,z,block.defaultBlockState());}
        void put(int x,int y,int z,BlockState state){
            BlockPos pos=center.offset(x,y,z);
            edits.put(pos,new AncientCaveArenaLayout.Placement(pos,state,2));
        }
        void box(int x1,int y1,int z1,int x2,int y2,int z2,Block block){
            for(int x=x1;x<=x2;x++)for(int y=y1;y<=y2;y++)for(int z=z1;z<=z2;z++)put(x,y,z,block);
        }
        void ground(Block main,Block accent){
            for(int x=-13;x<=13;x++)for(int z=-13;z<=13;z++) {
                put(x,-2,z,main);
                put(x,-1,z,Math.floorMod(x*31+z*17,11)<3?accent:main);
            }
        }
        void pedestals(Block block,int top,int[][] positions){
            for(int[] pos:positions)box(pos[0],0,pos[1],pos[0],top,pos[1],block);
        }
        List<AncientCaveArenaLayout.Placement> result(){return List.copyOf(edits.values());}
    }
}
