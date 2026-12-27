package com.yichede.yichederrpg.warship;

import com.yichede.yichederrpg.dungeon.AncientCaveArenaLayout;
import com.yichede.yichederrpg.dungeon.DungeonEncounterLayouts;
import com.yichede.yichederrpg.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import java.awt.Color;
import java.awt.Font;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import static com.yichede.yichederrpg.warship.MaintenanceRegressionTest.require;

/** Real block states and final production plans. Does not launch a game or touch a save. */
public final class DungeonTerrainRemakeRegressionTest {
    private static final List<Direction> SIDES=List.of(Direction.NORTH,Direction.SOUTH,Direction.WEST,Direction.EAST);
    private static final Map<String,Map<BlockPos,BlockState>> previews=new LinkedHashMap<>();
    private static final Map<String,List<BlockPos>> markers=new HashMap<>();

    static void run() throws Exception {
        registerEventCore();
        String source=Files.readString(Path.of("src/main/java/com/yichede/yichederrpg/dungeon/DungeonEncounterManager.java"));
        Set<Set<BlockPos>> silhouettes=new HashSet<>();
        for(var theme:DungeonEncounterLayouts.Theme.values()) {
            var edits=DungeonEncounterLayouts.create(theme,BlockPos.ZERO);
            var plan=plan(edits);
            require(edits.size()<9000,"minor site generation bounded: "+theme);
            require(plan.keySet().stream().allMatch(p->Math.abs(p.getX())<=13&&Math.abs(p.getZ())<=13&&p.getY()>=-2&&p.getY()<=9),"existing minor clearing envelope "+theme);
            Set<BlockPos> silhouette=new HashSet<>();
            for(var entry:plan.entrySet())if(entry.getKey().getY()>=0&&!entry.getValue().isAir())silhouette.add(entry.getKey());
            require(silhouettes.add(silhouette),"distinct structural silhouette, not palette swap: "+theme);
            for(int x=-13;x<=13;x++)for(int z=-13;z<=13;z++)require(solid(plan,new BlockPos(x,-2,z)),"continuous non-gravity support "+theme);
            for(var entry:plan.entrySet()) {
                var state=entry.getValue();
                require(state.getFluidState().isEmpty(),"no new flowing fluid "+theme);
                if(state.hasProperty(LeavesBlock.PERSISTENT))require(state.getValue(LeavesBlock.PERSISTENT),"persistent canopy "+theme);
            }
            // Read exact objective sockets from the production binders, not a second hand-maintained list.
            StringBuilder method=new StringBuilder("build");
            for(String part:theme.name().toLowerCase(Locale.ROOT).split("_"))method.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
            int start=source.indexOf("private static void "+method+"(");
            int end=source.indexOf("private static ",start+20);
            String binder=source.substring(start,end);
            var matcher=Pattern.compile("center.offset\\((-?\\d+), (\\d+), (-?\\d+)\\)").matcher(binder);
            List<BlockPos> objectives=new ArrayList<>();
            while(matcher.find()) {
                BlockPos pos=new BlockPos(Integer.parseInt(matcher.group(1)),Integer.parseInt(matcher.group(2)),Integer.parseInt(matcher.group(3)));
                if(pos.getY()>=1||theme==DungeonEncounterLayouts.Theme.BURIED_TREASURE)objectives.add(pos);
            }
            if(theme==DungeonEncounterLayouts.Theme.UNSTABLE_CORE)objectives.add(new BlockPos(0,1,0));
            require(objectives.size()==switch(theme){case LOST_WARDEN_RESCUE->0;case UNSTABLE_CORE->1;case FROZEN_ALTAR,SNOWSTORM_ZONE,RIFT_SEAL_SEQUENCE->4;default->3;},"all production objective sockets counted "+theme);
            for(var objective:objectives) {
                require(air(plan,objective),"decoration never overwrites an objective socket "+theme+objective);
                require(solid(plan,objective.below()),"objective socket has support "+theme+objective);
                // Conservative full-cube blockers also cover low-collision rods and sensors.
                plan.put(objective,Blocks.STONE.defaultBlockState());
            }
            var reached=reachable(plan,new BlockPos(12,0,0),0,13);
            require(reached.size()>350,"broad connected ground routes "+theme);
            for(int x=-13;x<=13;x++)for(int z=-13;z<=13;z++) {
                BlockPos cell=new BlockPos(x,0,z);
                if(standing(plan,cell,2))require(reached.contains(cell),"no isolated walkable ground pocket "+theme+cell);
            }
            for(var objective:objectives)require(SIDES.stream().anyMatch(d->reached.contains(new BlockPos(objective.relative(d).getX(),0,objective.relative(d).getZ()))),"objective reachable without breaking scenery "+theme+objective);
            for(int index=0;index<12;index++) {
                var preferred=new BlockPos((index%3-1)*3,0,(index/3-1)*3);
                var spawn=DungeonEncounterLayouts.findStandingPosition(preferred,p->standing(plan,p,3));
                require(spawn.isPresent(),"wave can resolve a three-block-clear grounded spawn "+theme+index);
                require(spawn.get().getY()==0&&reached.contains(spawn.get()),"wave stays on connected fighting floor, not roof "+theme+index);
            }
            if(theme==DungeonEncounterLayouts.Theme.LOST_WARDEN_RESCUE) {
                for(int x=0;x<=9;x++)for(int z=-1;z<=1;z++)require(reached.contains(new BlockPos(x,0,z)),"three-wide NPC evacuation route");
            }
            if(theme==DungeonEncounterLayouts.Theme.BURIED_TREASURE)require(air(plan,BlockPos.ZERO)&&air(plan,BlockPos.ZERO.above()),"buried chest lid and access clear");
            var translated=DungeonEncounterLayouts.create(theme,new BlockPos(-8192,80,4096));
            for(int i=0;i<edits.size();i++)require(translated.get(i).pos().equals(edits.get(i).pos().offset(-8192,80,4096))&&translated.get(i).state()==edits.get(i).state(),"deterministic independent instance translation "+theme);
            previews.put(theme.name(),plan);markers.put(theme.name(),objectives);
            System.out.println("PASS: "+theme+" / "+edits.size()+" final edits / "+reached.size()+" connected ground cells");
        }
        cave();
        require(DungeonEncounterLayouts.findStandingPosition(BlockPos.ZERO,p->false).isEmpty(),"blocked spawn fails instead of embedding an entity");
        require(DungeonEncounterLayouts.findStandingPosition(BlockPos.ZERO,p->p.equals(BlockPos.ZERO)).orElseThrow().equals(BlockPos.ZERO),"valid preferred spawn unchanged");
        require(source.contains("DungeonEncounterLayouts.Theme.valueOf(point.type.name())")&&!source.contains("void buildFenceRing"),"runtime uses new geometry; obsolete shared enclosure deleted");
        require(source.contains("pos = standing.get()")&&source.contains("if (standing.isEmpty()) return false"),"every mob spawn uses bounded safe-ground check");
        preview();
    }

