package com.yichede.yichederrpg.warship;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.skill.*;
import com.yichede.yichederrpg.registry.SkillBookVariants;
import com.yichede.yichederrpg.skill.*;
import com.yichede.yichederrpg.skill.skills.*;
import com.yichede.yichederrpg.progression.LifeRank;
import com.yichede.yichederrpg.item.SkillPageExchange;
import com.yichede.yichederrpg.job.PlayerClass;
import com.mojang.serialization.JsonOps;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;
import static com.yichede.yichederrpg.warship.MaintenanceRegressionTest.require;

/** Actual skill definitions, pure production rules, native persistence and entry-point contracts; no live player world. */
final class SkillLearningRegressionTest {
    private static String source(String file) throws Exception {
        return Files.readString(Path.of("src/main/java/com/yichede/yichederrpg/"+file+".java"));
    }
    static void run() throws Exception {
        int before=MaintenanceRegressionTest.checks;
        Map<String,Skill> skills=new TreeMap<>();
        loadConstructors(skills,"skill/SkillModule","com.yichede.yichederrpg.skill.skills.");
        loadConstructors(skills,"firearm/FirearmModule","com.yichede.yichederrpg.firearm.skill.");
        ThirdJobActiveSkill.createAll().forEach(s->skills.put(s.getStringId(),s));
        for(var type:ElementWingFlightSkill.WingType.values()){
            var skill=new ElementWingFlightSkill(type);skills.put(skill.getStringId(),skill);
        }
        Set<String> books=new TreeSet<>();SkillBookVariants.all().forEach(e->books.add(e.skillId()));
        require(skills.size()==92,"all 92 actual registered skill definitions loaded");
        require(skills.keySet().equals(books),"every actual skill has exactly one book entry");
        require(skills.keySet().equals(SkillLearningRules.levels().keySet()),"no missing/obsolete learning table entries");
        EnumMap<LifeRank,Integer> distribution=new EnumMap<>(LifeRank.class);
        for(Skill skill:skills.values()){
            String id=skill.getStringId();int required=SkillLearningRules.level(id);LifeRank rank=SkillLearningRules.rank(id);
            distribution.merge(rank,1,Integer::sum);
            require(required>=1 && required<=450,"learning before final 500 cap");
            require(required>=rank.firstLevel() && required<=rank.lastLevel(),"level mapped to its true life-rank band");
            require(SkillClassRequirementHelper.requiredTotalGrowthLevel(skill)==required,"UI uses same level");
            require(SkillClassRequirementHelper.requiredLifeRank(skill)==rank,"UI uses same rank");
            require(SkillClassRequirementHelper.requiredClasses(skill).isEmpty(),"no class learning gate");
            for(LifeRank completed:LifeRank.values())for(int level=0;level<=500;level++){
                boolean expected=level>=required && completed.ordinal()>=rank.ordinal();
                require(SkillLearningRules.eligible(id,level,completed)==expected,"independent level AND completed breakthrough");
            }
            require(!SkillLearningRules.eligible(id,required-1,rank),"one below");
            require(SkillLearningRules.eligible(id,required,rank),"at threshold");
            require(SkillLearningRules.eligible(id,required+1,rank),"one above");
            if(rank.ordinal()>0)require(!SkillLearningRules.eligible(id,500,LifeRank.byId(rank.ordinal()-1)),"raw high level cannot bypass breakthrough");
            require(SkillLearningRules.reading(skill,null,required-1,rank,false)==SkillLearningRules.ReadResult.REQUIREMENTS,"no book consumed below threshold");
            require(SkillLearningRules.reading(skill,null,required,rank,false)==SkillLearningRules.ReadResult.LEARN,"first book learns");
            require(SkillLearningRules.reading(skill,null,1,LifeRank.MORTAL,true)==SkillLearningRules.ReadResult.LEARN,"explicit GM testing bypass retained");
            var learned=LearnedSkill.create(id);
            int limit=SkillLearningRules.bookLimit(skill);
            require(limit==skill.getMaxLevel(),"cumulative book limit, not sum of all upgrade steps");
            for(int n=1;n<limit;n++){
                require(SkillLearningRules.reading(skill,learned,required,rank,false)==SkillLearningRules.ReadResult.ADD_BOOK,"duplicate recorded while useful");
                learned=learned.addBook();
                require(learned.level()==1 && learned.usageCount()==0,"reading never directly levels or adds proficiency");
            }
            if(skill.getMaxLevel()>1){
                require(SkillLearningRules.reading(skill,learned,required,rank,false)==SkillLearningRules.ReadResult.BOOKS_STORED,"stored enough rejects further book");
                var upgraded=learned.levelUp();require(upgraded.booksUsed()==limit,"level up preserves recorded books");
                int cap=SkillClassRequirementHelper.maxLevelFor(rank,skill);
                if(cap<skill.getMaxLevel()){
                    var capped=new LearnedSkill(id,cap,123,1);
                    require(SkillLearningRules.reading(skill,capped,required,rank,false)==SkillLearningRules.ReadResult.ADD_BOOK,"rank cap permits future useful books");
                    var added=capped.addBook();require(added.level()==cap && added.usageCount()==123,"rank cap preserves both progress counters");
                }
            }
            var maxed=new LearnedSkill(id,skill.getMaxLevel(),900,0);
            require(SkillLearningRules.reading(skill,maxed,500,LifeRank.ORIGIN,false)==SkillLearningRules.ReadResult.FINAL_MAX,"final max denies even when potion path left zero books");
            var stored=new LearnedSkill(id,1,73,Math.max(limit,Integer.MAX_VALUE));
            require(SkillLearningRules.reading(skill,stored,500,LifeRank.ORIGIN,false)!=SkillLearningRules.ReadResult.ADD_BOOK,"overflow cannot consume extra books");
            var encoded=LearnedSkill.CODEC.encodeStart(JsonOps.INSTANCE,learned).getOrThrow();
            require(LearnedSkill.CODEC.parse(JsonOps.INSTANCE,encoded).getOrThrow().equals(learned),"native saved skill counters roundtrip");
        }
        require(distribution.size()==7,"all life-rank bands populated");
        for(String starter:List.of("ground_stomp","stone_throw","mana_bolt"))require(SkillLearningRules.level("yichederrpg:"+starter)==1,"starter/tutorial access retained");
        for(String flight:List.of("sword_flight","wind_wings","shadow_wings","thunder_wings","spirit_aura_wings"))require(SkillLearningRules.level("yichederrpg:"+flight)==100,"flight family uses common gate");
        require(!SkillLearningRules.eligible("yichederrpg:missing",500,LifeRank.ORIGIN),"undefined skills fail closed, no default level 1");
        require(SkillLearningRules.reading(null,null,500,LifeRank.ORIGIN,false)==SkillLearningRules.ReadResult.UNKNOWN,"missing skill fails without consumption");

        // Isolated API fixture for the real exchange catalog, restored before other maintenance tests.
        var registryField=RPGSystemAPI.class.getDeclaredField("API_REGISTRY");registryField.setAccessible(true);
        @SuppressWarnings("unchecked") Map<Class<?>,Object> registry=(Map<Class<?>,Object>)registryField.get(null);
        Object previous=registry.get(ISkillAPI.class);
        try{
            var api=new SkillAPIImpl();skills.values().forEach(api::registerSkill);RPGSystemAPI.registerAPI(ISkillAPI.class,api);
            require(!api.learnSkill(null,"yichederrpg:mana_bolt"),"API rejects absent player");
            var offers=SkillPageExchange.offersFor(PlayerClass.NONE,PlayerClass.NONE);
            require(offers.size()==92,"all skills previewable regardless of legacy class; no hidden novice books");
            for(PlayerClass type:PlayerClass.values())require(SkillPageExchange.offersFor(type,type).size()==92,"catalog independent of profession");
            Set<String> catalog=new HashSet<>();
            for(int group=1;group<=4;group++)for(var offer:SkillPageExchange.offersForStage(PlayerClass.NONE,PlayerClass.NONE,group)){
                require(catalog.add(offer.entry().skillId()),"catalog ranges do not duplicate");
                require(SkillPageExchange.shopStageFor(offer)==SkillLearningRules.catalogGroup(SkillLearningRules.level(offer.entry().skillId())),"catalog labels use new ranges");
            }
            require(catalog.equals(books),"four range tabs lose no skills");
            require(!SkillPageExchange.canLearn(null,offers.getFirst()),"exchange missing player fails closed");
        }finally{if(previous==null)registry.remove(ISkillAPI.class);else registry.put(ISkillAPI.class,previous);}

        String item=source("item/SkillBookItem"),api=source("skill/SkillAPIImpl"),exchange=source("item/SkillPageExchange");
        require(item.indexOf("SkillLearningRules.reading")<item.indexOf("learned.addBook()") && item.indexOf("SkillLearningRules.reading")<item.indexOf("stack.shrink(1)"),"read decision precedes counters and consumption");
        require(item.contains("learningFailureMessage") && !item.contains("canUseCurrentWeapon"),"complete failures, no held-weapon learning condition");
        require(api.contains("player.level().isClientSide()") && api.contains("SkillClassRequirementHelper.canLearn(player, skill)"),"all normal learn API paths are server-authoritative");
        require(exchange.indexOf("!SkillClassRequirementHelper.canLearn(player, skill)")<exchange.indexOf("!consumePages(player"),"exchange level AND rank before payment");
        require(source("quest/TutorialQuestManager").contains("skillApi.get().learnSkill(player, skillId)"),"starter uses guarded API");
        require(!source("job/ClassQuestManager").contains("api.learnSkill")
                && !source("job/ClassQuestManager").contains("giveClassRewards"),"retired promotion cannot grant skills or bypass learning gates");
        require(source("client/gui/screen/SkillPageExchangeScreen").contains("SkillPageExchange.canLearn(Minecraft.getInstance().player, offer)"),"exchange UI and server agree");
        require(source("client/gui/screen/SkillBookSelectionScreen").contains("SkillLearningTooltip.description") && source("client/SkillLearningTooltip").contains("ItemTooltipEvent"),"selection and hover share learning explanations");
        require(!source("skill/SkillLearningRules").contains("SkillProgressionTiers"),"old advancement buckets do not gate learning");
        require(!source("client/gui/screen/RPGMenuScreen").contains("\\u76ee\\u524d\\u8f49\\u8077\\u968e\\u6bb5"),"menu no longer calls life rank a job advancement");
        for(String locale:List.of("zh_tw","zh_cn","en_us")){
            var lang=MaintenanceRegressionTest.read("src/main/resources/assets/yichederrpg/lang/"+locale+".json");
            for(String key:List.of("requirement","unknown","need_level","need_rank","denied","free","casting_weapon","final_max","books_stored","book_added","action_learn","action_locked","action_add","progress","books","rank_cap","rank_cap_short","next_upgrade","essence","acquire_only","catalog.1","catalog.2","catalog.3","catalog.4"))
                require(lang.has("skill_learning.yichederrpg."+key),"learning localization complete "+locale+" "+key);
        }
        System.out.println("Learning distribution: "+distribution);
        System.out.println("Skill learning regression PASS: 92 real skills / "+(MaintenanceRegressionTest.checks-before)+" checks; no live client/server world.");
    }
    private static void loadConstructors(Map<String,Skill> skills,String file,String prefix)throws Exception{
        var matcher=Pattern.compile("new ([A-Za-z]+Skill)\\(\\)").matcher(source(file));
        while(matcher.find()){
            Skill skill=(Skill)Class.forName(prefix+matcher.group(1)).getConstructor().newInstance();
            skills.put(skill.getStringId(),skill);
        }
    }
}
