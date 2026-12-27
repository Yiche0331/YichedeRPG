package com.yichede.yichederrpg.warship;

import com.google.gson.*;
import com.mojang.serialization.JsonOps;
import com.yichede.yichederrpg.progression.*;
import com.yichede.yichederrpg.experience.ExperienceBalance;
import com.yichede.yichederrpg.skill.SkillClassRequirementHelper;
import com.yichede.yichederrpg.skilltree.SkillTreeRules;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.*;
import com.yichede.yichederrpg.network.packet.*;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import java.nio.file.*;
import java.util.*;
import static com.yichede.yichederrpg.warship.MaintenanceRegressionTest.require;

/** Production arithmetic/state/native codecs; no game client or user world is opened. */
final class LifeProgressionRegressionTest {
    private static String source(String relative) throws Exception {
        return Files.readString(Path.of("src/main/java/com/yichede/yichederrpg/" + relative));
    }
    private static Skill skill(String id, int max) {
        return new Skill(Identifier.fromNamespaceAndPath("yichederrpg", id), Component.literal(id), SkillType.ACTIVE, Rarity.LEGENDARY, max) {
            public int getManaCost(int level) { return 1; }
            public int getCooldown(int level) { return 20; }
            public Component getDescription(int level) { return Component.literal("fixture"); }
        };
    }
    static void run() throws Exception {
        int startChecks = MaintenanceRegressionTest.checks;
        int[] thresholds = {1,20,50,100,200,300,400};
        boolean[] covered = new boolean[501];
        for (LifeRank rank : LifeRank.values()) {
            require(rank.firstLevel()==thresholds[rank.ordinal()], "approved rank threshold " + rank);
            for(int level=rank.firstLevel(); level<=rank.lastLevel(); level++) {
                require(!covered[level], "rank ranges never overlap"); covered[level]=true;
                require(LifeGrowthRules.totalXp(level+1)-LifeGrowthRules.totalXp(level)==(level==500?0:LifeGrowthRules.xpNeeded(level)), "prefix XP " + level);
                require(ExperienceBalance.getXpNeededForLevel(null, level)==LifeGrowthRules.xpNeeded(level), "player-independent XP " + level);
                require(ExperienceBalance.getTotalExperienceForLevel(null,level)==LifeGrowthRules.totalXp(level), "shared total XP " + level);
                require(LifeGrowthRules.xpNeeded(level)>LifeGrowthRules.xpNeeded(level-1), "strictly rising XP");
                require(LifeGrowthRules.pointBudget(level,5)>LifeGrowthRules.pointBudget(level-1,5), "continuous point budget");
            }
            require(LifeGrowthRules.rankProgress(rank,rank.firstLevel(),0,0)==0, "rank starts empty");
            LifeGrowthState state=new LifeGrowthState(rank.ordinal(),0);
            require(state.addReserve(-1)==0 && state.reserve()==0, "negative reserve ignored");
            require(state.advance(rank.ordinal(), rank.lastLevel())==-1, "no free breakthrough");
            if(!rank.hasNext()) {
                require(state.addReserve(Long.MAX_VALUE)==0 && !state.ready(500), "terminal rank no reserve or breakthrough");
                require(LifeGrowthRules.rankProgress(rank,500,0,0)==1, "500 full progress");
                continue;
            }
            int needed=LifeGrowthRules.xpNeeded(rank.lastLevel());
            state.addReserve(needed-1);
            require(!state.ready(rank.lastLevel()), "one XP below requirement");
            state.addReserve(1);
            require(state.ready(rank.lastLevel()) && !state.ready(rank.lastLevel()-1), "only exact boundary ready");
            require(state.advance(rank.ordinal()+1,rank.lastLevel())==-1, "stale or forged expected rank rejected");
            require(state.rank()==rank && state.reserve()==needed, "rejection cannot mutate state");
            require(LifeGrowthRules.rankProgress(rank,rank.lastLevel(),0,state.reserve())==1, "complete rank bar matches readiness");
            state.addReserve(Long.MAX_VALUE);
            require(state.reserve()==LifeGrowthRules.reserveLimit(rank), "overflow bounded without long overflow");
            long before=state.reserve();
            var encoded=LifeGrowthState.CODEC.codec().encodeStart(JsonOps.INSTANCE,state).getOrThrow();
            state=LifeGrowthState.CODEC.codec().parse(JsonOps.INSTANCE,encoded).getOrThrow();
            require(state.rank()==rank && state.reserve()==before, "persistent rank/reserve codec round trip");
            long carry=state.advance(rank.ordinal(),rank.lastLevel());
            require(carry==LifeGrowthRules.xpNeeded(rank.next().firstLevel()), "one next level maximum carry");
            require(needed+carry==before && state.reserve()==0 && state.rank()==rank.next(), "breakthrough conserves XP");
            require(state.advance(rank.ordinal(),rank.lastLevel())==-1, "replayed request cannot advance twice");
            double middle=LifeGrowthRules.rankProgress(rank,(rank.firstLevel()+rank.lastLevel())/2,0,0);
            require(middle>=0 && middle<0.5, "rank progress weighted by XP, not linear level count");
        }
        for(int level=1;level<=500;level++)require(covered[level], "all 500 levels covered");
        require(LifeGrowthRules.pointBudget(500,5)==2999, "default 500 point budget");
        require(LifeGrowthRules.pointBudget(Integer.MAX_VALUE,5)==2999, "point budget cap");
        for(int level=1;level<=500;level++) {
            int tier=com.yichede.yichederrpg.equipment.EquipmentProgression.tierForTotalLevel(level);
            int local=com.yichede.yichederrpg.equipment.EquipmentProgression.localLevel(level);
            require(com.yichede.yichederrpg.equipment.EquipmentProgression.tierBaseGrowthLevel(tier)+local==level,"equipment levels never wrap after 400");
        }
        require(Double.isFinite(LifeGrowthRules.rankProgress(LifeRank.MORTAL,1,Double.NaN,0)), "malformed fraction safe");
        require(LifeGrowthState.CODEC.codec().parse(JsonOps.INSTANCE,JsonParser.parseString("{\"rank\":99}")).error().isPresent(), "invalid saved rank rejected");
        var negative=LifeGrowthState.CODEC.codec().parse(JsonOps.INSTANCE,JsonParser.parseString("{\"rank\":1,\"reserveXp\":-42}")).getOrThrow();
        require(negative.reserve()==0, "negative saved XP bounded");
        Random random=new Random(173);
        for(int i=0;i<2000;i++) {
            LifeRank rank=LifeRank.values()[random.nextInt(7)];
            int level=rank.firstLevel()+random.nextInt(rank.lastLevel()-rank.firstLevel()+1);
            double fraction=level==rank.lastLevel()?0:random.nextDouble();
            int incoming=random.nextBoolean()?Integer.MAX_VALUE:random.nextInt(1_000_000);
            int nativeRoom=LifeGrowthRules.xpToLevel(level,fraction,rank.lastLevel());
            long slow=0;
            if(level<rank.lastLevel()){
                slow=(long)Math.ceil((1-fraction)*LifeGrowthRules.xpNeeded(level));
                for(int j=level+1;j<rank.lastLevel();j++)slow+=LifeGrowthRules.xpNeeded(j);
            }
            require(nativeRoom==slow, "constant-time XP room matches reference sum");
            int nativeAdded=Math.min(incoming,nativeRoom);
            var state=new LifeGrowthState(rank.ordinal(),random.nextLong(Math.max(1,LifeGrowthRules.reserveLimit(rank)+1)));
            long previous=state.reserve(), added=state.addReserve((long)incoming-nativeAdded);
            require(state.reserve()==previous+added && state.reserve()<=LifeGrowthRules.reserveLimit(rank), "random bounded deposit");
            long discarded=(long)incoming-nativeAdded-added;
            require(discarded>=0 && nativeAdded+added+discarded==incoming, "random split conserves all XP");
        }
        for(String id:List.of("mana_bolt","arrow_rain","sword_flight","shadow_wings","meteor_spell","judgment_gun_array")) {
            var skill=skill(id,20); int previous=0;
            for(var rank:LifeRank.values()) {
                int cap=SkillClassRequirementHelper.maxLevelFor(rank,skill);
                require(cap>=previous && cap<=20, "skill cap monotonic "+id); previous=cap;
                require(SkillClassRequirementHelper.effectiveLevel(rank,skill,99)==cap, "learned levels bounded "+id);
            }
            require(previous==20,"Origin full skill cap");
        }
        require(SkillClassRequirementHelper.canUse(LifeRank.MORTAL,skill("mana_bolt",20)),"basic styles available early");
        require(!SkillClassRequirementHelper.canUse(LifeRank.TRANSCENDENT,skill("sword_flight",20)),"flight remains gated");
        require(SkillClassRequirementHelper.canUse(LifeRank.ASCENDANT,skill("sword_flight",20)),"flight at 100");
        require(!SkillClassRequirementHelper.canUse(LifeRank.ASCENDANT,skill("meteor_spell",20)),"greater powers gated");
        require(!SkillClassRequirementHelper.canUse(LifeRank.EXALTED,skill("meteor_spell",20)),"meteor now reserved for astral");
        require(SkillClassRequirementHelper.canUse(LifeRank.ASTRAL,skill("meteor_spell",20)),"meteor at 300");
        require(SkillTreeRules.totalPoints(LifeRank.ASCENDANT,199)==0,"tree before unlock");
        require(SkillTreeRules.totalPoints(LifeRank.EXALTED,200)==1,"tree first point");
        require(SkillTreeRules.totalPoints(LifeRank.ORIGIN,500)==61,"tree smooth growth through 500");
        for(var rank:LifeRank.values()) {
            var packet=new LifeProgressionPacket(rank.ordinal(),LifeGrowthRules.reserveLimit(rank),200);
            var buffer=new FriendlyByteBuf(Unpooled.buffer());
            try { LifeProgressionPacket.STREAM_CODEC.encode(buffer,packet); require(packet.equals(LifeProgressionPacket.STREAM_CODEC.decode(buffer)),"snapshot native codec"); }
            finally { buffer.release(); }
            var request=new RequestLifeBreakthroughPacket(rank.ordinal()); buffer=new FriendlyByteBuf(Unpooled.buffer());
            try { RequestLifeBreakthroughPacket.STREAM_CODEC.encode(buffer,request); require(request.equals(RequestLifeBreakthroughPacket.STREAM_CODEC.decode(buffer)),"request native codec"); }
            finally { buffer.release(); }
        }
        LifeProgressionClient.update(5,Long.MAX_VALUE,999);
        require(LifeProgressionClient.reserve()==LifeGrowthRules.reserveLimit(LifeRank.ASTRAL) && LifeProgressionClient.trialTicks()==200,"client snapshot clamped");
        LifeProgressionClient.clear();
        require(LifeProgressionClient.rank()==LifeRank.MORTAL && LifeProgressionClient.reserve()==0,"logout clears snapshot");
        for(String locale:List.of("zh_tw","zh_cn","en_us")) {
            var lang=MaintenanceRegressionTest.read("src/main/resources/assets/yichederrpg/lang/"+locale+".json");
            for(var rank:LifeRank.values())require(lang.has(rank.translationKey()),"rank localized "+locale);
            require(lang.has("life_growth.yichederrpg.max_level"),"localized cap "+locale);
            if(locale.equals("zh_tw"))require(lang.get("life_growth.yichederrpg.max_level").getAsString().equals("已達當前版本最高等級"),"exact user-requested max text");
            require(!lang.get("quest.yichederrpg.tutorial.become_apprentice.desc").getAsString().contains("50"),"tutorial no retired level-50 promotion");
        }
        String life=source("progression/LifeProgression.java"), attachment=source("registry/ModAttachments.java");
        require(attachment.replaceAll("\\s+", "").contains("LifeGrowthState.CODEC).copyOnDeath()"),"growth saved and copied on death");
        for(String condition:List.of("!safeToChannel(player)","player.level() != trial.level","distanceToSqr(trial.origin)","!ready(player)","!hasMaterials(player, trial.rank)","event.getHealthDamage() > 0","PlayerLoggedOutEvent","PlayerChangedDimensionEvent"))
            require(life.contains(condition),"authoritative trial guard contract "+condition);
        require(life.contains("TRIALS.remove(player.getUUID())") && life.contains("state.advance(trial.rank.ordinal()"),"one-shot trial completion");
        require(source("network/packet/RequestLifeBreakthroughPacket.java").contains("context.enqueueWork"),"server-thread request contract");
        require(source("client/gui/screen/LifeProgressionScreen.java").contains("font.split") && source("client/gui/screen/LifeProgressionScreen.java").contains("enableScissor"),"wrapped/scrollable layout contract");
        require(!source("item/SkillBookItem.java").contains("isWithinApprenticeRarityLimit"),"no obsolete apprenticeship penalty");
        require(source("event/LevelUpHandler.java").contains("normalizeUpcomingLevelBudget"),"pre-commit level event uses target point budget");
        System.out.println("PASS: life progression / "+(MaintenanceRegressionTest.checks-startChecks)+" checks. Arithmetic, state, codecs and source contracts only; no live multiplayer/save acceptance.");
    }
}
