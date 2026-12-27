package com.yichede.yichederrpg.warship;

import com.geckolib.loading.loader.GeckoLibGsonLoader;
import com.geckolib.loading.math.MathParser;
import com.google.gson.*;
import com.mojang.serialization.JsonOps;
import com.yichede.yichederrpg.client.SpiritFluidModels;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import java.nio.file.*;
import java.util.*;
import java.util.function.Supplier;

/** Isolated real API regression. No window, server, network or user save is opened. */
public final class MaintenanceRegressionTest {
    static int checks;
    static final Map<String,Block> fixtures=new HashMap<>();
    static void require(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
    static JsonObject read(String path)throws Exception{return JsonParser.parseString(Files.readString(Path.of(path))).getAsJsonObject();}
    @SuppressWarnings("unchecked")
    static Block factory(String id)throws Exception{
        if(fixtures.containsKey(id))return fixtures.get(id);
        var field=DeferredRegister.class.getDeclaredField("entries");field.setAccessible(true);
        var entries=(Map<DeferredHolder<Block,? extends Block>,Supplier<? extends Block>>)field.get(WarshipContent.BLOCKS);
        for(var e:entries.entrySet())if(e.getKey().getId().getPath().equals(id)){
            var block=e.getValue().get();Registry.register(BuiltInRegistries.BLOCK,e.getKey().getId(),block);
            for(var state:block.getStateDefinition().getPossibleStates())state.initCache();
            fixtures.put(id,block);return block;
        }
        throw new AssertionError(id);
    }
    public static void bootstrapRegistries() throws Exception {
        // Minimal loader metadata only (no discovery, game launch or graphics). Patched
        // SharedConstants consults FMLEnvironment even during isolated registry bootstrap.
        var loaderType=net.neoforged.fml.loading.FMLLoader.class;
        var ctor=loaderType.getDeclaredConstructor(ClassLoader.class,String[].class,net.neoforged.api.distmarker.Dist.class,boolean.class,Path.class);ctor.setAccessible(true);
        var mc = Objects.requireNonNull(System.getProperty("test.minecraftVersion"));
        var neo = Objects.requireNonNull(System.getProperty("test.neoVersion"));
        var metadata=ctor.newInstance(MaintenanceRegressionTest.class.getClassLoader(),new String[]{"--fml.neoForgeVersion",neo,"--fml.mcVersion",mc,"--fml.neoFormVersion",mc+"-1"},net.neoforged.api.distmarker.Dist.CLIENT,false,Path.of("build/maintenance-test"));
        require(net.neoforged.fml.loading.FMLLoader.getCurrent()==metadata,"isolated loader metadata");
        var listField=loaderType.getDeclaredField("loadingModList");listField.setAccessible(true);
        listField.set(metadata,net.neoforged.fml.loading.LoadingModList.of(List.of(),List.of(),List.of(),List.of(),List.of(),Map.of()));
        SharedConstants.tryDetectVersion();Bootstrap.bootStrap();
    }

    public static void main(String[] args)throws Exception{
        for(String type:List.of("bow","firearm")){
            var id=Identifier.fromNamespaceAndPath("yichederrpg",type+"/viewmodel");
            var loader=new GeckoLibGsonLoader();
            var json=read("build/resources/main/assets/yichederrpg/geckolib/animations/"+type+"/viewmodel.animation.json");
            require(loader.bakeGeckoLibAnimationsFile(id,json,MathParser.create())!=null,"actual GeckoLib loader "+type);
            // GeckoLib's malformed-resource error path needs FML services; assert the former
            // failure precondition separately while using the real loader for production data.
            require(json.getAsJsonObject("animations").size()>0,"old empty animation resource cannot recur");
        }
        bootstrapRegistries();
        com.yichede.yichederrpg.network.NetworkRegistrationTest.run();
        com.yichede.yichederrpg.worldgen.WorldgenSchemaTest.verifyCodecs();
        // This fixture does not run data-pack reload; bind minimal item defaults needed by stacks.
        var defaults=net.minecraft.core.component.DataComponentMap.builder().set(net.minecraft.core.component.DataComponents.MAX_STACK_SIZE,64).build();
        BuiltInRegistries.ITEM.listElements().forEach(holder->{if(!holder.areComponentsBound())holder.bindComponents(defaults);});
        BuiltInRegistries.FLUID.listElements().forEach(holder->{if(!holder.areComponentsBound())holder.bindComponents(net.minecraft.core.component.DataComponentMap.EMPTY);});
        // Isolated test JVM only: NeoForge now restricts this hook to registry internals.
        var unfreeze = MappedRegistry.class.getDeclaredMethod("unfreeze", boolean.class);
        unfreeze.setAccessible(true);
        unfreeze.invoke(BuiltInRegistries.BLOCK, false);
        var core=factory("spirit_warship_core");
        var hit=new BlockHitResult(Vec3.ZERO,Direction.UP,BlockPos.ZERO,false);
        for(String id:List.of("spirit_warship_core","spirit_warship_engine_low","spirit_warship_engine_middle","spirit_warship_engine_high","spirit_warship_engine_peak","spirit_warship_engine_heavenly")){
            var block=id.equals("spirit_warship_core")?core:factory(id);
            for(var hand:InteractionHand.values())for(var stack:List.of(ItemStack.EMPTY,new ItemStack(Items.STICK))){
                // Exercise the production handler directly: the native state wrapper
                // requires a live Player, which this isolated fixture intentionally lacks.
                var state=block.defaultBlockState();
                var result=block instanceof WarshipCoreBlock c
                        ?c.useItemOn(stack,state,null,BlockPos.ZERO,null,hand,hit)
                        :((WarshipEngineBlock)block).useItemOn(stack,state,null,BlockPos.ZERO,null,hand,hit);
                require(result==InteractionResult.TRY_WITH_EMPTY_HAND,"production handler requests empty-hand fallback: "+id+hand);
            }
        }
        for(String id:List.of("warship_dock_support","spirit_warship_core","warship_fuel_tank","spirit_warship_engine_low","spirit_warship_engine_middle","spirit_warship_engine_high","spirit_warship_engine_peak","spirit_warship_engine_heavenly")){
            var state=(id.equals("spirit_warship_core")?core:factory(id)).defaultBlockState();
            require(!state.canOcclude(),"neighbour faces not hidden by shell "+id);
            for(var face:Direction.values())require(Block.shouldRenderFace(Blocks.STONE.defaultBlockState(),state,face),"native neighbour face visible "+id+face);
            require(state.getCollisionShape(EmptyBlockGetter.INSTANCE,BlockPos.ZERO).bounds().getSize()==1.0,"solid support preserved "+id);
        }
        var helm=factory("spirit_warship_helm");
        require(helm.defaultBlockState().getValue(WarshipHelmBlock.FACING)==Direction.NORTH,"old-save fallback retains orientation");
        var variants=read("src/main/resources/assets/yichederrpg/blockstates/spirit_warship_helm.json").getAsJsonObject("variants");
        int angle=0;
        for(var d:List.of(Direction.NORTH,Direction.EAST,Direction.SOUTH,Direction.WEST)){
            var state=helm.defaultBlockState().setValue(WarshipHelmBlock.FACING,d);
            var variant=variants.getAsJsonObject("facing="+d.getName());
            require((variant.has("y")?variant.get("y").getAsInt():0)==angle,"model rotation "+d);angle+=90;
            require(state.rotate(Rotation.CLOCKWISE_90).getValue(WarshipHelmBlock.FACING)==d.getClockWise(),"structure rotation "+d);
            require(state.mirror(Mirror.LEFT_RIGHT).getValue(WarshipHelmBlock.FACING)==Mirror.LEFT_RIGHT.mirror(d),"structure mirror "+d);
        }
        var liquid=SpiritFluidModels.spiritLiquidModel();
        require(liquid.stillMaterial().sprite().equals(Identifier.withDefaultNamespace("block/water_still")),"still sprite");
        require(liquid.flowingMaterial().sprite().equals(Identifier.withDefaultNamespace("block/water_flow")),"flow sprite");
        require(liquid.fluidTintSource().color(net.minecraft.world.level.material.Fluids.WATER.defaultFluidState())==0xFF66DCC8,"jade fluid tint");
        require(liquid.stillMaterial().forceTranslucent()&&liquid.flowingMaterial().forceTranslucent(),"translucent fluid");
        // Decode the complete native recipe using registry aliases for the three mod items in this isolated fixture.
        var recipe=read("src/main/resources/data/yichederrpg/recipe/spirit_fluid_wrench.json");
        var fixture=recipe.toString().replace("yichederrpg:copper_plate","minecraft:copper_ingot").replace("yichederrpg:spirit_stone_powder","minecraft:redstone").replace("yichederrpg:spirit_fluid_wrench","minecraft:iron_pickaxe");
        var ops=RegistryOps.create(JsonOps.INSTANCE,RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
        var decoded=ShapedRecipe.MAP_CODEC.codec().parse(ops,JsonParser.parseString(fixture)).getOrThrow();
        require(decoded.getWidth()==3&&decoded.getHeight()==3,"native recipe full decode");
        require(ShapedRecipe.MAP_CODEC.codec().parse(ops,JsonParser.parseString(fixture.replace("equipment","tools"))).error().isPresent(),"native codec rejects old category");
        checkDockDiagnostics();
        SpiritWorkshopRegressionTest.run();
        com.yichede.yichederrpg.machine.WorkshopServiceTest.run();
        com.yichede.yichederrpg.machine.PipeReachabilityTest.run();
        LifeProgressionRegressionTest.run();
        CombatBalanceRegressionTest.run();
        BossBalanceRegressionTest.run();
        EffectRegressionTest.run();
        SkillEffectRegressionTest.run();
        BreakthroughVisualRegressionTest.run();
        DungeonRegressionTest.run();
        HerbRealmArenaRegressionTest.run();
        DungeonTerrainRemakeRegressionTest.run();
        com.yichede.yichederrpg.dungeon.DungeonTemplateTest.run();
        com.yichede.yichederrpg.dungeon.DungeonFootprintTest.run();
        DungeonOptimizationRegressionTest.run();
        SkillLearningRegressionTest.run();
        WarshipRefitRegressionTest.run();
        WarshipPerformanceRegressionTest.run();
        RedundancyCleanupRegressionTest.run();
        HarvestTeleportIntegrityRegressionTest.run();
        PartyWarshipIntegrityRegressionTest.run();
        GameplayUxOptimizationRegressionTest.run();
        System.out.println("PASS: maintenance regression / "+checks+" checks; real GeckoLib loader, production interaction handlers, solid collision, non-occluding shells, helm variants, fluid definition, recipe codec and dock boundary diagnostics. No client/world launched.");
    }

    static void checkDockDiagnostics() throws Exception {
        var dock=new DockBounds(-10,10,64,-10,10);
        require(dock.containsHull(new BlockPos(-9,65,-9)),"first inner block accepted");
        require(dock.containsHull(new BlockPos(9,144,9)),"80th vertical block accepted");
        for(var pos:List.of(new BlockPos(-10,67,0),new BlockPos(10,67,0),new BlockPos(0,67,-10),new BlockPos(0,67,10),new BlockPos(11,67,0))){
            require(!dock.containsHull(pos),"raised hull on marker row still outside");
            var error=WarshipScanner.boundaryFailure(dock,pos);
            require(error.status()==WarshipScanResult.Status.OUT_OF_BOUNDS,"side boundary is not ground");
            require(error.messageKey().endsWith("horizontal_boundary"),"specific lateral diagnostic");
            require(error.issuePos().equals(pos),"exact offending coordinate");
            require(error.blocks().isEmpty()&&!error.valid(),"failure cannot be assembled");
        }
        var top=new BlockPos(0,145,0);
        require(!dock.containsHull(top),"81st vertical block rejected");
        require(WarshipScanner.boundaryFailure(dock,top).messageKey().endsWith("height_boundary"),"height distinguished from terrain");
        var ground=WarshipScanner.boundaryFailure(dock,new BlockPos(0,64,0));
        require(ground.status()==WarshipScanResult.Status.TERRAIN_ATTACHED,"actual base attachment still rejected");
        factory("warship_dock_marker");
        require(!WarshipScanner.isShipCandidate(factory("warship_dock_support").defaultBlockState()),"support cannot enter traversal");
        require(!WarshipScanner.isShipCandidate(factory("warship_dock_marker").defaultBlockState()),"marker cannot enter traversal");
        require(!WarshipScanner.isShipCandidate(Blocks.AIR.defaultBlockState()),"air gap stops traversal");
        require(!WarshipScanner.isShipCandidate(Blocks.WATER.defaultBlockState()),"fluid excluded");
        require(WarshipScanner.isShipCandidate(Blocks.STONE.defaultBlockState()),"stone hull retained");
        require(WarshipScanner.isShipCandidate(Blocks.DIRT.defaultBlockState()),"actual dirt contact is not silently ignored");
        for(String locale:List.of("zh_tw","en_us")){
            var lang=read("src/main/resources/assets/yichederrpg_warship/lang/"+locale+".json");
            for(var status:WarshipScanResult.Status.values())require(lang.has("screen.yichederrpg.warship_core.status."+status.name().toLowerCase(Locale.ROOT)),"localized status "+status+locale);
        }
    }
}
