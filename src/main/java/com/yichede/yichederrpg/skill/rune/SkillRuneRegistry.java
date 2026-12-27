package com.yichede.yichederrpg.skill.rune;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.Skill;
import com.yichede.yichederrpg.api.skill.SkillRuneDefinition;
import com.yichede.yichederrpg.api.skill.SkillType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public final class SkillRuneRegistry {
    private static final Map<String, SkillRuneDefinition> RUNES = new LinkedHashMap<>();
    private static final Map<String, RuneProfile> UNIQUE_PROFILES = createUniqueProfiles();

    static {
        registerDefaults();
    }

    private SkillRuneRegistry() {
    }

    public static SkillRuneDefinition register(SkillRuneDefinition definition) {
        SkillRuneDefinition previous = RUNES.put(definition.stringId(), definition);
        if (previous != null) {
            YiCheDeRPG.LOGGER.warn("Replaced duplicate skill rune definition {}", definition.stringId());
        }
        return definition;
    }

    public static Optional<SkillRuneDefinition> get(String runeId) {
        if (runeId == null || runeId.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(RUNES.get(runeId));
    }

    public static Collection<SkillRuneDefinition> all() {
        return List.copyOf(RUNES.values());
    }

    public static List<SkillRuneDefinition> forSkill(String skillId) {
        if (skillId == null || skillId.isBlank()) {
            return List.of();
        }
        List<SkillRuneDefinition> result = new ArrayList<>();
        for (SkillRuneDefinition definition : RUNES.values()) {
            if (definition.matchesSkill(skillId)) {
                result.add(definition);
            }
        }
        result.sort(Comparator
                .comparing((SkillRuneDefinition definition) -> definition.rarity().ordinal()).reversed()
                .thenComparing(SkillRuneDefinition::stringId));
        return result;
    }

    public static List<SkillRuneDefinition> fiveDomainPool() {
        return List.copyOf(RUNES.values());
    }

    public static void ensureSkillCoverage(Skill skill) {
        if (skill == null || !forSkill(skill.getStringId()).isEmpty()) {
            return;
        }
        RuneProfile profile = UNIQUE_PROFILES.get(skill.getStringId());
        if (profile != null) {
            register(profiledRune(skill, profile));
            return;
        }
        YiCheDeRPG.LOGGER.warn("Skill {} has no dedicated rune profile; using upgrade-safe placeholder", skill.getStringId());
        register(futurePlaceholderRune(skill));
    }

    public static List<String> missingCoverage(Collection<Skill> skills) {
        if (skills == null || skills.isEmpty()) {
            return List.of();
        }
        Set<String> coveredSkillIds = RUNES.values().stream()
                .map(SkillRuneDefinition::skillId)
                .collect(Collectors.toSet());
        return skills.stream()
                .map(Skill::getStringId)
                .filter(skillId -> !coveredSkillIds.contains(skillId))
                .sorted()
                .toList();
    }

    private static Map<String, RuneProfile> createUniqueProfiles() {
        Map<String, RuneProfile> profiles = new LinkedHashMap<>();
        put(profiles, "life_steal", "血契回流符文", "讓生命汲取更偏向連戰續航，命中後的吸血節奏更穩。",
                Rarity.UNCOMMON, "frost", 0.03D, 0.0D, 0.01D);
        put(profiles, "health_regen", "春息復甦符文", "強化自然回復的穩定感，適合長時間探索與副本消耗戰。",
                Rarity.RARE, "plains", 0.0D, 0.02D, 0.02D);
        put(profiles, "thorns", "棘甲反噬符文", "讓反傷節奏更銳利，受擊時把壓力回敬給近身敵人。",
                Rarity.COMMON, "plains", 0.02D, 0.0D, 0.01D);
        put(profiles, "holy_counter", "聖裁回擊符文", "將反擊轉為聖光裁決，保留防守後反打的核心手感。",
                Rarity.EPIC, "end", 0.04D, 0.0D, 0.02D);
        put(profiles, "heal", "靈泉療癒符文", "讓治癒技能更省資源，適合副本中維持隊伍節奏。",
                Rarity.UNCOMMON, "plains", 0.0D, 0.04D, 0.01D);
        put(profiles, "arrow_rain", "驟雨箭幕符文", "提升箭雨爆發窗口，讓遠程壓制更容易接上下一輪攻勢。",
                Rarity.UNCOMMON, "desert", 0.04D, 0.0D, 0.02D);
        put(profiles, "fireball_spell", "裂焰火球符文", "火球命中後追加裂焰爆發，讓法師起手技能也能形成清群壓力。",
                Rarity.COMMON, "fire", 0.04D, 0.01D, 0.01D);
        put(profiles, "mana_bolt", "星屑魔彈符文", "魔力彈命中後產生星屑濺射，讓低階法術更適合連續點殺。",
                Rarity.COMMON, "end", 0.02D, 0.03D, 0.01D);
        put(profiles, "lightning_spell", "連鎖雷矛符文", "雷擊命中後跳向附近敵人，讓單點雷法轉成短距離連鎖壓制。",
                Rarity.RARE, "fire", 0.05D, 0.0D, 0.02D);
        put(profiles, "freeze_spell", "霜封新星符文", "冰凍術在命中點擴散寒霜，讓控場從單體定身變成小範圍封鎖。",
                Rarity.RARE, "frost", 0.02D, 0.02D, 0.03D);
        put(profiles, "charged_shot", "蓄勢貫矢符文", "蓄力射擊釋放後附帶貫穿尾流，讓滿蓄命中更有穿線收益。",
                Rarity.UNCOMMON, "desert", 0.04D, 0.0D, 0.02D);
        put(profiles, "ground_stomp", "震地裂環符文", "震地踐踏會推出裂環衝擊，讓近身清怪與打斷更穩。",
                Rarity.COMMON, "plains", 0.03D, 0.0D, 0.02D);
        put(profiles, "stone_throw", "碎岩飛礫符文", "投石命中後迸出碎岩飛礫，讓基礎遠程技能也能補上小範圍壓制。",
                Rarity.COMMON, "plains", 0.03D, 0.0D, 0.01D);
        put(profiles, "blade_storm", "旋刃護身符文", "把刃風維持在身側，近戰連段時更容易形成穩定輸出。",
                Rarity.RARE, "plains", 0.04D, 0.0D, 0.02D);
        put(profiles, "berserk", "狂血沸騰符文", "壓低防守換取更強爆發，讓狂暴狀態更適合短時間決戰。",
                Rarity.RARE, "fire", 0.05D, 0.0D, 0.01D);
        put(profiles, "mana_shield", "星幕護盾符文", "讓魔力護盾更偏向消耗管理，受到壓力時更容易撐住。",
                Rarity.RARE, "end", 0.0D, 0.04D, 0.02D);
        put(profiles, "poison_touch", "蝕毒觸痕符文", "強化毒性累積節奏，適合對高血量敵人慢慢磨穿。",
                Rarity.UNCOMMON, "desert", 0.03D, 0.0D, 0.02D);
        put(profiles, "combo_master", "連勢節拍符文", "讓連擊收益更集中，適合維持貼身攻擊的節奏型打法。",
                Rarity.UNCOMMON, "plains", 0.03D, 0.0D, 0.02D);
        put(profiles, "frost_aura", "霜環凝息符文", "強化冰霜光環的控場頻率，讓近身敵人更難貼住你。",
                Rarity.RARE, "frost", 0.02D, 0.0D, 0.03D);
        put(profiles, "indomitable_will", "不屈魂印符文", "把瀕死保命轉為更可靠的副本容錯，適合守關與開荒。",
                Rarity.EPIC, "plains", 0.0D, 0.0D, 0.04D);
        put(profiles, "dual_wield_combo", "雙刃交鳴符文", "強化雙持連段的交替節奏，讓副手攻勢更像真正的第二刀。",
                Rarity.RARE, "desert", 0.04D, 0.0D, 0.02D);
        put(profiles, "backstab_mastery", "背襲影痕符文", "把背刺判定的收益集中到瞬間爆發，適合繞背暗殺。",
                Rarity.RARE, "end", 0.05D, 0.0D, 0.01D);
        put(profiles, "bleeding_cut", "裂創血線符文", "讓流血效果更偏向持續壓迫，適合打斷敵人的恢復節奏。",
                Rarity.RARE, "desert", 0.03D, 0.0D, 0.02D);
        put(profiles, "execution", "斷命收割符文", "強化收尾斬殺感，敵人血量越低越能放大處決價值。",
                Rarity.EPIC, "end", 0.05D, 0.0D, 0.02D);
        put(profiles, "critical_strike", "破綻會心符文", "把會心攻擊推向更穩定的爆擊收益，適合高攻速武器。",
                Rarity.RARE, "desert", 0.04D, 0.0D, 0.01D);
        put(profiles, "treasure_hunter", "秘藏嗅覺符文", "讓探索型技能更偏向裂隙收益，保留未來掉落變體入口。",
                Rarity.EPIC, "end", 0.0D, 0.0D, 0.02D);
        put(profiles, "mana_drain", "虹吸魔脈符文", "強化魔力汲取的循環感，適合邊打邊補回施法資源。",
                Rarity.RARE, "end", 0.02D, 0.03D, 0.01D);
        put(profiles, "experience_master", "悟道星砂符文", "將成長型技能接入五域獎勵，保留未來經驗變體入口。",
                Rarity.EPIC, "plains", 0.0D, 0.0D, 0.02D);
        put(profiles, "thunder_strike", "裂雷震擊符文", "讓雷擊更偏向爆發打點，適合抓住敵人硬直時補傷害。",
                Rarity.EPIC, "fire", 0.05D, 0.0D, 0.02D);
        put(profiles, "armor_break", "碎甲楔印符文", "強化破甲技能的進攻節奏，讓後續攻擊更容易接上。",
                Rarity.UNCOMMON, "plains", 0.03D, 0.0D, 0.02D);
        put(profiles, "evasion", "流沙閃避符文", "讓閃避更像副本中的保命節拍，縮短再次可用的空窗。",
                Rarity.RARE, "desert", 0.0D, 0.0D, 0.04D);
        put(profiles, "iron_will", "鐵壁意志符文", "強化硬吃傷害後的穩定性，適合坦住首領連段。",
                Rarity.UNCOMMON, "plains", 0.0D, 0.0D, 0.03D);
        put(profiles, "flame_enchant", "焰紋附魔符文", "讓火焰附魔更偏向持續灼燒壓力，近戰攻擊更有熱度。",
                Rarity.UNCOMMON, "fire", 0.04D, 0.0D, 0.01D);
        put(profiles, "battle_focus", "戰意凝焦符文", "強化戰鬥專注的堆疊手感，越穩定輸出越能維持高峰。",
                Rarity.RARE, "plains", 0.04D, 0.0D, 0.02D);
        put(profiles, "berserker_soul", "狂戰魂火符文", "讓狂戰魂更像越戰越烈的核心被動，適合長時間近戰。",
                Rarity.EPIC, "fire", 0.05D, 0.0D, 0.02D);
        put(profiles, "shadow_step", "影步殘像符文", "壓縮影步空窗，讓切入與脫離更接近刺客節奏。",
                Rarity.RARE, "end", 0.02D, 0.0D, 0.04D);
        put(profiles, "smoke_bomb", "煙幕匿形符文", "降低煙幕再開的壓力，適合拉開距離後重整攻勢。",
                Rarity.RARE, "desert", 0.0D, 0.02D, 0.04D);
        put(profiles, "assassins_mark", "死印追獵符文", "讓標記目標承受更明顯的追擊壓力，適合單點獵殺。",
                Rarity.EPIC, "end", 0.05D, 0.0D, 0.02D);
        put(profiles, "sonic_throw", "破音飛刃符文", "音速刃打完連段後折返補斬，形成一次高速回刃追擊。",
                Rarity.RARE, "desert", 0.04D, 0.0D, 0.02D);
        put(profiles, "courage_slash", "勇氣斬徽符文", "讓初階斬擊更穩定，作為戰士裂隙連段的起手符文。",
                Rarity.COMMON, "plains", 0.03D, 0.01D, 0.01D);
        put(profiles, "mighty_strike", "重擊壓陣符文", "把重擊集中在單次破口，適合開怪或打斷敵人節奏。",
                Rarity.COMMON, "plains", 0.04D, 0.0D, 0.01D);
        put(profiles, "jump_slash", "躍斬落星符文", "讓跳斬落點更有壓迫感，切入時能更快接續下一招。",
                Rarity.UNCOMMON, "plains", 0.04D, 0.0D, 0.02D);
        put(profiles, "sunder_slash", "裂甲斬符文", "讓斬擊偏向破防與續接，適合對付厚甲敵人。",
                Rarity.UNCOMMON, "plains", 0.03D, 0.0D, 0.02D);
        put(profiles, "charge_slash", "衝鋒劍痕符文", "強化衝鋒後的命中收益，讓突進不只是位移。",
                Rarity.RARE, "plains", 0.04D, 0.0D, 0.02D);
        put(profiles, "ground_cleave", "裂地斬痕符文", "讓地裂攻擊更偏向範圍壓制，清群時節奏更順。",
                Rarity.RARE, "plains", 0.04D, 0.0D, 0.02D);
        put(profiles, "whirlwind_slash", "旋風連斬符文", "強化旋風斬的持續輸出，適合被包圍時反壓回去。",
                Rarity.EPIC, "plains", 0.05D, 0.0D, 0.02D);
        put(profiles, "battle_cry", "戰吼迴響符文", "壓縮戰吼循環，讓團隊增益更容易維持在關鍵時刻。",
                Rarity.EPIC, "plains", 0.0D, 0.02D, 0.04D);
        put(profiles, "ironwall_stance", "鐵壁架勢符文", "讓防禦架勢更適合守住首領壓力，減少重新架勢空窗。",
                Rarity.RARE, "plains", 0.0D, 0.02D, 0.04D);
        put(profiles, "execute_slash", "終斬斷魂符文", "強化終結斬的收尾定位，敵人殘血時更有威脅。",
                Rarity.EPIC, "end", 0.05D, 0.0D, 0.02D);
        put(profiles, "sword_flight", "御劍巡空符文", "降低御劍飛行維持壓力，讓空中移動更適合長距離探索。",
                Rarity.LEGENDARY, "end", 0.0D, 0.04D, 0.02D);
        put(profiles, "tornado_spell", "暴旋風眼符文", "讓龍捲術更偏向範圍控制與連續施放節奏。",
                Rarity.EPIC, "desert", 0.04D, 0.01D, 0.03D);
        put(profiles, "earth_spike", "岩槍突刺符文", "地刺爆發後追加第二道裂隙，讓地面突刺變成連續破土攻擊。",
                Rarity.RARE, "plains", 0.04D, 0.01D, 0.02D);
        put(profiles, "furious_thunder", "怒雷奔流符文", "讓怒雷更偏向高峰爆發，適合抓住群怪聚集的瞬間。",
                Rarity.EPIC, "fire", 0.05D, 0.0D, 0.02D);
        put(profiles, "blizzard_spell", "霜暴核心符文", "強化暴風雪的控場回轉，讓冰原裂隙中更有主場感。",
                Rarity.EPIC, "frost", 0.04D, 0.01D, 0.03D);
        put(profiles, "meteor_spell", "隕星焚界符文", "把隕石術推向高消耗高爆發，適合首領破防窗口。",
                Rarity.LEGENDARY, "fire", 0.06D, 0.0D, 0.02D);
        put(profiles, "precision_shot", "精準瞄線符文", "強化精準射擊的單點輸出，讓遠程首發更可靠。",
                Rarity.RARE, "desert", 0.04D, 0.0D, 0.02D);
        put(profiles, "steady_aim", "穩息瞄準符文", "讓瞄準被動更偏向穩定輸出，適合拉開距離站樁射擊。",
                Rarity.RARE, "desert", 0.03D, 0.0D, 0.02D);
        put(profiles, "piercing_shot", "穿心箭痕符文", "強化貫穿射擊的破線能力，群怪排成線時收益更高。",
                Rarity.UNCOMMON, "desert", 0.04D, 0.0D, 0.02D);
        put(profiles, "tracking_shot", "追跡星尾符文", "讓追蹤射擊更容易回到循環，適合移動戰中補命中。",
                Rarity.UNCOMMON, "desert", 0.03D, 0.01D, 0.03D);
        put(profiles, "binding_trap", "縛影陷阱符文", "壓縮陷阱布置節奏，讓控場技能更適合副本走位。",
                Rarity.RARE, "end", 0.0D, 0.02D, 0.04D);
        put(profiles, "retreat_roll", "翻身脫戰符文", "強化撤退翻滾的回轉，讓獵人更容易調整射擊距離。",
                Rarity.UNCOMMON, "desert", 0.0D, 0.02D, 0.04D);
        put(profiles, "explosive_impact", "爆裂衝擊符文", "讓爆裂衝擊更偏向破群爆發，清場時更乾脆。",
                Rarity.EPIC, "fire", 0.05D, 0.0D, 0.02D);
        put(profiles, "marksman", "神射心眼符文", "將射手核心被動接入裂隙成長，強化穩定遠程輸出。",
                Rarity.LEGENDARY, "desert", 0.05D, 0.0D, 0.02D);
        put(profiles, "steady_grip", "穩握槍托符文", "讓槍手基礎持槍更穩，連續射擊時節奏更不散。",
                Rarity.UNCOMMON, "desert", 0.03D, 0.0D, 0.02D);
        put(profiles, "spirit_round", "靈彈迴膛符文", "強化靈彈循環，讓槍械攻擊更容易接上技能爆發。",
                Rarity.RARE, "end", 0.04D, 0.0D, 0.02D);
        put(profiles, "overcharged_shot", "過載槍焰符文", "讓過載射擊更偏向短窗爆發，擊中時更像重炮壓制。",
                Rarity.UNCOMMON, "fire", 0.05D, 0.0D, 0.01D);
        put(profiles, "spirit_bullet_sweep", "靈彈掃線符文", "強化掃射的橫向壓制，面對群怪時更有連續感。",
                Rarity.UNCOMMON, "desert", 0.04D, 0.0D, 0.02D);
        put(profiles, "startrail_bullet_rain", "星軌彈雨符文", "讓彈雨更像覆蓋戰場的星軌，範圍爆發更亮眼。",
                Rarity.RARE, "end", 0.04D, 0.01D, 0.02D);
        put(profiles, "heartpiercer_snipe", "穿心狙擊符文", "強化狙擊的單點終結感，適合首領弱點窗口。",
                Rarity.RARE, "desert", 0.05D, 0.0D, 0.02D);
        put(profiles, "formation_breaker_grenade", "破陣榴彈符文", "讓榴彈更偏向打散群怪陣形，開場壓制更有效。",
                Rarity.RARE, "fire", 0.04D, 0.01D, 0.02D);
        put(profiles, "echo_ricochet", "迴響跳彈符文", "強化跳彈的連鎖節奏，狹窄地形中更容易打出收益。",
                Rarity.EPIC, "end", 0.04D, 0.0D, 0.03D);
        put(profiles, "bullet_storm", "槍雨風暴符文", "讓槍雨進入更高壓的持續火力，適合清理密集敵群。",
                Rarity.EPIC, "desert", 0.05D, 0.0D, 0.02D);
        put(profiles, "judgment_gun_array", "審判槍陣符文", "把槍陣推向終局爆發定位，五域守衛戰中更有儀式感。",
                Rarity.LEGENDARY, "end", 0.06D, 0.0D, 0.02D);
        put(profiles, "point_blank_blast", "貼身轟擊符文", "強化近距離槍擊的風險報酬，越靠近越適合收尾。",
                Rarity.UNCOMMON, "fire", 0.05D, 0.0D, 0.01D);
        put(profiles, "wind_wings", "風翼巡航符文", "降低風翼維持壓力，讓高速飛行更適合長距離穿梭。",
                Rarity.LEGENDARY, "plains", 0.0D, 0.04D, 0.02D);
        put(profiles, "spirit_aura_wings", "靈光翼環符文", "讓靈光之翼更偏向穩定續航，適合安全探索與支援。",
                Rarity.LEGENDARY, "end", 0.0D, 0.04D, 0.02D);
        put(profiles, "shadow_wings", "影翼潛空符文", "壓縮影翼切換壓力，讓空中脫離更像刺客身法。",
                Rarity.LEGENDARY, "end", 0.0D, 0.03D, 0.03D);
        put(profiles, "thunder_wings", "雷翼疾閃符文", "讓雷翼更偏向爆發移動，適合快速切入與撤出。",
                Rarity.LEGENDARY, "fire", 0.0D, 0.03D, 0.03D);
        put(profiles, "heaven_splitter", "天裂劍痕符文", "強化天裂斬的直線破陣，適合把首領與小怪一起切開。",
                Rarity.LEGENDARY, "plains", 0.06D, 0.0D, 0.02D);
        put(profiles, "guardian_oath", "守誓聖壁符文", "讓守護誓約更像團隊開荒核心，防守窗口更可靠。",
                Rarity.EPIC, "plains", 0.0D, 0.02D, 0.04D);
        put(profiles, "radiant_sword_domain", "輝劍領域符文", "強化劍域展開後的範圍壓迫，適合站場清群。",
                Rarity.LEGENDARY, "end", 0.05D, 0.0D, 0.03D);
        put(profiles, "titan_breaker", "巨神崩擊符文", "讓泰坦破擊更偏向單點壓制，對大型敵人更有份量。",
                Rarity.EPIC, "plains", 0.05D, 0.0D, 0.02D);
        put(profiles, "void_chain_slash", "虛空連鎖符文", "連鎖斬結束後留下殘影回斬，讓每次跳斬都有後續影刃追擊。",
                Rarity.LEGENDARY, "end", 0.05D, 0.0D, 0.03D);
        put(profiles, "shadow_lotus", "影蓮綻放符文", "影蓮綻放後延遲二段開花，讓敵群被暗影蓮瓣再次削弱。",
                Rarity.EPIC, "end", 0.04D, 0.0D, 0.03D);
        put(profiles, "nightfall_execution", "夜幕處刑符文", "強化夜幕處刑的殘血爆發，讓收尾更乾淨。",
                Rarity.LEGENDARY, "end", 0.06D, 0.0D, 0.02D);
        put(profiles, "gale_piercer", "疾風貫矢符文", "箭矢貫穿後在終點形成風切旋渦，補上聚怪與清線壓制。",
                Rarity.EPIC, "desert", 0.05D, 0.0D, 0.02D);
        put(profiles, "storm_arrow_volley", "暴雨箭潮符文", "箭幕落點追加箭雨壓制區，把扇形射擊變成短暫覆蓋火力。",
                Rarity.LEGENDARY, "desert", 0.05D, 0.0D, 0.03D);
        put(profiles, "falcon_focus", "獵鷹凝神符文", "讓獵鷹專注更適合持續射擊，增益循環更穩。",
                Rarity.EPIC, "desert", 0.0D, 0.02D, 0.04D);
        put(profiles, "arcane_lance", "奧術長槍符文", "主長槍兩側展開分叉奧術槍影，讓直線穿刺變成三叉破陣。",
                Rarity.EPIC, "end", 0.05D, 0.01D, 0.02D);
        put(profiles, "gravity_well", "重力井核符文", "重力井持續牽引結束後核心坍縮，對中心敵人追加一次壓縮爆發。",
                Rarity.LEGENDARY, "end", 0.04D, 0.01D, 0.03D);
        put(profiles, "mana_barrier", "魔障晶壁符文", "強化魔力屏障的保命節奏，讓法師有更穩的站場窗口。",
                Rarity.EPIC, "end", 0.0D, 0.03D, 0.04D);
        put(profiles, "starburst_stream", "星蝕連環符文", "連斬目標倒下時擴大追索範圍，終結十字斬會化為殘響波及周圍敵人。",
                Rarity.LEGENDARY, "end", 0.04D, 0.0D, 0.02D);
        return Collections.unmodifiableMap(profiles);
    }

    private static void put(Map<String, RuneProfile> profiles, String skillPath, String name, String description,
                            Rarity rarity, String domain,
                            double damageBonusPerLevel,
                            double costReductionPerLevel,
                            double cooldownReductionPerLevel) {
        String safePath = safeRunePath(skillPath);
        profiles.put(
                YiCheDeRPG.MOD_ID + ":" + safePath,
                new RuneProfile(
                        safePath + "_five_domain_resonance",
                        name,
                        description,
                        rarity,
                        domain,
                        3,
                        damageBonusPerLevel,
                        costReductionPerLevel,
                        cooldownReductionPerLevel
                )
        );
    }

    private static void registerDefaults() {
        register(rune("fireball_split_flame", "yichederrpg:fireball_spell",
                "\u88c2\u7130\u7b26\u6587", "\u706b\u7403\u547d\u4e2d\u5f8c\u88c2\u6210\u591a\u9053\u5c0f\u578b\u706b\u7130\uff0c\u9069\u5408\u5728\u654c\u7fa4\u9593\u64f4\u6563\u7206\u767c\u3002",
                Rarity.RARE, "fire", 3, 0.08D, 0.0D, 0.03D));
        register(rune("fireball_conserve_mana", "yichederrpg:fireball_spell",
                "\u805a\u7130\u7b26\u6587", "\u706b\u7403\u6539\u70ba\u805a\u7130\u5f48\uff0c\u98db\u884c\u66f4\u7a69\u5b9a\u4e26\u5728\u843d\u9ede\u7559\u4e0b\u77ed\u66ab\u706b\u7130\u5340\u3002",
                Rarity.UNCOMMON, "fire", 3, 0.0D, 0.05D, 0.01D));
        register(rune("lightning_chain_focus", "yichederrpg:lightning_spell",
                "\u96f7\u9396\u7b26\u6587", "\u9583\u96fb\u547d\u4e2d\u5f8c\u6703\u5411\u9644\u8fd1\u76ee\u6a19\u8df3\u8e8d\uff0c\u628a\u55ae\u9ede\u96f7\u64ca\u6539\u70ba\u9023\u9396\u96fb\u5f27\u3002",
                Rarity.EPIC, "thunder", 3, 0.1D, 0.0D, 0.02D));
        register(rune("freeze_prison", "yichederrpg:freeze_spell",
                "\u51dd\u7344\u7b26\u6587", "\u51b0\u51cd\u8853\u6539\u70ba\u51dd\u7344\u5340\uff0c\u76ee\u6a19\u5468\u570d\u6703\u7559\u4e0b\u77ed\u66ab\u51b0\u5c64\u63a7\u5834\u3002",
                Rarity.RARE, "frost", 3, 0.0D, 0.0D, 0.05D));
        register(rune("charged_shot_overload", "yichederrpg:charged_shot",
                "\u8cab\u6ce8\u7b26\u6587", "\u84c4\u529b\u5c04\u64ca\u6539\u70ba\u904e\u8f09\u8cab\u7a7f\u5f48\uff0c\u653e\u51fa\u5f8c\u6703\u5728\u76f4\u7dda\u4e0a\u7559\u4e0b\u5c04\u7dda\u8ecc\u8de1\u3002",
                Rarity.RARE, "wind", 3, 0.09D, 0.0D, 0.0D));
        register(rune("ground_stomp_earthpulse", "yichederrpg:ground_stomp",
                "\u5730\u8108\u7b26\u6587", "\u5730\u9762\u91cd\u64ca\u6539\u70ba\u5730\u8108\u885d\u64ca\uff0c\u8e29\u64ca\u5f8c\u5730\u88c2\u6703\u5411\u5916\u64f4\u6563\u4e00\u5708\u3002",
                Rarity.UNCOMMON, "plains", 3, 0.04D, 0.03D, 0.03D));
        register(rune("stone_throw_sandburst", "yichederrpg:stone_throw",
                "\u6c99\u7206\u7b26\u6587", "\u6295\u77f3\u6539\u70ba\u6c99\u7206\u77f3\u584a\uff0c\u843d\u9ede\u6703\u5674\u6563\u6c99\u5875\u4e26\u5e72\u64fe\u9644\u8fd1\u76ee\u6a19\u3002",
                Rarity.COMMON, "desert", 3, 0.06D, 0.0D, 0.02D));
        register(rune("mana_bolt_starfall", "yichederrpg:mana_bolt",
                "\u661f\u8292\u7b26\u6587", "\u9b54\u529b\u5f48\u6539\u70ba\u661f\u8292\u5f48\uff0c\u98db\u884c\u6642\u7559\u4e0b\u661f\u8ecc\u4e26\u5728\u547d\u4e2d\u9ede\u7206\u51fa\u5c0f\u578b\u661f\u8292\u3002",
                Rarity.UNCOMMON, "end", 3, 0.03D, 0.04D, 0.01D));
    }

    private static SkillRuneDefinition rune(String path, String skillId, String name, String description,
                                            Rarity rarity, String domain, int maxLevel,
                                            double damageBonusPerLevel,
                                            double costReductionPerLevel,
                                            double cooldownReductionPerLevel) {
        Identifier id = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, path);
        return new SkillRuneDefinition(
                id,
                skillId,
                Component.literal(name),
                Component.literal(description),
                rarity,
                domain,
                maxLevel,
                damageBonusPerLevel,
                costReductionPerLevel,
                cooldownReductionPerLevel
        );
    }

    private static SkillRuneDefinition profiledRune(Skill skill, RuneProfile profile) {
        return rune(
                profile.path(),
                skill.getStringId(),
                profile.name(),
                profile.description(),
                profile.rarity(),
                profile.domain(),
                profile.maxLevel(),
                profile.damageBonusPerLevel(),
                profile.costReductionPerLevel(),
                profile.cooldownReductionPerLevel()
        );
    }

    private static SkillRuneDefinition futurePlaceholderRune(Skill skill) {
        String path = safeRunePath(skill.getId().getPath()) + "_five_domain_resonance";
        String domain = domainFor(path);
        boolean active = skill.getType() == SkillType.ACTIVE;
        double damageBonus = active ? 0.04D : 0.02D;
        double costReduction = active ? 0.02D : 0.0D;
        double cooldownReduction = active ? 0.02D : 0.0D;
        Rarity rarity = active ? Rarity.UNCOMMON : Rarity.COMMON;
        return rune(
                path,
                skill.getStringId(),
                "待設計符文：" + skill.getDisplayName().getString(),
                "此技能尚未建立專屬符文 profile；先保留可升級的佔位資料，避免未來新增技能缺少存檔掛點。",
                rarity,
                domain,
                3,
                damageBonus,
                costReduction,
                cooldownReduction
        );
    }

    private static String safeRunePath(String skillPath) {
        if (skillPath == null || skillPath.isBlank()) {
            return "unknown_skill";
        }
        return skillPath.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9_./-]", "_");
    }

    private static String domainFor(String path) {
        return switch (Math.floorMod(path.hashCode(), 5)) {
            case 0 -> "plains";
            case 1 -> "frost";
            case 2 -> "desert";
            case 3 -> "fire";
            default -> "end";
        };
    }

    private record RuneProfile(
            String path,
            String name,
            String description,
            Rarity rarity,
            String domain,
            int maxLevel,
            double damageBonusPerLevel,
            double costReductionPerLevel,
            double cooldownReductionPerLevel
    ) {
    }
}
