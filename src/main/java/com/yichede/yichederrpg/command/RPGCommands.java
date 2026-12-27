package com.yichede.yichederrpg.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.skill.Skill;
import com.yichede.yichederrpg.api.skill.SkillRuneDefinition;
import com.yichede.yichederrpg.attribute.AttributeAPIImpl;
import com.yichede.yichederrpg.attribute.AttributeContainer;
import com.yichede.yichederrpg.attribute.AttributeTypes;
import com.yichede.yichederrpg.config.RPGConfig;
import com.yichede.yichederrpg.debug.RpgPerformance;
import com.yichede.yichederrpg.dimension.HubIslandGenerator;
import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.dungeon.DungeonAPI;
import com.yichede.yichederrpg.effect.RpgEffectManager;
import com.yichede.yichederrpg.equipment.ClassStarterEquipment;
import com.yichede.yichederrpg.event.PlayerLevelCapHandler;
import com.yichede.yichederrpg.gm.RpgGmTestMode;
import com.yichede.yichederrpg.hubraid.HubRaidManager;
import com.yichede.yichederrpg.job.ClassQuestContainer;
import com.yichede.yichederrpg.job.ClassQuestManager;
import com.yichede.yichederrpg.job.PlayerClass;
import com.yichede.yichederrpg.job.PlayerEffectiveLevel;
import com.yichede.yichederrpg.nest.NestEventManager;
import com.yichede.yichederrpg.party.PartyService;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.skill.SkillClassRequirementHelper;
import com.yichede.yichederrpg.skill.SkillContentAudit;
import com.yichede.yichederrpg.skill.SkillProgressionTiers;
import com.yichede.yichederrpg.skill.SkillWeaponRequirementHelper;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.rune.SkillRuneManager;
import com.yichede.yichederrpg.skill.rune.SkillRuneRegistry;
import com.yichede.yichederrpg.skill.rune.SkillRuneVariantRegistry;
import com.yichede.yichederrpg.skilltree.SkillTreeManager;
import com.yichede.yichederrpg.spiritpool.HubSpiritPoolSavedData;
import com.yichede.yichederrpg.spiritvein.SpiritVein;
import com.yichede.yichederrpg.spiritvein.SpiritVeinSavedData;
import com.yichede.yichederrpg.spiritvein.SpiritVeinState;
import com.yichede.yichederrpg.spiritvein.SpiritVeinVillageScanner;
import com.yichede.yichederrpg.worldevent.AncientCaveWorldEventManager;
import com.yichede.yichederrpg.worldevent.WorldBossEventManager;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.core.BlockPos;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.UuidArgument;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public class RPGCommands {
    private static final List<String> CLASS_ID_SUGGESTIONS = List.of(
            "apprentice_warrior", "apprentice_assassin", "apprentice_hunter", "apprentice_mage",
            "warrior", "assassin", "hunter", "spirit_gunner", "mage",
            "sword_guard", "shadow_blade", "ranger", "spirit_bullet_expert", "arcanist",
            "sword_saint", "shadow_dancer", "wind_marksman", "spirit_gun_judicator", "archmage"
    );
    private static final List<String> STARTER_FLOW_SUGGESTIONS = ClassStarterEquipment.StarterFlow.ids();

    private static int showPerformance(CommandContext<CommandSourceStack> ctx) {
        for (String line : RpgPerformance.report()) ctx.getSource().sendSuccess(() -> Component.literal(line), false);
        return 1;
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        dispatcher.register(Commands.literal("rpg")
                .then(Commands.literal("stats").executes(RPGCommands::showStats))
                .then(Commands.literal("debug").executes(RPGCommands::showDebug))
                .then(Commands.literal("perf")
                        .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                        .executes(RPGCommands::showPerformance)
                        .then(Commands.literal("start").executes(ctx -> {
                            RpgPerformance.start();
                            ctx.getSource().sendSuccess(() -> Component.literal("[RPG] 已開始採樣，保留最近 1,200 刻。"), false);
                            return 1;
                        }))
                        .then(Commands.literal("stop").executes(ctx -> {
                            RpgPerformance.stop();
                            return showPerformance(ctx);
                        }))
                        .then(Commands.literal("reset").executes(ctx -> {
                            RpgPerformance.clear();
                            ctx.getSource().sendSuccess(() -> Component.literal("[RPG] 已清空耗時統計。"), false);
                            return 1;
                        })))
                .then(Commands.literal("heal").executes(RPGCommands::healPlayer))
                .then(Commands.literal("syncpoints").executes(RPGCommands::syncAttributePoints))
                .then(Commands.literal("refresh").executes(RPGCommands::refreshHealth))
                .then(Commands.literal("quest").executes(RPGCommands::openQuestBoard))
                .then(Commands.literal("hub")
                        .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                        .then(Commands.literal("refreshnpcs").executes(RPGCommands::refreshHubNpcs))
                        .then(Commands.literal("refreshherbs").executes(RPGCommands::refreshHubHerbs)))
                .then(Commands.literal("hubraid")
                        .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                        .then(Commands.literal("start").executes(RPGCommands::startHubRaid))
                        .then(Commands.literal("cancelpending").executes(context -> {
                            if (!HubRaidManager.cancelPendingWarning(context.getSource().getServer())) {
                                context.getSource().sendFailure(Component.literal("目前沒有等待確認設備的突襲。"));
                                return 0;
                            }
                            context.getSource().sendSuccess(() -> Component.literal("已取消尚未發布的空島突襲警戒。"), true);
                            return 1;
                        }))
                        .then(Commands.literal("skipwarning").executes(RPGCommands::skipHubRaidWarning))
                        .then(Commands.literal("spawnboss").executes(RPGCommands::spawnHubRaidBoss))
                        .then(Commands.literal("success").executes(context -> finishHubRaid(context, true)))
                        .then(Commands.literal("fail").executes(context -> finishHubRaid(context, false)))
                        .then(Commands.literal("status").executes(RPGCommands::showHubRaidStatus))
                        .then(Commands.literal("clearpenalty").executes(RPGCommands::clearHubRaidPenalty))
                        .then(Commands.literal("clearcooldown").executes(RPGCommands::clearHubRaidCooldown)))
                .then(Commands.literal("class")
                        .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                        .then(Commands.literal("set")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("class", StringArgumentType.word())
                                                .suggests((context, builder) -> SuggestionContext.suggest(CLASS_ID_SUGGESTIONS, builder))
                                                .executes(RPGCommands::setPlayerClass))))
                        .then(Commands.literal("grantstarter")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(RPGCommands::grantClassStarterEquipment)
                                        .then(Commands.argument("flow", StringArgumentType.word())
                                                .suggests((context, builder) -> SuggestionContext.suggest(STARTER_FLOW_SUGGESTIONS, builder))
                                                .executes(RPGCommands::grantClassStarterEquipmentFlow))))
                        .then(Commands.literal("starterequipment")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(RPGCommands::grantClassStarterEquipment)
                                        .then(Commands.argument("flow", StringArgumentType.word())
                                                .suggests((context, builder) -> SuggestionContext.suggest(STARTER_FLOW_SUGGESTIONS, builder))
                                                .executes(RPGCommands::grantClassStarterEquipmentFlow))))
                        .then(Commands.literal("growth")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(RPGCommands::showPlayerGrowth)))
                        .then(Commands.literal("setstage")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("stage", IntegerArgumentType.integer(0, 4))
                                                .executes(RPGCommands::setPlayerStage))))
                        .then(Commands.literal("resetskilltree")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(RPGCommands::resetSkillTree)))
                        .then(Commands.literal("checkskills")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(RPGCommands::checkAvailableSkills))))
                .then(Commands.literal("skillrune")
                        .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                        .then(Commands.literal("list").executes(RPGCommands::listSkillRunes))
                        .then(Commands.literal("audit").executes(RPGCommands::auditSkillRunes))
                        .then(Commands.literal("unlock")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("rune", StringArgumentType.string())
                                                .suggests((context, builder) -> SuggestionContext.suggest(
                                                        SkillRuneRegistry.all().stream()
                                                                .map(SkillRuneDefinition::stringId)
                                                                .toList(),
                                                        builder))
                                                .executes(context -> unlockSkillRune(context, 1))
                                                .then(Commands.argument("level", IntegerArgumentType.integer(1, 10))
                                                        .executes(RPGCommands::unlockSkillRune))))))
                .then(Commands.literal("gmtest")
                        .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                        .then(Commands.literal("enable")
                                .executes(RPGCommands::enableGmTestModeSelf)
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(RPGCommands::enableGmTestModeTarget)))
                        .then(Commands.literal("disable")
                                .executes(RPGCommands::disableGmTestModeSelf)
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(RPGCommands::disableGmTestModeTarget)))
                        .then(Commands.literal("unlockall")
                                .executes(RPGCommands::unlockAllGmTestSelf)
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(RPGCommands::unlockAllGmTestTarget)))
                        .then(Commands.literal("status")
                                .executes(RPGCommands::showGmTestModeSelf)
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(RPGCommands::showGmTestModeTarget))))
                .then(Commands.literal("alchemy")
                        .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                        .then(Commands.literal("tribulation")
                                .executes(context -> testTribulation(context, true))
                                .then(Commands.literal("success").executes(context -> testTribulation(context, true)))
                                .then(Commands.literal("fail").executes(context -> testTribulation(context, false)))))
                .then(Commands.literal("spiritpool")
                        .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                        .then(Commands.literal("status").executes(RPGCommands::showSpiritPoolStatus))
                        .then(Commands.literal("upgrade").executes(RPGCommands::upgradeSpiritPool))
                        .then(Commands.literal("setlevel")
                                .then(Commands.argument("level", IntegerArgumentType.integer(1, 5))
                                        .executes(RPGCommands::setSpiritPoolLevel))))
                .then(Commands.literal("effecttest")
                        .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("effect", StringArgumentType.word())
                                .suggests((context, builder) -> SuggestionContext.suggest(RpgEffectManager.testEffectIds(), builder))
                                .executes(RPGCommands::testRpgEffect)))
                .then(Commands.literal("spiritvein")
                        .executes(RPGCommands::showNearestSpiritVein)
                        .then(Commands.literal("nearest").executes(RPGCommands::showNearestSpiritVein))
                        .then(Commands.literal("scan")
                                .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                                .executes(RPGCommands::scanSpiritVein))
                        .then(Commands.literal("list")
                                .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                                .executes(RPGCommands::listSpiritVeins)))
                .then(Commands.literal("nest")
                        .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                        .then(Commands.literal("summon")
                                .executes(RPGCommands::summonNestRiftSelf)
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(RPGCommands::summonNestRiftTarget))))
                .then(Commands.literal("worldevent")
                        .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                        .then(Commands.literal("ancientcave")
                                .executes(RPGCommands::summonAncientCaveWorldEvent))
                        .then(Commands.literal("worldboss")
                                .executes(RPGCommands::summonWorldBossEvent)))
                .then(Commands.literal("ancientcave")
                        .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                        .executes(RPGCommands::summonAncientCaveWorldEvent)
                        .then(Commands.literal("summon")
                                .executes(RPGCommands::summonAncientCaveWorldEvent)))
                .then(Commands.literal("worldboss")
                        .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                        .executes(RPGCommands::summonWorldBossEvent)
                        .then(Commands.literal("summon")
                                .executes(RPGCommands::summonWorldBossEvent)))
                .then(Commands.literal("party")
                        .then(Commands.literal("accept")
                                .then(Commands.argument("partyId", UuidArgument.uuid()).executes(RPGCommands::acceptPartyInvite)))
                        .then(Commands.literal("decline")
                                .then(Commands.argument("partyId", UuidArgument.uuid()).executes(RPGCommands::declinePartyInvite))))
                .then(Commands.literal("dungeon")
                        .then(Commands.literal("status")
                                .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                                .executes(ctx -> showDungeonStatus(ctx, 0))
                                .then(Commands.literal("end")
                                        .executes(ctx -> showDungeonStatus(ctx, 1))
                                        .then(Commands.argument("page", IntegerArgumentType.integer(1))
                                                .executes(ctx -> showDungeonStatus(ctx, IntegerArgumentType.getInteger(ctx, "page"))))))
                        .then(Commands.literal("boundarydebug")
                                .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                                .then(Commands.literal("on").executes(ctx -> DungeonAPI.get().boundaryDebug(ctx.getSource().getPlayerOrException(), true)))
                                .then(Commands.literal("off").executes(ctx -> DungeonAPI.get().boundaryDebug(ctx.getSource().getPlayerOrException(), false))))
                        .then(Commands.literal("loot").executes(ctx -> {
                            DungeonAPI.get().openLoot(ctx.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(Commands.literal("cancel").executes(ctx -> DungeonAPI.get().cancel(ctx.getSource().getPlayerOrException())))
                        .then(Commands.literal("leave").executes(ctx -> DungeonAPI.get().cancel(ctx.getSource().getPlayerOrException())))
                        .then(Commands.literal("accept")
                                .then(Commands.argument("sessionId", UuidArgument.uuid()).executes(RPGCommands::acceptDungeonInvite)))
                        .then(Commands.literal("decline")
                                .then(Commands.argument("sessionId", UuidArgument.uuid()).executes(RPGCommands::declineDungeonInvite))))
        );

        dispatcher.register(Commands.literal("stats").executes(RPGCommands::showStats));
        YiCheDeRPG.LOGGER.info("RPG commands registered");
    }

    private static int showDungeonStatus(CommandContext<CommandSourceStack> ctx, int page) {
        var source = ctx.getSource();
        for (String line : DungeonAPI.get().capacityReport(source.getServer(), page))
            source.sendSuccess(() -> Component.literal(line), false);
        return 1;
    }

    private static int showStats(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = requirePlayer(context);
        if (player == null) {
            return 0;
        }

        try {
            AttributeContainer container = RpgPlayerBridge.attributes(player);
            double str = container.getBaseValue("strength");
            double agi = container.getBaseValue("agility");
            double vit = container.getBaseValue("vitality");
            double intel = container.getBaseValue("intelligence");
            double luk = container.getBaseValue("luck");
            int points = container.getAvailablePoints();

            var attributeApi = RPGSystemAPI.getAttributeAPI().orElse(null);
            if (attributeApi == null) {
                context.getSource().sendFailure(Component.translatable("command.yichederrpg.error"));
                return 0;
            }
            int maxHp = displayWhole(attributeApi.getAttribute(player, AttributeTypes.MAX_HEALTH));
            int maxMp = displayWhole(attributeApi.getAttribute(player, AttributeTypes.MAX_MANA));
            int maxSp = displayWhole(attributeApi.getAttribute(player, AttributeTypes.MAX_STAMINA));
            int physAtk = displayWhole(attributeApi.getAttribute(player, AttributeTypes.PHYSICAL_ATTACK));
            int magAtk = displayWhole(attributeApi.getAttribute(player, AttributeTypes.MAGIC_ATTACK));
            double critRate = attributeApi.getAttribute(player, AttributeTypes.CRIT_RATE);

            player.sendSystemMessage(Component.empty());
            player.sendSystemMessage(Component.translatable("command.yichederrpg.stats.title").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            player.sendSystemMessage(line("command.yichederrpg.stats.level", player.experienceLevel, ChatFormatting.YELLOW));
            player.sendSystemMessage(line("command.yichederrpg.stats.health", (int) player.getHealth() + "/" + (int) player.getMaxHealth(), ChatFormatting.RED));
            player.sendSystemMessage(Component.empty());
            player.sendSystemMessage(Component.translatable("command.yichederrpg.stats.base").withStyle(ChatFormatting.AQUA));
            player.sendSystemMessage(stat("attribute.yichederrpg.strength", (int) str, ChatFormatting.RED));
            player.sendSystemMessage(stat("attribute.yichederrpg.agility", (int) agi, ChatFormatting.GREEN));
            player.sendSystemMessage(stat("attribute.yichederrpg.vitality", (int) vit, ChatFormatting.GOLD));
            player.sendSystemMessage(stat("attribute.yichederrpg.intelligence", (int) intel, ChatFormatting.BLUE));
            player.sendSystemMessage(stat("attribute.yichederrpg.luck", (int) luk, ChatFormatting.LIGHT_PURPLE));
            player.sendSystemMessage(Component.empty());
            player.sendSystemMessage(Component.translatable("command.yichederrpg.stats.derived").withStyle(ChatFormatting.AQUA));
            player.sendSystemMessage(stat("attribute.yichederrpg.max_health", maxHp, ChatFormatting.RED));
            player.sendSystemMessage(stat("attribute.yichederrpg.max_mana", maxMp, ChatFormatting.BLUE));
            player.sendSystemMessage(stat("attribute.yichederrpg.max_stamina", maxSp, ChatFormatting.GREEN));
            player.sendSystemMessage(stat("attribute.yichederrpg.physical_attack", physAtk, ChatFormatting.RED));
            player.sendSystemMessage(stat("attribute.yichederrpg.magic_attack", magAtk, ChatFormatting.AQUA));
            player.sendSystemMessage(line("attribute.yichederrpg.crit_rate", String.format("%.1f%%", critRate), ChatFormatting.YELLOW));
            player.sendSystemMessage(Component.empty());
            player.sendSystemMessage(line("command.yichederrpg.stats.available_points", points, ChatFormatting.AQUA));
            return 1;
        } catch (Exception e) {
            YiCheDeRPG.LOGGER.error("Failed to show RPG stats", e);
            context.getSource().sendFailure(Component.translatable("command.yichederrpg.error"));
            return 0;
        }
    }

    private static int showDebug(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = requirePlayer(context);
        if (player == null) {
            return 0;
        }

        player.sendSystemMessage(Component.empty());
        player.sendSystemMessage(Component.translatable("command.yichederrpg.debug.title").withStyle(ChatFormatting.GOLD));
        player.sendSystemMessage(line("command.yichederrpg.debug.attribute_api", status(RPGSystemAPI.getAttributeAPI().isPresent()), ChatFormatting.GRAY));
        player.sendSystemMessage(line("command.yichederrpg.debug.resource_api", status(RPGSystemAPI.getResourceAPI().isPresent()), ChatFormatting.GRAY));
        player.sendSystemMessage(line("command.yichederrpg.debug.equipment_api", status(RPGSystemAPI.getEquipmentAPI().isPresent()), ChatFormatting.GRAY));

        RPGSystemAPI.getResourceAPI().ifPresent(api -> {
            player.sendSystemMessage(Component.empty());
            player.sendSystemMessage(Component.translatable("command.yichederrpg.debug.resources").withStyle(ChatFormatting.AQUA));
            player.sendSystemMessage(line("command.yichederrpg.debug.hp", String.format("%.1f / %.1f", api.getCurrentHealth(player), api.getMaxHealth(player)), ChatFormatting.RED));
            player.sendSystemMessage(line("command.yichederrpg.debug.mp", String.format("%.1f / %.1f", api.getCurrentMana(player), api.getMaxMana(player)), ChatFormatting.BLUE));
            player.sendSystemMessage(line("command.yichederrpg.debug.sp", String.format("%.1f / %.1f", api.getCurrentStamina(player), api.getMaxStamina(player)), ChatFormatting.GREEN));
            player.sendSystemMessage(line("command.yichederrpg.debug.idle", status(api.isIdle(player)), ChatFormatting.GRAY));
            player.sendSystemMessage(line("command.yichederrpg.debug.health_regen", String.format("%.2f", api.getHealthRegenRate(player)), ChatFormatting.GRAY));
        });

        player.sendSystemMessage(Component.empty());
        player.sendSystemMessage(Component.translatable("command.yichederrpg.debug.vanilla").withStyle(ChatFormatting.AQUA));
        player.sendSystemMessage(line("command.yichederrpg.debug.mc_max_health", (int) player.getMaxHealth(), ChatFormatting.GRAY));
        player.sendSystemMessage(line("command.yichederrpg.debug.mc_food", player.getFoodData().getFoodLevel(), ChatFormatting.GRAY));
        return 1;
    }

    private static int listSkillRunes(CommandContext<CommandSourceStack> context) {
        int count = 0;
        for (SkillRuneDefinition definition : SkillRuneRegistry.all()) {
            context.getSource().sendSuccess(
                    () -> Component.literal(definition.stringId()
                            + " -> " + definition.skillId()
                            + " / " + definition.domain()
                            + " / Lv." + definition.maxLevel()),
                    false
            );
            count++;
        }
        int total = count;
        context.getSource().sendSuccess(
                () -> Component.literal("Skill rune definitions: " + total).withStyle(ChatFormatting.AQUA),
                false
        );
        return count;
    }

    private static int auditSkillRunes(CommandContext<CommandSourceStack> context) {
        var skillApi = RPGSystemAPI.getSkillAPI();
        if (skillApi.isEmpty()) {
            context.getSource().sendFailure(Component.translatable("message.yichederrpg.skill_system_unavailable"));
            return 0;
        }
        Collection<Skill> skills = skillApi.get().getAllSkills();
        List<String> missing = SkillRuneRegistry.missingCoverage(skills);
        List<String> missingVariants = SkillRuneVariantRegistry.missingDedicatedVariants(skills);
        if (missing.isEmpty() && missingVariants.isEmpty()) {
            context.getSource().sendSuccess(
                    () -> Component.literal("All registered skills have skill runes and dedicated rune variants. Total runes: "
                            + SkillRuneRegistry.all().size()
                            + ", dedicated variants: " + SkillRuneVariantRegistry.dedicatedVariantCount()).withStyle(ChatFormatting.GREEN),
                    false
            );
            return 1;
        }
        if (!missing.isEmpty()) {
            context.getSource().sendFailure(Component.literal("Missing skill runes: " + formatLimitedIds(missing)));
        }
        if (!missingVariants.isEmpty()) {
            context.getSource().sendFailure(Component.literal("Missing dedicated rune variants: " + formatLimitedIds(missingVariants)));
        }
        return 0;
    }

    private static String formatLimitedIds(List<String> ids) {
        int limit = Math.min(ids.size(), 24);
        String result = String.join(", ", ids.subList(0, limit));
        if (ids.size() > limit) {
            result += " ... +" + (ids.size() - limit) + " more";
        }
        return result;
    }

    private static int unlockSkillRune(CommandContext<CommandSourceStack> context) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        return unlockSkillRune(context, IntegerArgumentType.getInteger(context, "level"));
    }

    private static int unlockSkillRune(CommandContext<CommandSourceStack> context, int level) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(context, "player");
        String runeId = StringArgumentType.getString(context, "rune");
        if (!SkillRuneManager.unlockRune(target, runeId, level)) {
            context.getSource().sendFailure(Component.literal("Unknown skill rune: " + runeId));
            return 0;
        }
        context.getSource().sendSuccess(
                () -> Component.literal("Unlocked " + runeId + " Lv." + level + " for "
                        + target.getName().getString()).withStyle(ChatFormatting.GREEN),
                true
        );
        return 1;
    }

    private static int enableGmTestModeSelf(CommandContext<CommandSourceStack> context) {
        ServerPlayer target = requirePlayer(context);
        return target == null ? 0 : enableGmTestMode(context, target);
    }

    private static int enableGmTestModeTarget(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return enableGmTestMode(context, EntityArgument.getPlayer(context, "player"));
    }

    private static int enableGmTestMode(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        RpgGmTestMode.UnlockSummary summary = RpgGmTestMode.enableAndUnlock(target);
        context.getSource().sendSuccess(
                () -> Component.literal("GM 測試模式已啟用："
                        + target.getName().getString()
                        + "（技能 " + summary.skills()
                        + "、符文 " + summary.runes()
                        + " 已解鎖）").withStyle(ChatFormatting.GREEN),
                true
        );
        return 1;
    }

    private static int disableGmTestModeSelf(CommandContext<CommandSourceStack> context) {
        ServerPlayer target = requirePlayer(context);
        return target == null ? 0 : disableGmTestMode(context, target);
    }

    private static int disableGmTestModeTarget(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return disableGmTestMode(context, EntityArgument.getPlayer(context, "player"));
    }

    private static int disableGmTestMode(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        RpgGmTestMode.setEnabled(target, false);
        context.getSource().sendSuccess(
                () -> Component.literal("GM 測試模式已停用："
                        + target.getName().getString()
                        + "（已解鎖技能與符文會保留）").withStyle(ChatFormatting.YELLOW),
                true
        );
        return 1;
    }

    private static int unlockAllGmTestSelf(CommandContext<CommandSourceStack> context) {
        ServerPlayer target = requirePlayer(context);
        return target == null ? 0 : unlockAllGmTest(context, target);
    }

    private static int unlockAllGmTestTarget(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return unlockAllGmTest(context, EntityArgument.getPlayer(context, "player"));
    }

    private static int unlockAllGmTest(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        RpgGmTestMode.UnlockSummary summary = RpgGmTestMode.unlockAll(target);
        context.getSource().sendSuccess(
                () -> Component.literal("GM 測試解鎖已補齊："
                        + target.getName().getString()
                        + "（技能 " + summary.skills()
                        + "、符文 " + summary.runes()
                        + "）").withStyle(ChatFormatting.GREEN),
                true
        );
        return 1;
    }

    private static int showGmTestModeSelf(CommandContext<CommandSourceStack> context) {
        ServerPlayer target = requirePlayer(context);
        return target == null ? 0 : showGmTestMode(context, target);
    }

    private static int showGmTestModeTarget(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return showGmTestMode(context, EntityArgument.getPlayer(context, "player"));
    }

    private static int showGmTestMode(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        boolean enabled = RpgGmTestMode.isEnabled(target);
        context.getSource().sendSuccess(
                () -> Component.literal("GM 測試模式："
                        + target.getName().getString()
                        + " = " + (enabled ? "啟用" : "停用"))
                        .withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.GRAY),
                false
        );
        return enabled ? 1 : 0;
    }

    private static int healPlayer(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = requirePlayer(context);
        if (player == null) {
            return 0;
        }

        player.setHealth(player.getMaxHealth());
        RPGSystemAPI.getResourceAPI().ifPresent(api -> {
            api.setCurrentMana(player, api.getMaxMana(player));
            api.setCurrentStamina(player, api.getMaxStamina(player));
        });
        player.sendSystemMessage(Component.translatable("command.yichederrpg.heal.done").withStyle(ChatFormatting.GREEN));
        return 1;
    }

    private static int syncAttributePoints(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = requirePlayer(context);
        if (player == null) {
            return 0;
        }

        try {
            AttributeContainer container = RpgPlayerBridge.attributes(player);
            int before = container.getAvailablePoints();
            int delta = PlayerLevelCapHandler.normalizeAttributeBudget(player, true);
            int current = container.getAvailablePoints();

            if (delta > 0) {
                player.sendSystemMessage(Component.translatable("command.yichederrpg.syncpoints.added", delta, current));
            } else if (delta < 0) {
                player.sendSystemMessage(Component.literal("已校正異常可用屬性點：" + before + " -> " + current).withStyle(ChatFormatting.YELLOW));
            } else {
                player.sendSystemMessage(Component.translatable("command.yichederrpg.syncpoints.current", current));
            }
            return 1;
        } catch (Exception e) {
            YiCheDeRPG.LOGGER.error("Failed to sync attribute points", e);
            context.getSource().sendFailure(Component.translatable("command.yichederrpg.error"));
            return 0;
        }
    }

    private static int refreshHealth(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = requirePlayer(context);
        if (player == null) {
            return 0;
        }

        try {
            var attributeApi = RPGSystemAPI.getAttributeAPI().orElse(null);
            if (attributeApi == null) {
                context.getSource().sendFailure(Component.translatable("command.yichederrpg.error"));
                return 0;
            }

            var healthAttr = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
            if (healthAttr == null) {
                context.getSource().sendFailure(Component.translatable("command.yichederrpg.error"));
                return 0;
            }

            healthAttr.removeModifier(net.minecraft.resources.Identifier.fromNamespaceAndPath(
                    YiCheDeRPG.MOD_ID, "rpg_base_health"));
            attributeApi.recalculateAll(player);
            if (attributeApi instanceof AttributeAPIImpl implementation) {
                implementation.applyImmediateHealth(player);
            } else {
                healthAttr.setBaseValue(attributeApi.getAttribute(player, AttributeTypes.MAX_HEALTH));
            }

            float newMaxHealth = player.getMaxHealth();
            player.setHealth(newMaxHealth);
            double vitality = attributeApi.getAttribute(player, AttributeTypes.VITALITY);
            double calculatedMaxHealth = attributeApi.getAttribute(player, AttributeTypes.MAX_HEALTH);

            player.sendSystemMessage(Component.translatable("command.yichederrpg.refresh.done").withStyle(ChatFormatting.GREEN));
            player.sendSystemMessage(Component.translatable("command.yichederrpg.refresh.detail",
                    displayWhole(vitality), displayWhole(calculatedMaxHealth)));
            player.sendSystemMessage(Component.translatable("command.yichederrpg.refresh.current_hp",
                    displayWhole(player.getHealth()), displayWhole(newMaxHealth)));
            return 1;
        } catch (Exception e) {
            YiCheDeRPG.LOGGER.error("Failed to refresh health", e);
            context.getSource().sendFailure(Component.translatable("command.yichederrpg.error"));
            return 0;
        }
    }

    private static int openQuestBoard(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = requirePlayer(context);
        if (player == null) {
            return 0;
        }

        CommandSourceStack source = context.getSource();
        RPGSystemAPI.getQuestAPI().ifPresentOrElse(api -> {
            api.getDailyQuests(player);
            com.yichede.yichederrpg.network.packet.quest.SyncQuestsPacket.sync(player);
            RpgNetworkBridge.sendToPlayer(player,
                    new com.yichede.yichederrpg.network.packet.quest.OpenQuestBoardPacket());
            source.sendSuccess(() -> Component.translatable("command.yichederrpg.quest.opened"), false);
        }, () -> source.sendFailure(Component.translatable("command.yichederrpg.quest.api_missing")));
        return 1;
    }

    private static int setPlayerClass(CommandContext<CommandSourceStack> context) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(context, "player");
        String classId = StringArgumentType.getString(context, "class").toLowerCase(Locale.ROOT);
        PlayerClass playerClass = PlayerClass.fromId(classId);
        if (playerClass == PlayerClass.NONE) {
            context.getSource().sendFailure(Component.translatable(
                    "command.yichederrpg.class.set.invalid",
                    classId
            ));
            return 0;
        }

        ClassQuestManager.forceClassChange(target, playerClass);
        context.getSource().sendSuccess(
                () -> Component.translatable(
                        "command.yichederrpg.class.set.done",
                        target.getDisplayName(),
                        playerClass.displayName()
                ).withStyle(ChatFormatting.GREEN),
                true
        );
        return 1;
    }

    private static int grantClassStarterEquipment(CommandContext<CommandSourceStack> context) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(context, "player");
        PlayerClass playerClass = ClassQuestManager.data(target).getCurrentClass();
        if (playerClass == PlayerClass.NONE || playerClass.isApprentice() || playerClass.tier() <= 0) {
            context.getSource().sendFailure(Component.translatable(
                    "command.yichederrpg.class.grantstarter.no_class",
                    target.getDisplayName()
            ));
            return 0;
        }

        if (!ClassQuestManager.grantCurrentClassStarterEquipment(target)) {
            context.getSource().sendFailure(Component.translatable(
                    "command.yichederrpg.class.grantstarter.no_equipment",
                    target.getDisplayName(),
                    playerClass.displayName()
            ));
            return 0;
        }
        context.getSource().sendSuccess(
                () -> Component.translatable(
                        "command.yichederrpg.class.grantstarter.done",
                        target.getDisplayName(),
                        playerClass.displayName()
                ).withStyle(ChatFormatting.GREEN),
                true
        );
        return 1;
    }

    private static int grantClassStarterEquipmentFlow(CommandContext<CommandSourceStack> context) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(context, "player");
        String flowId = StringArgumentType.getString(context, "flow").toLowerCase(Locale.ROOT);
        ClassStarterEquipment.StarterFlow flow = ClassStarterEquipment.StarterFlow.fromId(flowId);
        if (flow == null) {
            context.getSource().sendFailure(Component.translatable(
                    "command.yichederrpg.class.grantstarter.invalid_flow",
                    flowId
            ));
            return 0;
        }

        if (!ClassQuestManager.grantCurrentStageStarterEquipment(target, flow)) {
            context.getSource().sendFailure(Component.translatable(
                    "command.yichederrpg.class.grantstarter.no_class",
                    target.getDisplayName()
            ));
            return 0;
        }
        context.getSource().sendSuccess(
                () -> Component.translatable(
                        "command.yichederrpg.class.grantstarter.done_flow",
                        target.getDisplayName(),
                        ClassStarterEquipment.flowName(flow)
                ).withStyle(ChatFormatting.GREEN),
                true
        );
        return 1;
    }

    private static int showPlayerGrowth(CommandContext<CommandSourceStack> context) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(context, "player");
        ClassQuestContainer classData = ClassQuestManager.data(target);
        int totalGrowth = PlayerEffectiveLevel.totalGrowthLevel(target);
        context.getSource().sendSuccess(
                () -> Component.translatable(
                        "command.yichederrpg.class.growth",
                        target.getDisplayName(),
                        classData.getCurrentClass().displayName(),
                        classData.getClassTier(),
                        target.experienceLevel,
                        classData.getAccumulatedGrowthLevel(),
                        totalGrowth
                ).withStyle(ChatFormatting.AQUA),
                false
        );
        return 1;
    }

    private static int setPlayerStage(CommandContext<CommandSourceStack> context) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(context, "player");
        int stage = IntegerArgumentType.getInteger(context, "stage");
        if (!ClassQuestManager.forceStage(target, stage)) {
            context.getSource().sendFailure(Component.translatable(
                    "command.yichederrpg.class.setstage.invalid",
                    stage
            ));
            return 0;
        }

        context.getSource().sendSuccess(
                () -> Component.translatable(
                        "command.yichederrpg.class.setstage.done",
                        target.getDisplayName(),
                        stage,
                        ClassQuestManager.stageClass(stage).displayName()
                ).withStyle(ChatFormatting.GREEN),
                true
        );
        return 1;
    }

    private static int resetSkillTree(CommandContext<CommandSourceStack> context) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(context, "player");
        SkillTreeManager.reset(target);
        context.getSource().sendSuccess(
                () -> Component.translatable(
                        "command.yichederrpg.class.resetskilltree.done",
                        target.getDisplayName()
                ).withStyle(ChatFormatting.GREEN),
                true
        );
        return 1;
    }

    private static int checkAvailableSkills(CommandContext<CommandSourceStack> context) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(context, "player");
        var skillApi = RPGSystemAPI.getSkillAPI();
        if (skillApi.isEmpty()) {
            context.getSource().sendFailure(Component.translatable("message.yichederrpg.skill_system_unavailable"));
            return 0;
        }

        int total = 0;
        StringBuilder byWeapon = new StringBuilder();
        for (SkillWeaponRequirementHelper.Requirement requirement : SkillWeaponRequirementHelper.Requirement.values()) {
            int count = 0;
            for (Skill skill : skillApi.get().getAllSkills()) {
                if (SkillClassRequirementHelper.maxLevelFor(target, skill) > 0
                        && SkillWeaponRequirementHelper.requirementFor(skill) == requirement) {
                    count++;
                }
            }
            total += count;
            if (count > 0) {
                if (!byWeapon.isEmpty()) {
                    byWeapon.append(" / ");
                }
                byWeapon.append(Component.translatable(requirement.translationKey()).getString()).append(": ").append(count);
            }
        }

        final int skillTotal = total;
        final String weaponSummary = byWeapon.isEmpty() ? "-" : byWeapon.toString();
        SkillContentAudit.Report audit = SkillContentAudit.audit(skillApi.get().getAllSkills());
        final String stageSummary = stageSummary(audit);
        context.getSource().sendSuccess(
                () -> Component.translatable(
                        "command.yichederrpg.class.checkskills",
                        target.getDisplayName(),
                        skillTotal,
                        weaponSummary
                ).withStyle(ChatFormatting.AQUA),
                false
        );
        context.getSource().sendSuccess(
                () -> Component.translatable(
                        "command.yichederrpg.class.checkskills.audit",
                        audit.totalSkills(),
                        audit.activeSkills(),
                        audit.passiveSkills(),
                        stageSummary
                ).withStyle(audit.hasBlockingGaps() ? ChatFormatting.YELLOW : ChatFormatting.GREEN),
                false
        );
        if (!audit.missingBookEntries().isEmpty()) {
            context.getSource().sendSuccess(
                    () -> Component.translatable(
                            "command.yichederrpg.class.checkskills.missing_books",
                            audit.missingBookEntries().size(),
                            audit.shortList(audit.missingBookEntries(), 8)
                    ).withStyle(ChatFormatting.RED),
                    false
            );
        }
        if (!audit.missingStageRules().isEmpty()) {
            context.getSource().sendSuccess(
                    () -> Component.translatable(
                            "command.yichederrpg.class.checkskills.missing_stage_rules",
                            audit.missingStageRules().size(),
                            audit.shortList(audit.missingStageRules(), 8)
                    ).withStyle(ChatFormatting.RED),
                    false
            );
        }
        if (!audit.missingWeaponRequirements().isEmpty()) {
            context.getSource().sendSuccess(
                    () -> Component.translatable(
                            "command.yichederrpg.class.checkskills.missing_weapons",
                            audit.missingWeaponRequirements().size(),
                            audit.shortList(audit.missingWeaponRequirements(), 8)
                    ).withStyle(ChatFormatting.RED),
                    false
            );
        }
        if (!audit.visualGaps().isEmpty()) {
            context.getSource().sendSuccess(
                    () -> Component.translatable(
                            "command.yichederrpg.class.checkskills.visual_gaps",
                            audit.visualGaps().size(),
                            audit.shortList(audit.visualGaps(), 10)
                    ).withStyle(ChatFormatting.YELLOW),
                    false
            );
        }
        return 1;
    }

    private static String stageSummary(SkillContentAudit.Report audit) {
        StringBuilder builder = new StringBuilder();
        for (var entry : audit.byStage().entrySet()) {
            if (!builder.isEmpty()) {
                builder.append(" / ");
            }
            builder.append(stageName(entry.getKey())).append(": ").append(entry.getValue());
        }
        return builder.isEmpty() ? "-" : builder.toString();
    }

    private static String stageName(int stage) {
        return switch (stage) {
            case SkillProgressionTiers.STAGE_APPRENTICE -> "apprentice";
            case SkillProgressionTiers.STAGE_FIRST_ADVANCEMENT -> "advancement-1";
            case SkillProgressionTiers.STAGE_SECOND_ADVANCEMENT -> "advancement-2";
            case SkillProgressionTiers.STAGE_THIRD_ADVANCEMENT -> "advancement-3";
            default -> "none";
        };
    }

    private static int refreshHubNpcs(CommandContext<CommandSourceStack> context) {
        if (!HubIslandGenerator.refreshHubServiceNPCs(context.getSource().getServer())) {
            context.getSource().sendFailure(Component.translatable("command.yichederrpg.hub.refresh_npcs.missing"));
            return 0;
        }

        context.getSource().sendSuccess(
                () -> Component.translatable("command.yichederrpg.hub.refresh_npcs.done").withStyle(ChatFormatting.GREEN),
                true
        );
        return 1;
    }

    private static int refreshHubHerbs(CommandContext<CommandSourceStack> context) {
        if (!HubIslandGenerator.refreshHubHerbGarden(context.getSource().getServer())) {
            context.getSource().sendFailure(Component.literal("找不到 RPG 空島維度，無法刷新藥草田。"));
            return 0;
        }

        context.getSource().sendSuccess(
                () -> Component.literal("已刷新 RPG 空島藥草田。").withStyle(ChatFormatting.GREEN),
                true
        );
        return 1;
    }

    private static int startHubRaid(CommandContext<CommandSourceStack> context) {
        if (HubRaidManager.isWarningPending(context.getSource().getServer())) {
            context.getSource().sendFailure(Component.literal("正在確認空島防禦設備，請勿重複啟動突襲。"));
            return 0;
        }
        if (!HubRaidManager.startManualRaid(context.getSource().getServer(), context.getSource().getLevel())) {
            context.getSource().sendFailure(Component.literal("目前無法開始空島突襲，可能已經有突襲進行中或空島尚未載入。"));
            return 0;
        }
        context.getSource().sendSuccess(
                () -> Component.literal(HubRaidManager.isWarningPending(context.getSource().getServer())
                        ? "正在確認空島防禦設備。警戒發布後才開始計算 12 小時挑戰時間。"
                        : "已發布空島突襲警戒；玩家有 12 小時可自行進入倒影戰場開始挑戰。")
                        .withStyle(ChatFormatting.GREEN),
                true
        );
        return 1;
    }

    private static int skipHubRaidWarning(CommandContext<CommandSourceStack> context) {
        if (!HubRaidManager.skipWarning(context.getSource().getServer())) {
            context.getSource().sendFailure(Component.literal("目前沒有等待開始的空島突襲。"));
            return 0;
        }
        context.getSource().sendSuccess(
                () -> Component.literal("已由 GM 直接開始本場空島突襲挑戰。")
                        .withStyle(ChatFormatting.GREEN),
                true
        );
        return 1;
    }

    private static int spawnHubRaidBoss(CommandContext<CommandSourceStack> context) {
        if (!HubRaidManager.spawnManualBoss(context.getSource().getServer())) {
            context.getSource().sendFailure(Component.literal("目前無法生成空島突襲 BOSS，可能空島尚未載入或已經有突襲 BOSS。"));
            return 0;
        }
        context.getSource().sendSuccess(
                () -> Component.literal("已生成空島突襲 BOSS。").withStyle(ChatFormatting.LIGHT_PURPLE),
                true
        );
        return 1;
    }

    private static int finishHubRaid(CommandContext<CommandSourceStack> context, boolean success) {
        if (!HubRaidManager.finishManual(context.getSource().getServer(), success)) {
            context.getSource().sendFailure(Component.literal("目前沒有進行中的空島突襲。"));
            return 0;
        }
        context.getSource().sendSuccess(
                () -> Component.literal(success ? "已以成功結束空島突襲。" : "已以失敗結束空島突襲。")
                        .withStyle(success ? ChatFormatting.GREEN : ChatFormatting.RED),
                true
        );
        return 1;
    }

    private static int showHubRaidStatus(CommandContext<CommandSourceStack> context) {
        context.getSource().sendSuccess(
                () -> Component.literal(HubRaidManager.status(context.getSource().getServer())).withStyle(ChatFormatting.AQUA),
                false
        );
        return 1;
    }

    private static int clearHubRaidPenalty(CommandContext<CommandSourceStack> context) {
        HubRaidManager.clearPenalty(context.getSource().getServer());
        context.getSource().sendSuccess(
                () -> Component.literal("已清除空島突襲失敗懲罰。").withStyle(ChatFormatting.GREEN),
                true
        );
        return 1;
    }

    private static int clearHubRaidCooldown(CommandContext<CommandSourceStack> context) {
        HubRaidManager.clearCooldown(context.getSource().getServer());
        context.getSource().sendSuccess(
                () -> Component.literal("已清除空島突襲冷卻。").withStyle(ChatFormatting.GREEN),
                true
        );
        return 1;
    }

    private static int testTribulation(CommandContext<CommandSourceStack> context, boolean success) {
        ServerPlayer player = requirePlayer(context);
        if (player == null) {
            return 0;
        }
        ServerLevel level = player.level();
        Vec3 center = testEffectPosition(player);

        SkillVisualEffects.play(level, SkillVisualEffects.ALCHEMY_TRIBULATION_WARNING,
                center.add(0.0D, 0.9D, 0.0D), 5.0D, 1.35F, 80);
        SkillVisualEffects.play(level, SkillVisualEffects.ALCHEMY_TRIBULATION_STRIKE,
                center.add(0.0D, 1.0D, 0.0D), 4.5D, 1.25F, 18);
        spawnVisualOnlyLightning(level, center.add(0.0D, 0.35D, 0.0D));

        for (int i = 0; i < 4; i++) {
            double angle = (Math.PI * 0.5D * i) + level.getRandom().nextDouble() * 0.45D;
            double radius = 3.0D + level.getRandom().nextDouble() * 3.5D;
            Vec3 scatter = center.add(Math.cos(angle) * radius, 0.35D, Math.sin(angle) * radius);
            SkillVisualEffects.play(level, SkillVisualEffects.ALCHEMY_TRIBULATION_SCATTER,
                    scatter, 2.6D, 0.9F, 14);
            spawnVisualOnlyLightning(level, scatter);
        }

        SkillVisualEffects.play(level, success
                        ? SkillVisualEffects.ALCHEMY_TRIBULATION_SUCCESS
                        : SkillVisualEffects.ALCHEMY_TRIBULATION_FAIL,
                center.add(0.0D, 0.95D, 0.0D), 3.0D, 1.1F, 24);

        player.sendSystemMessage(Component.literal(success
                ? "已召喚雷劫測試特效（成功收尾）。"
                : "已召喚雷劫測試特效（失敗收尾）。").withStyle(ChatFormatting.AQUA));
        return 1;
    }

    private static int testRpgEffect(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = requirePlayer(context);
        if (player == null) {
            return 0;
        }

        String effectId = StringArgumentType.getString(context, "effect").toLowerCase(Locale.ROOT);
        if (!RpgEffectManager.testEffectIds().contains(effectId)) {
            context.getSource().sendFailure(Component.literal("未知 RPG 特效：" + effectId));
            return 0;
        }

        ServerLevel level = player.level();
        Vec3 center = testEffectPosition(player);
        Vec3 target = center.add(player.getLookAngle().multiply(1.0D, 0.0D, 1.0D).normalize().scale(2.5D));
        switch (effectId) {
            case RpgEffectManager.SLASH_LIGHT ->
                    RpgEffectManager.play(level, effectId, center, target, 1.25D, 1.0F, 0);
            case RpgEffectManager.ICE_BURST ->
                    RpgEffectManager.play(level, effectId, center, Vec3.ZERO, 1.8D, 1.0F, 0);
            case RpgEffectManager.RIFT_BEAM ->
                    RpgEffectManager.play(level, effectId, center, Vec3.ZERO, 0.75D, 14.0F, 100);
            case RpgEffectManager.FIREBALL_CAST ->
                    RpgEffectManager.play(level, effectId, player.position().add(0.0D, 1.15D, 0.0D), center, 2.5D, 1.0F, 0);
            case RpgEffectManager.FIREBALL_FIZZLE ->
                    RpgEffectManager.play(level, effectId, center, Vec3.ZERO, 1.2D, 1.0F, 0);
            case RpgEffectManager.FIREBALL_EXPLODE ->
                    RpgEffectManager.play(level, effectId, center, target, 3.0D, 1.0F, 0);
            case RpgEffectManager.METEOR_CAST ->
                    RpgEffectManager.play(level, effectId, player.position().add(0.0D, 1.2D, 0.0D), center, 3.6D, 1.0F, 0);
            case RpgEffectManager.METEOR_ENTRY ->
                    RpgEffectManager.play(level, effectId, center.add(0.0D, 8.0D, 0.0D), new Vec3(0.0D, -1.0D, 0.0D), 5.0D, 1.0F, 0);
            case RpgEffectManager.METEOR_STEAM ->
                    RpgEffectManager.play(level, effectId, center, Vec3.ZERO, 3.0D, 1.0F, 0);
            case RpgEffectManager.METEOR_IMPACT ->
                    RpgEffectManager.play(level, effectId, center, Vec3.ZERO, 3.6D, 1.0F, 0);
            case RpgEffectManager.BLIZZARD_CAST ->
                    RpgEffectManager.play(level, effectId, player.position().add(0.0D, 1.15D, 0.0D), center, 1.0D, 1.0F, 0);
            case RpgEffectManager.BLIZZARD_FIELD ->
                    RpgEffectManager.play(level, effectId, center, Vec3.ZERO, 4.2D, 5.0F, 120);
            case RpgEffectManager.BLIZZARD_CHILL ->
                    RpgEffectManager.play(level, effectId, center, Vec3.ZERO, 1.5D, 2.0F, 0);
            case RpgEffectManager.FIRE_PROJECTILE ->
                    RpgEffectManager.play(level, effectId, center, player.getLookAngle(), 1.0D, 1.0F, 0);
            case RpgEffectManager.FROST_PROJECTILE ->
                    RpgEffectManager.play(level, effectId, center, player.getLookAngle(), 1.0D, 1.0F, 0);
            case RpgEffectManager.LIGHTNING_LINE,
                 RpgEffectManager.MANA_TRAIL ->
                    RpgEffectManager.play(level, effectId, player.position().add(0.0D, 1.1D, 0.0D), center, 1.0D, 1.0F, 0);
            case RpgEffectManager.LIGHTNING_FIELD,
                 RpgEffectManager.WIND_SWIRL,
                 RpgEffectManager.GUARD_AURA,
                 RpgEffectManager.ICE_SHELL ->
                    RpgEffectManager.play(level, effectId, center, Vec3.ZERO, 3.0D, 3.2F, 100);
            case RpgEffectManager.BINDING_CAGE_BURST,
                 RpgEffectManager.BINDING_CAGE_SUSTAIN,
                 RpgEffectManager.BINDING_CAGE_BREAK ->
                    RpgEffectManager.play(level, effectId, center, Vec3.ZERO, 1.0D, 1.8F, 0);
            default -> {
                RpgEffectManager.play(level, effectId, center, target, 2.4D, 1.8F, 0);
            }
        }

        player.sendSystemMessage(Component.literal("已播放自製 RPG 特效：" + effectId).withStyle(ChatFormatting.AQUA));
        return 1;
    }

    private static Vec3 testEffectPosition(ServerPlayer player) {
        HitResult hit = player.pick(24.0D, 0.0F, false);
        if (hit.getType() == HitResult.Type.BLOCK) {
            return hit.getLocation().add(0.0D, 0.15D, 0.0D);
        }
        return player.position().add(player.getLookAngle().scale(4.0D)).add(0.0D, 0.6D, 0.0D);
    }

    private static void spawnVisualOnlyLightning(ServerLevel level, Vec3 pos) {
        LightningBolt lightning = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.EVENT);
        if (lightning != null) {
            lightning.setVisualOnly(true);
            lightning.snapTo(pos);
            level.addFreshEntity(lightning);
        }
    }

    private static int showSpiritPoolStatus(CommandContext<CommandSourceStack> context) {
        ServerLevel hubLevel = spiritPoolHubLevel(context);
        if (hubLevel == null) {
            return 0;
        }

        HubSpiritPoolSavedData data = HubSpiritPoolSavedData.get(hubLevel);
        context.getSource().sendSuccess(() -> Component.translatable(
                "command.yichederrpg.spiritpool.status",
                data.level(),
                data.liquid(),
                data.capacity(),
                data.totalInfused()
        ).withStyle(ChatFormatting.AQUA), false);
        return 1;
    }

    private static int upgradeSpiritPool(CommandContext<CommandSourceStack> context) {
        ServerLevel hubLevel = spiritPoolHubLevel(context);
        if (hubLevel == null) {
            return 0;
        }

        HubSpiritPoolSavedData data = HubSpiritPoolSavedData.get(hubLevel);
        int before = data.level();
        if (!data.upgradeToNextLevel(hubLevel)) {
            context.getSource().sendFailure(Component.translatable("command.yichederrpg.spiritpool.max_level", before));
            return 0;
        }

        context.getSource().sendSuccess(() -> Component.translatable(
                "command.yichederrpg.spiritpool.upgraded",
                before,
                data.level(),
                data.capacity()
        ).withStyle(ChatFormatting.GREEN), true);
        return 1;
    }

    private static int setSpiritPoolLevel(CommandContext<CommandSourceStack> context) {
        ServerLevel hubLevel = spiritPoolHubLevel(context);
        if (hubLevel == null) {
            return 0;
        }

        int targetLevel = IntegerArgumentType.getInteger(context, "level");
        HubSpiritPoolSavedData data = HubSpiritPoolSavedData.get(hubLevel);
        int before = data.level();
        if (!data.upgradeToLevel(hubLevel, targetLevel)) {
            context.getSource().sendFailure(Component.translatable("command.yichederrpg.spiritpool.already_level", before, targetLevel));
            return 0;
        }

        context.getSource().sendSuccess(() -> Component.translatable(
                "command.yichederrpg.spiritpool.setlevel",
                before,
                data.level(),
                data.capacity()
        ).withStyle(ChatFormatting.GREEN), true);
        return 1;
    }

    private static ServerLevel spiritPoolHubLevel(CommandContext<CommandSourceStack> context) {
        ServerLevel hubLevel = context.getSource().getServer().getLevel(ModDimensions.RPG_HUB_LEVEL);
        if (hubLevel == null) {
            context.getSource().sendFailure(Component.translatable("command.yichederrpg.spiritpool.no_hub"));
        }
        return hubLevel;
    }

    private static int showNearestSpiritVein(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = requirePlayer(context);
        if (player == null) {
            return 0;
        }

        SpiritVeinVillageScanner.scanAround(player);
        SpiritVeinSavedData data = SpiritVeinSavedData.get(player.level());
        data.recoverAll(player.level());
        return data.findNearest(player.level(), player.blockPosition(), 1024.0D)
                .map(vein -> {
                    sendSpiritVeinInfo(player, vein, player.blockPosition());
                    return 1;
                })
                .orElseGet(() -> {
                    player.sendSystemMessage(Component.literal("附近沒有已記錄的靈脈。若你站在原版村莊附近，可請 OP 使用 /rpg spiritvein scan 測試偵測。")
                            .withStyle(ChatFormatting.YELLOW));
                    return 0;
                });
    }

    private static int scanSpiritVein(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = requirePlayer(context);
        if (player == null) {
            return 0;
        }

        return SpiritVeinVillageScanner.scanAround(player)
                .map(vein -> {
                    player.sendSystemMessage(Component.literal("已偵測到村莊靈脈。").withStyle(ChatFormatting.GREEN));
                    sendSpiritVeinInfo(player, vein, player.blockPosition());
                    return 1;
                })
                .orElseGet(() -> {
                    context.getSource().sendFailure(Component.literal("附近未偵測到可建立靈脈的原版村莊。"));
                    return 0;
                });
    }

    private static int listSpiritVeins(CommandContext<CommandSourceStack> context) {
        ServerLevel level = context.getSource().getLevel();
        SpiritVeinSavedData data = SpiritVeinSavedData.get(level);
        data.recoverAll(level);
        context.getSource().sendSuccess(
                () -> Component.literal("已記錄靈脈數量：" + data.size()).withStyle(ChatFormatting.GOLD),
                false
        );

        data.allVeins().stream()
                .sorted(Comparator.comparing(SpiritVein::dimension)
                        .thenComparingInt(vein -> vein.center().getX())
                        .thenComparingInt(vein -> vein.center().getZ()))
                .limit(12)
                .forEach(vein -> context.getSource().sendSuccess(
                        () -> Component.literal(spiritVeinSummary(vein, null)).withStyle(vein.tier().color()),
                        false
                ));
        return data.size();
    }

    private static void sendSpiritVeinInfo(ServerPlayer player, SpiritVein vein, BlockPos origin) {
        SpiritVeinState state = vein.state();
        player.sendSystemMessage(Component.literal("靈脈：" + vein.tier().displayName()).withStyle(vein.tier().color(), ChatFormatting.BOLD));
        player.sendSystemMessage(Component.literal("位置：" + positionText(vein.center()) + "  距離：" + distanceText(vein.center(), origin))
                .withStyle(ChatFormatting.GRAY));
        player.sendSystemMessage(Component.literal("靈氣：" + vein.aura() + " / " + vein.tier().maxAura()
                + " (" + percentText(vein.auraRatio()) + ")  恢復：" + vein.tier().regenPerMinute() + "/分鐘")
                .withStyle(ChatFormatting.AQUA));
        player.sendSystemMessage(Component.literal("狀態：" + state.displayName() + "  影響半徑：" + vein.tier().influenceRadius() + " 格")
                .withStyle(state.color()));
    }

    private static String spiritVeinSummary(SpiritVein vein, BlockPos origin) {
        String distance = origin == null ? "-" : distanceText(vein.center(), origin);
        return vein.tier().displayName()
                + " " + positionText(vein.center())
                + " 靈氣 " + vein.aura() + "/" + vein.tier().maxAura()
                + " " + percentText(vein.auraRatio())
                + " 狀態 " + vein.state().displayName()
                + " 距離 " + distance;
    }

    private static String positionText(BlockPos pos) {
        return pos.getX() + ", " + pos.getY() + ", " + pos.getZ();
    }

    private static String distanceText(BlockPos from, BlockPos to) {
        double dx = from.getX() - to.getX();
        double dz = from.getZ() - to.getZ();
        return String.format(Locale.ROOT, "%.0f 格", Math.sqrt(dx * dx + dz * dz));
    }

    private static String percentText(double ratio) {
        return String.format(Locale.ROOT, "%.1f%%", ratio * 100.0D);
    }

    private static int acceptPartyInvite(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = requirePlayer(context);
        if (player == null) {
            return 0;
        }
        PartyService.acceptInvite(player, UuidArgument.getUuid(context, "partyId"));
        return 1;
    }

    private static int declinePartyInvite(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = requirePlayer(context);
        if (player == null) {
            return 0;
        }
        PartyService.declineInvite(player, UuidArgument.getUuid(context, "partyId"));
        return 1;
    }

    private static int acceptDungeonInvite(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = requirePlayer(context);
        if (player == null) {
            return 0;
        }
        DungeonAPI.get().acceptInvite(player, UuidArgument.getUuid(context, "sessionId"));
        return 1;
    }

    private static int declineDungeonInvite(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = requirePlayer(context);
        if (player == null) {
            return 0;
        }
        DungeonAPI.get().declineInvite(player, UuidArgument.getUuid(context, "sessionId"));
        return 1;
    }

    private static int summonNestRiftSelf(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = requirePlayer(context);
        return player == null ? 0 : summonNestRift(context, player);
    }

    private static int summonAncientCaveWorldEvent(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = requirePlayer(context);
        return player != null && AncientCaveWorldEventManager.forceSpawnNear(player) ? 1 : 0;
    }

    private static int summonWorldBossEvent(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = requirePlayer(context);
        return player != null && WorldBossEventManager.forceSpawnNear(player) ? 1 : 0;
    }

    private static int summonNestRiftTarget(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return summonNestRift(context, EntityArgument.getPlayer(context, "player"));
    }

    private static int summonNestRift(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        if (!RPGConfig.INSTANCE.enableMonsterNests.get()) {
            context.getSource().sendFailure(Component.literal("怪物巢穴系統目前已關閉，無法呼叫裂縫。"));
            return 0;
        }
        if (target.level().dimension() != Level.OVERWORLD) {
            context.getSource().sendFailure(Component.literal("怪物巢穴裂縫只能在主世界呼叫。"));
            return 0;
        }

        Optional<BlockPos> pos = NestEventManager.summonEntranceRift(target);
        if (pos.isEmpty()) {
            context.getSource().sendFailure(Component.literal("附近找不到可放置怪物巢穴裂縫的安全地面。"));
            return 0;
        }

        BlockPos blockPos = pos.get();
        context.getSource().sendSuccess(
                () -> Component.literal("已呼叫怪物巢穴裂縫："
                        + blockPos.getX() + ", " + blockPos.getY() + ", " + blockPos.getZ())
                        .withStyle(ChatFormatting.LIGHT_PURPLE),
                true
        );
        return 1;
    }

    private static ServerPlayer requirePlayer(CommandContext<CommandSourceStack> context) {
        if (context.getSource().getEntity() instanceof ServerPlayer player) {
            return player;
        }
        context.getSource().sendFailure(Component.translatable("command.yichederrpg.player_only"));
        return null;
    }

    private static Component stat(String key, int value, ChatFormatting color) {
        return line(key, value, color);
    }

    private static int displayWhole(double value) {
        return (int) Math.round(value);
    }

    private static Component line(String key, Object value, ChatFormatting color) {
        return Component.translatable("command.yichederrpg.line", Component.translatable(key), value).withStyle(color);
    }

    private static Component status(boolean value) {
        return Component.translatable(value ? "command.yichederrpg.status.yes" : "command.yichederrpg.status.no")
                .withStyle(value ? ChatFormatting.GREEN : ChatFormatting.RED);
    }
}