    @SuppressWarnings("unchecked")
    public static void registerEventCore() throws Exception {
        var field=DeferredRegister.class.getDeclaredField("entries");field.setAccessible(true);
        var entries=(Map<DeferredHolder<Block,? extends Block>,Supplier<? extends Block>>)field.get(ModBlocks.BLOCKS);
        var supplier=entries.get(ModBlocks.DUNGEON_EVENT_CORE);
        require(supplier!=null,"real event core factory registered");
        var block=supplier.get();Registry.register(BuiltInRegistries.BLOCK,ModBlocks.DUNGEON_EVENT_CORE.getId(),block);
        for(var state:block.getStateDefinition().getPossibleStates())state.initCache();
    }

    private static void cave() {
        var edits=AncientCaveArenaLayout.createPlacements(BlockPos.ZERO);var plan=plan(edits);
        require(edits.size()<18000,"cave stays within preparation budget envelope");
        require(plan.keySet().stream().allMatch(p->Math.abs(p.getX())<=16&&p.getZ()>=-22&&p.getZ()<=16&&p.getY()>=-12&&p.getY()<=12),"existing cave preload extent retained");
        var reached=reachable(plan,new BlockPos(0,1,-13),1,16);
        require(reached.contains(new BlockPos(0,1,0)),"cave entrance reaches central boss court");
        for(var seal:AncientCaveArenaLayout.sealPositions(BlockPos.ZERO)) {
            require(plan.get(seal).is(ModBlocks.DUNGEON_EVENT_CORE.get()),"seal block identity and coordinate unchanged");
            require(SIDES.stream().anyMatch(d->reached.contains(new BlockPos(seal.relative(d).getX(),1,seal.relative(d).getZ()))),"all cave seals reachable");
        }
        for(int x=-5;x<=5;x++)for(int z=-5;z<=5;z++)for(int y=1;y<=6;y++)require(air(plan,new BlockPos(x,y,z)),"11x11 central boss court retains six-block clearance");
        for(int z=-22;z<=-14;z++)for(int x=-1;x<=1;x++) {
            require(solid(plan,new BlockPos(x,-1,z)),"entry bridge retained");
            require(air(plan,new BlockPos(x,0,z))&&air(plan,new BlockPos(x,1,z)),"entry bridge headroom");
        }
        require(plan.get(new BlockPos(0,-1,-14)).is(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS),"original one-step rise retained");
        require(plan.get(BlockPos.ZERO).is(Blocks.POLISHED_BLACKSTONE_BRICKS)&&plan.get(new BlockPos(0,-2,0)).is(Blocks.POLISHED_DEEPSLATE),"preparation sentinel remains valid");
        var offset=new BlockPos(-8192,80,4096);var translated=AncientCaveArenaLayout.createPlacements(offset);
        for(int i=0;i<edits.size();i++)require(translated.get(i).pos().equals(edits.get(i).pos().offset(offset))&&translated.get(i).state()==edits.get(i).state(),"dedicated cave translation");
        var natural=plan(DungeonEncounterLayouts.caveShell(BlockPos.ZERO));
        for(var pos:reached)require(standing(natural,pos,2),"natural cave and dedicated cave share traversable floor");
        previews.put("ANCIENT_CULTIVATOR_CAVE",plan);markers.put("ANCIENT_CULTIVATOR_CAVE",AncientCaveArenaLayout.sealPositions(BlockPos.ZERO));
        System.out.println("PASS: ancient cave / "+edits.size()+" final edits / "+reached.size()+" connected cells / original seal and approach contracts");
    }

