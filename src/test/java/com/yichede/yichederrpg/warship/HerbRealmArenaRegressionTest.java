package com.yichede.yichederrpg.warship;

import com.yichede.yichederrpg.dungeon.HerbRealmArenaLayout;
import com.yichede.yichederrpg.dungeon.HerbRealmDungeon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import java.nio.file.*;
import java.util.*;
import java.awt.Color;
import java.awt.Font;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import static com.yichede.yichederrpg.warship.MaintenanceRegressionTest.require;

/** Actual generation plan and walkability checks, without launching a client or mutating any world. */
final class HerbRealmArenaRegressionTest {
    static void run() throws Exception {
        var edits=HerbRealmArenaLayout.createEdits(BlockPos.ZERO);
        Map<BlockPos,BlockState> plan=new HashMap<>();
        for(var edit:edits)require(plan.put(edit.pos(),edit.state())==null,"arena deduplicated final writes");
        require(edits.size()<45000,"arena remains bounded and uses existing budgeted edit queue");
        require(plan.keySet().stream().allMatch(p->Math.abs(p.getX())<=27&&p.getZ()>=-19&&p.getZ()<=25
                &&p.getY()>=-1&&p.getY()<=17),"arena fits existing preload and instance allocation");
        for(int x=-27;x<=27;x++)for(int z=-19;z<=25;z++) {
            if(HerbRealmArenaLayout.inside(x,z)||z<-18&&Math.abs(x)<=2)continue;
            if(HerbRealmArenaLayout.inside(x-1,z)||HerbRealmArenaLayout.inside(x+1,z)
                    ||HerbRealmArenaLayout.inside(x,z-1)||HerbRealmArenaLayout.inside(x,z+1))
                for(int y=0;y<=17;y++)require(plan.get(new BlockPos(x,y,z)).is(Blocks.BARRIER),"mining visible walls cannot open the boundary");
        }
        for(int x=-15;x<=15;x++)for(int z=-10;z<=10;z++) {
            for(int y=1;y<=5;y++)require(air(plan,new BlockPos(x,y,z)),"31x21 main fighting floor unobstructed");
            require(!air(plan,new BlockPos(x,0,z)),"continuous combat floor");
        }
        for(int x=-2;x<=2;x++)for(int z=-18;z<=18;z++)for(int y=1;y<=3;y++)
            require(air(plan,new BlockPos(x,y,z)),"entrance, boss and future portal/return corridor open");
        for(int x=-26;x<=26;x++)for(int z=-18;z<=24;z++)if(HerbRealmArenaLayout.inside(x,z)) {
            require(plan.get(new BlockPos(x,-1,z)).is(Blocks.BEDROCK),"hidden continuous anti-void foundation");
            require(plan.get(new BlockPos(x,17,z)).is(Blocks.BARRIER),"open-sky flight boundary retained");
        }
        for(var entry:plan.entrySet()) {
            if(entry.getValue().hasProperty(LeavesBlock.PERSISTENT))require(entry.getValue().getValue(LeavesBlock.PERSISTENT),"decorative canopy cannot decay");
            require(!entry.getValue().is(Blocks.WATER)&&!entry.getValue().is(Blocks.LAVA),"no flowing liquid or combat slowing pools");
        }
        // Merge the unchanged approach barriers after the arena exactly as production does.
        List<HerbRealmDungeon.Edit> route=new ArrayList<>();
        var walls=HerbRealmDungeon.class.getDeclaredMethod("addSpawnRouteAirWalls",List.class,BlockPos.class);
        walls.setAccessible(true);walls.invoke(null,route,new BlockPos(0,11,-34));
        for(var edit:route)plan.put(edit.pos(),edit.state());
        Set<BlockPos> walkable=new HashSet<>();
        for(int x=-26;x<=26;x++)for(int z=-18;z<=24;z++) {
            BlockPos floor=new BlockPos(x,0,z);
            if(!air(plan,floor)&&air(plan,floor.above())&&air(plan,floor.above(2)))walkable.add(floor);
        }
        Set<BlockPos> reached=new HashSet<>();ArrayDeque<BlockPos> queue=new ArrayDeque<>();
        BlockPos entrance=new BlockPos(0,0,-18);queue.add(entrance);reached.add(entrance);
        while(!queue.isEmpty()) {
            BlockPos current=queue.removeFirst();
            for(Direction dir:List.of(Direction.NORTH,Direction.SOUTH,Direction.WEST,Direction.EAST)) {
                BlockPos next=current.relative(dir);if(walkable.contains(next)&&reached.add(next))queue.addLast(next);
            }
        }
        require(reached.containsAll(walkable),"all two-block-clear ground cells reachable from entrance");
        require(reached.contains(BlockPos.ZERO)&&reached.contains(new BlockPos(0,0,14))
                &&reached.contains(new BlockPos(0,0,12)),"boss, portal and return landing connected");
        var translated=HerbRealmArenaLayout.createEdits(new BlockPos(-8192,69,4096));
        for(int i=0;i<edits.size();i++)require(translated.get(i).pos().equals(edits.get(i).pos().offset(-8192,69,4096))
                &&translated.get(i).state()==edits.get(i).state(),"instance position translation stable");
        String source=Files.readString(Path.of("src/main/java/com/yichede/yichederrpg/dungeon/HerbRealmDungeon.java"));
        require(source.contains("HerbRealmArenaLayout.createEdits")&&!source.contains("void addBossArena"),"new generator used, obsolete room removed");
        require(source.contains("ARENA_Z = 34")&&source.contains("GATE_PORTAL_Z = 48")&&source.contains("FIELD_PORTAL_Z = 136"),"existing boss/portal coordinates preserved");
        preview(plan);
        System.out.println("PASS: herb realm garden arena / "+edits.size()+" unique edits / "+walkable.size()+" connected walkable cells; clear core and return landings; offline layout preview only.");
    }
    private static boolean air(Map<BlockPos,BlockState> plan,BlockPos pos){var state=plan.get(pos);return state==null||state.isAir();}
    private static void preview(Map<BlockPos,BlockState> plan) throws Exception {
        BufferedImage img=new BufferedImage(870,760,BufferedImage.TYPE_INT_RGB);var g=img.createGraphics();
        g.setColor(new Color(19,30,31));g.fillRect(0,0,img.getWidth(),img.getHeight());
        g.setFont(new Font("SansSerif",Font.BOLD,24));g.setColor(new Color(220,239,219));g.drawString("HERB REALM / GARDEN RUINS",38,40);
        g.setFont(new Font("SansSerif",Font.PLAIN,14));g.drawString("Offline block-plan schematic - not a Minecraft screenshot",38,66);
        for(int x=-26;x<=26;x++)for(int z=-18;z<=24;z++) {
            BlockState highest=null;int height=-1;
            for(int y=0;y<17;y++){var s=plan.get(new BlockPos(x,y,z));if(s!=null&&!s.isAir()&&!s.is(Blocks.BARRIER)){highest=s;height=y;}}
            if(highest==null)continue;
            Color color=new Color(137,149,133);
            if(highest.is(Blocks.GRASS_BLOCK)||highest.is(Blocks.MOSS_BLOCK))color=new Color(89,130,65);
            else if(highest.hasProperty(LeavesBlock.PERSISTENT))color=highest.is(Blocks.FLOWERING_AZALEA_LEAVES)?new Color(109,157,93):new Color(49,103,65);
            else if(highest.is(Blocks.OAK_LOG))color=new Color(113,79,47);
            else if(highest.is(Blocks.COPPER_BLOCK.waxed().oxidized()))color=new Color(66,164,141);
            else if(highest.is(Blocks.SEA_LANTERN))color=new Color(190,242,219);
            else if(height>0)color=new Color(78,98,79);
            int px=38+(x+26)*12,py=98+(24-z)*12;
            g.setColor(color);g.fillRect(px,py,11,11);
        }
        g.setColor(new Color(251,211,111));g.setFont(new Font("SansSerif",Font.BOLD,14));
        g.drawString("BOSS",38+26*12-15,98+24*12+10);
        g.drawString("PORTAL",38+26*12-25,98+10*12+10);
        g.drawString("ENTRY",38+26*12-20,98+43*12+22);
        g.setFont(new Font("SansSerif",Font.PLAIN,14));g.setColor(new Color(214,229,212));
        g.drawString("53 x 43 footprint / 31 x 21 clear combat core",38,690);
        g.drawString("Trees and ruins at the edge; portal stays at its original coordinates.",38,716);
        g.dispose();Path output=Path.of("build/reports/herb-realm-arena-1.1.187.png");Files.createDirectories(output.getParent());ImageIO.write(img,"png",output.toFile());
    }
}
