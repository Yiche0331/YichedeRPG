package com.yichede.yichederrpg.warship;

import com.yichede.yichederrpg.progression.CombatBalance;
import com.yichede.yichederrpg.progression.LifeGrowthRules;
import com.yichede.yichederrpg.experience.ExperienceBalance;
import com.yichede.yichederrpg.attribute.*;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.attribute.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import java.nio.file.*;
import java.util.*;
import java.util.function.DoubleUnaryOperator;
import static com.yichede.yichederrpg.warship.MaintenanceRegressionTest.require;

/** Formula/integration-contract tests, not a live combat or multiplayer acceptance test. */
final class CombatBalanceRegressionTest {
    private static String read(String relative) throws Exception {
        return Files.readString(Path.of("src/main/java/com/yichede/yichederrpg/" + relative));
    }
    static void run() throws Exception {
        int before=MaintenanceRegressionTest.checks;
        List<DoubleUnaryOperator> curves=List.of(CombatBalance::attackSpeed,CombatBalance::moveSpeed,
                CombatBalance::criticalChance,CombatBalance::criticalDamage,CombatBalance::cooldown,
                v->CombatBalance.evasion(v,0),v->DefenseUtils.calcDiminishingReduction(v,90));
        double[] limits={100,40,80,500,60,60,90};
        for(int c=0;c<curves.size();c++){
            double previous=curves.get(c).applyAsDouble(0), delta=Double.MAX_VALUE;
            for(int stat=1;stat<=4000;stat++){
                double value=curves.get(c).applyAsDouble(stat), gain=value-previous;
                require(Double.isFinite(value)&&value<limits[c],"bounded primary stat contribution");
                require(gain>0&&gain<=delta+1e-9,"strictly positive diminishing gain, no early plateau");
                previous=value; delta=gain;
            }
        }
        require(DefenseUtils.calcDiminishingReduction(100,90)<DefenseUtils.calcDiminishingReduction(101,90),"extra vitality improves physical mitigation");
        require(DefenseUtils.calcDiminishingReduction(170,90)<50,"170 INT cannot cap magic mitigation");
        require(CombatBalance.moveSpeed(400)<40&&CombatBalance.attackSpeed(667)<100,"old secondary-stat plateaus removed");
        require(CombatBalance.soft(-1,90,240)==0&&CombatBalance.soft(Double.NaN,90,240)==0,"invalid rating safe");
        require(CombatBalance.soft(Double.POSITIVE_INFINITY,90,240)==90,"infinite rating bounded");

        // Real attribute container modifier ordering and final hard cap; additive equipment stays percentage points.
        var definition=new AttributeDefinition("mitigation",Component.literal("fixture"),0,0,90,false,"0");
        var attributes=new AttributeContainer();
        attributes.addModifier("mitigation",AttributeModifier.additive(Identifier.withDefaultNamespace("test_bonus"),10));
        double base=DefenseUtils.calcDiminishingReduction(240,90);
        require(base==45&&attributes.getValueWithBase("mitigation",base,definition)==55,"rating curve before equipment bonus exactly once");
        attributes.addModifier("mitigation",AttributeModifier.additive(Identifier.withDefaultNamespace("test_cap"),100));
        require(attributes.getValueWithBase("mitigation",base,definition)==90,"final equipment hard cap preserved");

        int previousLevel=1;
        for(int distance=0;distance<=26000;distance+=25){
            int level=CombatBalance.wildernessLevel(distance,0);
            require(level>=previousLevel&&level<=500,"fixed geography monotonic and capped");
            require(level==CombatBalance.wildernessLevel(-distance,0)&&level==CombatBalance.wildernessLevel(0,distance),"radial symmetry");
            previousLevel=level;
        }
        require(CombatBalance.wildernessLevel(0,0)==1&&CombatBalance.wildernessLevel(250,0)==1,"safe origin area");
        for(int threshold:List.of(20,50,100,200,300,400,500)){
            double boundary=250+(threshold-1)*50;
            require(CombatBalance.wildernessLevel(boundary-0.001,0)==threshold-1,"region below threshold "+threshold);
            require(CombatBalance.wildernessLevel(boundary,0)==threshold,"region threshold "+threshold);
        }
        require(CombatBalance.wildernessLevel(Double.MAX_VALUE,Double.MAX_VALUE)==500,"huge coordinates bounded");
        require(CombatBalance.level(-5)==1&&CombatBalance.level(501)==500,"dungeon/special mob input clamp");
        require(CombatBalance.monsterHealth(1)==1&&CombatBalance.monsterDamage(1)==1,"Lv1 base creature preserved");
        for(int level=1;level<=500;level++){
            require(ExperienceBalance.getPlayerProgressionMultiplier(level)==1,"no double level penalty");
            require(CombatBalance.levelRewardMultiplier(level,level)==1,"same-level full XP");
            require(CombatBalance.levelRewardMultiplier(level,500)==1,"no bonus multiplier to power-level through carried kills");
            double last=0;
            for(int mob=1;mob<=500;mob+=5){
                double multiplier=CombatBalance.levelRewardMultiplier(level,mob);
                require(multiplier>=0.05&&multiplier<=1&&multiplier>=last,"relative level decay bounded and monotonic");
                last=multiplier;
            }
            require(LifeGrowthRules.xpNeeded(level)==(int)Math.ceil(40+12.0*level+1.2*level*level),"level-up requirement unchanged");
            if(level>1){
                require(CombatBalance.monsterHealth(level)>CombatBalance.monsterHealth(level-1),"monster HP monotonic");
                require(CombatBalance.monsterDamage(level)>CombatBalance.monsterDamage(level-1),"monster damage monotonic");
            }
            int xp=CombatBalance.monsterExperience(level,1,1.35,1);
            require(xp==(int)Math.floor(20+6*Math.pow(level,1.35)),"configured monster XP baseline");
            require(CombatBalance.monsterExperience(level,1,1.35,0)==0,"disabled dungeon rewards remain zero");
        }
        require(CombatBalance.levelRewardMultiplier(400,390)==1,"ten-level gap is harmless at high level");
        require(CombatBalance.levelRewardMultiplier(100,90)==CombatBalance.levelRewardMultiplier(500,450),"proportional tolerance consistent");
        double lastXp=0,lastDamage=0;
        for(var rarity:Rarity.values()){
            require(rarity.getExpMultiplier()>=rarity.getMonsterHealthMultiplier(),"elite XP covers extra base HP cost");
            require(rarity.getExpMultiplier()>lastXp&&rarity.getMonsterDamageMultiplier()>lastDamage,"rarity progression ordered");
            lastXp=rarity.getExpMultiplier();lastDamage=rarity.getMonsterDamageMultiplier();
        }
        require(CombatBalance.reward(Double.MAX_VALUE)==Integer.MAX_VALUE,"XP saturated, not integer wrap");
        require(CombatBalance.reward(Double.NaN)==0&&CombatBalance.reward(-1)==0&&CombatBalance.reward(0)==0,"invalid/zero XP cannot become one");
        require(CombatBalance.monsterExperience(500,7.5,10,100)==Integer.MAX_VALUE,"extreme config safe");

        String api=read("attribute/AttributeAPIImpl.java");
        require(api.contains("double defense = getAttribute(player, AttributeTypes.DEFENSE);"),"panel and physical mitigation share authoritative defense");
        require(!api.contains("baseReduction += Math.floor(intelligence"),"removed second unbounded intelligence mitigation bonus");
        require(api.contains("amount <= 0 ||"),"nonpositive point allocation rejected");
        for(String path:List.of("attribute/DefenseEventHandler.java","monster/MonsterDefenseHandler.java","attribute/AttributeEventHandler.java"))
            require(!read(path).contains("event.getOriginalDamage()"),"mitigation never resurrects zeroed damage");
        require(read("attribute/DefenseEventHandler.java").contains("&& !riftGuardianDamage && !isMagic"),"magic defense is not skipped for armor-bypassing spells");
        require(read("attribute/DefenseEventHandler.java").contains("DamageTypeTags.BYPASSES_INVULNERABILITY"),"true bypass still respected");
        require(read("monster/MonsterDefenseHandler.java").contains("DefenseUtils.isMagic(event.getSource())"),"player/monster penetration share magic classification");
        String balance=read("experience/ExperienceBalance.java"), event=read("experience/ExperienceEventHandler.java");
        require(balance.contains("xpBaseExponent.get()")&&balance.contains("dungeonExpMultiplier.get()"),"config multipliers actually wired");
        require(balance.contains("globalExpPenalty.get()")&&!event.contains("globalExpPenalty.get()"),"global reward multiplier applied once");
        List<String> sources=List.of("fivedomain/FiveDomainBossManager.java","quest/QuestAPIImpl.java","quest/TutorialQuestManager.java",
                "quest/SpiritVeinMainQuestManager.java","dungeon/DungeonMiningLootHandler.java","dungeon/DungeonEncounterManager.java",
                "spiritvein/SpiritVeinPhenomenonManager.java","nest/NestEventManager.java","experience/ExperienceEventHandler.java");
        for(String path:sources) require(!read(path).contains(".giveExperiencePoints(")&&read(path).contains("grantExperienceAndGetActual("),"reward source centralized "+path);
        require(read("progression/LifeProgression.java").contains("player.giveExperiencePoints((int) carry)"),"breakthrough earned carry excluded from multiplier");
        String pool=read("blockentity/SpiritPoolBlockEntity.java");
        require(pool.indexOf("previewReward(player, experienceReward)")<pool.indexOf("data.consumeLiquid(level, liquidCost)"),"cultivation preflight before consuming liquid");
        require(read("monster/MonsterAPIImpl.java").contains("CombatBalance.level(level)"),"native monster initialization level clamp");
        require(read("dungeon/DungeonManager.java").contains("mapToInt(PlayerEffectiveLevel::forDungeonScaling).max()"),"dungeon recommendation uses highest member, frozen before entry");
        System.out.println("PASS: combat balance / "+(MaintenanceRegressionTest.checks-before)+" assertions. Production curves, native modifier container, region thresholds and source contracts; not live combat acceptance.");
        System.out.println("level,xp_to_next,common_xp,legendary_xp,health_scale,damage_scale,physical_reduction_at_equal_vit");
        for(int level:List.of(1,20,50,100,200,300,400,499))
            System.out.println(level+","+LifeGrowthRules.xpNeeded(level)+","+CombatBalance.monsterExperience(level,1,1.35,1)+","+
                    CombatBalance.monsterExperience(level,Rarity.LEGENDARY.getExpMultiplier(),1.35,1)+","+
                    CombatBalance.monsterHealth(level)+","+CombatBalance.monsterDamage(level)+","+DefenseUtils.calcDiminishingReduction(level,90));
    }
}