    private static Map<BlockPos,BlockState> plan(List<AncientCaveArenaLayout.Placement> edits) {
        Map<BlockPos,BlockState> map=new HashMap<>();
        for(var edit:edits)require(map.put(edit.pos(),edit.state())==null,"unique final block writes");
        return map;
    }
    private static BlockState state(Map<BlockPos,BlockState> plan,BlockPos p){return plan.getOrDefault(p,Blocks.AIR.defaultBlockState());}
    private static boolean air(Map<BlockPos,BlockState> plan,BlockPos p){return state(plan,p).getCollisionShape(EmptyBlockGetter.INSTANCE,p).isEmpty();}
    private static boolean solid(Map<BlockPos,BlockState> plan,BlockPos p){return !air(plan,p);}
    private static boolean standing(Map<BlockPos,BlockState> plan,BlockPos p,int height) {
        if(!state(plan,p.below()).isFaceSturdy(EmptyBlockGetter.INSTANCE,p.below(),Direction.UP))return false;
        for(int y=0;y<height;y++)if(!air(plan,p.above(y)))return false;
        return true;
    }
    private static Set<BlockPos> reachable(Map<BlockPos,BlockState> plan,BlockPos start,int y,int radius) {
        Set<BlockPos> seen=new HashSet<>();ArrayDeque<BlockPos> queue=new ArrayDeque<>();
        require(standing(plan,start,2),"route entrance walkable "+start);seen.add(start);queue.add(start);
        return flood(plan,queue,seen,y,radius);
    }
    private static Set<BlockPos> flood(Map<BlockPos,BlockState> plan,ArrayDeque<BlockPos> queue,Set<BlockPos> seen,int y,int radius) {
        while(!queue.isEmpty()) {
            var current=queue.removeFirst();
            for(var dir:SIDES) {
                var next=current.relative(dir);
                if(Math.abs(next.getX())<=radius&&Math.abs(next.getZ())<=radius&&next.getY()==y&&standing(plan,next,2)&&seen.add(next))queue.addLast(next);
            }
        }
        return seen;
    }
    private static void preview() throws Exception {
        var image=new BufferedImage(1400,1500,BufferedImage.TYPE_INT_RGB);var g=image.createGraphics();
        g.setColor(new Color(19,24,32));g.fillRect(0,0,1400,1500);
        g.setColor(Color.WHITE);g.setFont(new Font("SansSerif",Font.BOLD,24));g.drawString("DUNGEON TERRAIN / 16 DISTINCT SITES",26,36);
        g.setFont(new Font("SansSerif",Font.PLAIN,14));g.drawString("Offline top-down block plans, not Minecraft renders. Orange: objectives. Brighter cells: raised structure.",26,60);
        int index=0;
        for(var entry:previews.entrySet()) {
            int ox=20+(index%4)*345,oy=85+(index/4)*350;index++;
            var plan=entry.getValue();g.setColor(new Color(30,39,49));g.fillRect(ox,oy,330,335);
            g.setColor(Color.WHITE);g.setFont(new Font("SansSerif",Font.BOLD,13));g.drawString(entry.getKey().replace('_',' '),ox+10,oy+23);
            for(int x=-16;x<=16;x++)for(int z=-22;z<=16;z++) {
                BlockState top=null;int height=-3;
                for(int y=-2;y<=12;y++)if(!state(plan,new BlockPos(x,y,z)).isAir()){top=state(plan,new BlockPos(x,y,z));height=y;}
                if(top==null)continue;
                Color base=new Color(top.getMapColor(EmptyBlockGetter.INSTANCE,BlockPos.ZERO).col);
                // Display dark stone against the dark page without pretending this is game lighting.
                base=new Color(Math.max(55,base.getRed()),Math.max(55,base.getGreen()),Math.max(55,base.getBlue()));
                float factor=height<0?0.60F:Math.min(1.35F,0.9F+height*0.05F);
                g.setColor(new Color(Math.min(255,(int)(base.getRed()*factor)),Math.min(255,(int)(base.getGreen()*factor)),Math.min(255,(int)(base.getBlue()*factor))));
                g.fillRect(ox+49+(x+16)*7,oy+45+(z+22)*7,7,7);
                if(height>=0){g.setColor(new Color(0,0,0,65));g.drawRect(ox+49+(x+16)*7,oy+45+(z+22)*7,6,6);}
            }
            g.setColor(new Color(255,180,72));for(var p:markers.get(entry.getKey()))g.fillRect(ox+49+(p.getX()+16)*7,oy+45+(p.getZ()+22)*7,7,7);
        }
        g.dispose();Files.createDirectories(Path.of("build/reports"));ImageIO.write(image,"png",Path.of("build/reports/dungeon-terrain-remake-1.1.188.png").toFile());
    }
}
