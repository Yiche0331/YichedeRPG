package com.yichede.yichederrpg.equipment;

import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.accessory.EquippedWeaponHelper;
import com.yichede.yichederrpg.api.equipment.AffixInstance;
import com.yichede.yichederrpg.api.equipment.EquipmentType;
import com.yichede.yichederrpg.equipment.potential.PotentialSystem;
import com.yichede.yichederrpg.event.ItemDurabilityHandler;
import com.yichede.yichederrpg.job.PlayerEffectiveLevel;
import com.yichede.yichederrpg.job.client.ClassQuestClientData;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Locale;

@SuppressWarnings({"null", "nullness", "unchecked", "rawtypes"})
public class EquipmentEventHandler {
    
    private final EquipmentAPIImpl api;
    private static final String REQ_WARN_TAG = "yichederrpg:req_level_warn";
    
    public EquipmentEventHandler(EquipmentAPIImpl api) {
        this.api = api;
    }
    
    @SubscribeEvent
    public void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        boolean rpgEquipment = api.isRPGEquipment(stack);

        if (!rpgEquipment) {
            appendAxeIdentityInfo(stack, event.getToolTip());
            return;
        }

        List<Component> tooltip = event.getToolTip();

        appendRefineName(stack, tooltip);
        
        // 添加稀有度
        Rarity rarity = api.getRarity(stack);
        tooltip.add(1, rarity.getDisplayComponent());

        // Show the total growth requirement derived from equipment tier and local equipment level.
        int requirementInsertIndex = Math.min(2, tooltip.size());
        int requiredGrowthLevel = getRequiredGrowthLevel(stack);
        if (requiredGrowthLevel > 0) {
            Player viewer = event.getEntity();
            boolean insufficient = viewer != null && visibleTotalGrowthLevel(viewer) < requiredGrowthLevel && !viewer.isCreative();
            ChatFormatting color = insufficient ? ChatFormatting.RED : ChatFormatting.GRAY;
            tooltip.add(requirementInsertIndex++, Component.translatable("tooltip.yichederrpg.required_level",
                    requiredGrowthLevel).withStyle(color));
        }
        appendBrokenInfo(stack, tooltip);
        appendRepairStoneRequirement(stack, tooltip);
        appendEquipmentProfileInfo(stack, tooltip);
        appendAffinityInfo(stack, tooltip);
        appendEquipmentLevelBonuses(stack, tooltip);
        appendFixedBonuses(stack, tooltip);
        appendAxeIdentityInfo(stack, tooltip);
        appendRiftGuardianWeaponInfo(stack, tooltip);
        appendRefineInfo(stack, tooltip);
        appendSetInfo(stack, tooltip);
        appendPotentialInfo(stack, tooltip);
        
        // 添加詞綴（合併相同屬性的詞綴）
        List<AffixInstance> affixes = api.getAffixes(stack);
        if (!affixes.isEmpty()) {
            tooltip.add(Component.empty());
            
            // 按屬性合併詞綴
            Map<String, MergedAffix> mergedAffixes = new java.util.LinkedHashMap<>();
            
            for (AffixInstance instance : affixes) {
                api.getAffix(instance.affixId()).ifPresent(affix -> {
                    // 對於 StatAffix，使用屬性ID作為合併鍵
                    String mergeKey = getMergeKey(affix, instance);
                    
                    mergedAffixes.merge(mergeKey, 
                        new MergedAffix(affix, instance.effectiveValue(), 1),
                        (existing, newAffix) -> {
                            // 合併數值和計數
                            return new MergedAffix(
                                existing.affix, 
                                existing.totalValue + newAffix.totalValue,
                                existing.count + 1
                            );
                        });
                });
            }
            
            // 顯示合併後的詞綴
            for (MergedAffix merged : mergedAffixes.values()) {
                merged.affix.applyTooltip(stack, merged.totalValue, tooltip);
                // 如果有多個相同詞綴，顯示數量
                if (merged.count > 1) {
                    tooltip.set(tooltip.size() - 1, 
                        tooltip.get(tooltip.size() - 1)
                            .copy()
                            .append(Component.translatable("tooltip.yichederrpg.affix_count", merged.count)
                                .withStyle(ChatFormatting.GRAY)));
                }
            }
        }
        
        // 添加精煉等級（如果有）
        // TODO: 從精煉系統獲取
    }

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        if (player.isCreative()) {
            return;
        }
        // 降低成本：每秒檢查一次
        if (player.tickCount % 20 != 0) {
            return;
        }

        // 檢查所有裝備槽位 + 雙手
        enforceRequirement(player, EquipmentSlot.HEAD);
        enforceRequirement(player, EquipmentSlot.CHEST);
        enforceRequirement(player, EquipmentSlot.LEGS);
        enforceRequirement(player, EquipmentSlot.FEET);
        enforceRequirement(player, EquipmentSlot.MAINHAND);
        enforceRequirement(player, EquipmentSlot.OFFHAND);
    }

    @SubscribeEvent
    public void onLivingEquipmentChange(LivingEquipmentChangeEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()) {
            return;
        }
        EquipmentSlot slot = event.getSlot();
        if (slot.getType() != EquipmentSlot.Type.HUMANOID_ARMOR || event.getTo().isEmpty()) {
            return;
        }
        if (EquipmentWearRestrictionHelper.blockReason(player, event.getTo(), api).blocked()) {
            enforceRequirement(player, slot);
        }
    }

    @SubscribeEvent
    public void onAttackEntity(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || player.isCreative()) {
            return;
        }
        ItemStack stack = EquippedWeaponHelper.getPrimaryWeapon(player);
        if (!shouldBlockUse(player, stack)) {
            return;
        }
        event.setCanceled(true);
        warnRequirement(player, stack);
    }

    @SubscribeEvent
    public void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || player.isCreative()) {
            return;
        }
        ItemStack stack = event.getItemStack();
        if (!shouldBlockUse(player, stack)) {
            return;
        }
        event.setCanceled(true);
        warnRequirement(player, stack);
    }

    private boolean shouldBlockUse(Player player, ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        // 只限制武器（盔甲穿戴已由 tick 強制卸下）
        var equipmentType = api.getEquipmentType(stack);
        if (!api.isRPGEquipment(stack) || !equipmentType.isWeapon()) {
            return false;
        }
        int requiredGrowthLevel = getRequiredGrowthLevel(stack);
        return requiredGrowthLevel > 0 && PlayerEffectiveLevel.totalGrowthLevel(player) < requiredGrowthLevel;
    }

    private void warnRequirement(Player player, ItemStack stack) {
        long now = player.level().getGameTime();
        long last = player.getPersistentData().getLongOr(REQ_WARN_TAG, 0L);
        if (now - last < 60) {
            return;
        }

        int requiredGrowthLevel = getRequiredGrowthLevel(stack);
        if (api.isRPGEquipment(stack)
                && requiredGrowthLevel > 0
                && PlayerEffectiveLevel.totalGrowthLevel(player) < requiredGrowthLevel) {
            player.getPersistentData().putLong(REQ_WARN_TAG, now);
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, 
                    Component.translatable("message.yichederrpg.weapon_level_required",
                            requiredGrowthLevel,
                            PlayerEffectiveLevel.totalGrowthLevel(player)).withStyle(ChatFormatting.RED),
                    true
            );
            return;
        }
    }

    private int getRequiredGrowthLevel(ItemStack stack) {
        return EquipmentSetHelper.getRequiredGrowthLevel(stack);
    }

    private int visibleTotalGrowthLevel(Player player) {
        if (player == null) {
            return 0;
        }
        if (player.level().isClientSide()) {
            return Math.max(
                    PlayerEffectiveLevel.totalGrowthLevel(player),
                    ClassQuestClientData.totalGrowthLevel(player.experienceLevel)
            );
        }
        return PlayerEffectiveLevel.totalGrowthLevel(player);
    }

    private void appendRepairStoneRequirement(ItemStack stack, List<Component> tooltip) {
        if (!stack.isDamageableItem() || stack.getDamageValue() <= 0) {
            return;
        }
        int equipLevel = EquipmentLevelHelper.getTotalGrowthLevel(stack);
        int stoneCost = ItemDurabilityHandler.calculateRepairStoneCost(equipLevel);
        tooltip.add(Component.translatable("tooltip.yichederrpg.repair_stone.required", stoneCost).withStyle(ChatFormatting.YELLOW));
    }

    private void appendFixedBonuses(ItemStack stack, List<Component> tooltip) {
        List<Component> lines = FixedEquipmentBonusHelper.buildTooltip(stack);
        if (lines.isEmpty()) {
            return;
        }
        tooltip.add(Component.empty());
        tooltip.add(Component.translatable("tooltip.yichederrpg.base_stats").withStyle(ChatFormatting.DARK_GREEN));
        tooltip.addAll(lines);
    }

    private void appendAxeIdentityInfo(ItemStack stack, List<Component> tooltip) {
        if (api.getEquipmentType(stack) != EquipmentType.AXE) {
            return;
        }
        tooltip.add(Component.empty());
        tooltip.add(Component.translatable("tooltip.yichederrpg.axe_identity.title").withStyle(ChatFormatting.DARK_RED));
        tooltip.add(Component.translatable("tooltip.yichederrpg.axe_identity.charged").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.yichederrpg.axe_identity.cleave").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.yichederrpg.axe_identity.imbalance").withStyle(ChatFormatting.GRAY));
    }

    private void appendBrokenInfo(ItemStack stack, List<Component> tooltip) {
        if (!ItemDurabilityHandler.isBroken(stack)) {
            return;
        }
        tooltip.add(Component.translatable("tooltip.yichederrpg.item_broken").withStyle(ChatFormatting.RED));
        tooltip.add(Component.translatable("tooltip.yichederrpg.item_broken.no_stats").withStyle(ChatFormatting.DARK_RED));
    }

    @SubscribeEvent
    public void onLivingDamagePost(LivingDamageEvent.Post event) {
        var source = event.getSource().getEntity();
        if (!(source instanceof Player attacker)) {
            return;
        }
        ItemStack stack = EquippedWeaponHelper.getPrimaryWeapon(attacker);
        if (stack.isEmpty() || !api.isRPGEquipment(stack)) {
            return;
        }
        if (!EquipmentSetHelper.canUse(attacker, stack)) {
            return;
        }
        int refineLevel = RpgItemDataBridge.getOrDefault(stack, ModDataComponents.REFINE_LEVEL, 0);
        if (refineLevel < 20) {
            return;
        }
        float damage = event.getHealthDamage();
        if (damage <= 0) {
            return;
        }
        float heal = (float) (damage * 0.05);
        attacker.heal(heal);
    }

    private void enforceRequirement(Player player, EquipmentSlot slot) {
        ItemStack stack = player.getItemBySlot(slot);
        if (stack.isEmpty()) {
            return;
        }
        EquipmentWearRestrictionHelper.BlockReason blockReason =
                EquipmentWearRestrictionHelper.blockReason(player, stack, api);
        if (!blockReason.blocked()) {
            return;
        }

        // 卸下
        ItemStack removed = stack.copy();
        player.setItemSlot(slot, ItemStack.EMPTY);

        boolean added = player.getInventory().add(removed);
        if (!added) {
            player.drop(removed, false, net.minecraft.util.Prediction.SERVER_ONLY);
        }

        // 防刷屏：每 3 秒提示一次
        long now = player.level().getGameTime();
        long last = player.getPersistentData().getLongOr(REQ_WARN_TAG, 0L);
        if (now - last >= 60) {
            player.getPersistentData().putLong(REQ_WARN_TAG, now);
            Component message = EquipmentWearRestrictionHelper.blockedMessage(player, stack, api, blockReason);
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, message.copy().withStyle(ChatFormatting.RED), true);
        }
    }
    
    private String getMergeKey(com.yichede.yichederrpg.api.equipment.Affix affix, AffixInstance instance) {
        // 如果是 StatAffix，使用屬性ID作為鍵
        if (affix instanceof com.yichede.yichederrpg.equipment.affix.StatAffix statAffix) {
            return statAffix.getAttributeId() + "_" + statAffix.isPercentage();
        }
        // 其他類型的詞綴使用詞綴ID
        return instance.affixId();
    }
    
    private record MergedAffix(
        com.yichede.yichederrpg.api.equipment.Affix affix,
        double totalValue,
        int count
    ) {}

    private void appendEquipmentProfileInfo(ItemStack stack, List<Component> tooltip) {
        EquipmentProfile profile = EquipmentProfileHelper.resolveProfile(stack);
        tooltip.add(Component.translatable("tooltip.yichederrpg.equipment_profile", readableProfile(profile))
                .withStyle(ChatFormatting.GRAY));
    }

    private void appendAffinityInfo(ItemStack stack, List<Component> tooltip) {
        List<EquipmentAffinity> affinities = EquipmentAffinityHelper.affinities(stack);
        if (affinities.isEmpty()) {
            return;
        }

        var text = readableAffinity(affinities.get(0)).copy();
        for (int i = 1; i < affinities.size(); i++) {
            text.append(Component.literal(" / "));
            text.append(readableAffinity(affinities.get(i)));
        }
        tooltip.add(Component.translatable("tooltip.yichederrpg.equipment_affinity", text)
                .withStyle(ChatFormatting.GRAY));
    }

    private void appendSetInfo(ItemStack stack, List<Component> tooltip) {
        EquipmentSetHelper.getSetInfo(stack).ifPresent(info -> {
            tooltip.add(Component.empty());
            tooltip.add(Component.translatable("tooltip.yichederrpg.set.name", readableSetName(info)).withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.translatable("tooltip.yichederrpg.set.quality",
                            readableSetMaterial(info.material()))
                    .withStyle(ChatFormatting.GRAY));
            for (Component line : setEffectLines(info)) {
                tooltip.add(line.copy().withStyle(ChatFormatting.DARK_GREEN));
            }
        });
    }

    private List<Component> setEffectLines(EquipmentSetHelper.SetInfo info) {
        if (EquipmentSetHelper.isWorldBossSet(info.setId())) {
            return List.of(
                    Component.translatable("tooltip.yichederrpg.world_boss_set.two_piece"),
                    Component.translatable("tooltip.yichederrpg.world_boss_set.four_piece")
            );
        }
        if ("starter_vitality".equals(info.setId())) {
            return List.of(Component.translatable("tooltip.yichederrpg.set.effect.starter"));
        }
        if (EquipmentProgression.isFirstJobStarterSetId(info.setId())) {
            return starterSetEffectLines(info.setId());
        }

        if (EquipmentSetHelper.isGeneratedFirstJobSetId(info.setId())) {
            return firstJobSetEffectLines(info);
        }

        EquipmentSetHelper.SetMaterial material = info.material();
        return switch (info.archetype()) {
            case STRENGTH -> List.of(
                    Component.translatable("tooltip.yichederrpg.set.effect.strength",
                            formatDecimal(120.0 * material.fourPieceScale() / 3.0)),
                    Component.translatable("tooltip.yichederrpg.set.cooldown", formatDecimal(6.0 * material.cooldownFactor()))
            );
            case INTELLIGENCE -> List.of(
                    Component.translatable("tooltip.yichederrpg.set.effect.intelligence",
                            formatDecimal(50.0 * material.fourPieceScale())),
                    Component.translatable("tooltip.yichederrpg.set.cooldown", formatDecimal(8.0 * material.cooldownFactor()))
            );
            case VITALITY -> List.of(
                    Component.translatable("tooltip.yichederrpg.set.effect.vitality_shield",
                            formatDecimal(25.0 * material.fourPieceScale())),
                    Component.translatable("tooltip.yichederrpg.set.effect.vitality_regen",
                            formatDecimal(2.0 * material.fourPieceScale())),
                    Component.translatable("tooltip.yichederrpg.set.cooldown", formatDecimal(20.0 * material.cooldownFactor()))
            );
            case AGILITY -> List.of(
                    Component.translatable("tooltip.yichederrpg.set.effect.agility",
                            formatDecimal(40.0 * material.fourPieceScale())),
                    Component.translatable("tooltip.yichederrpg.set.cooldown", formatDecimal(6.0 * material.cooldownFactor()))
            );
            case LUCK -> List.of(
                    Component.translatable("tooltip.yichederrpg.set.effect.luck",
                            formatDecimal(20.0 * (1.0 + material.triggerRateMod()))),
                    Component.translatable("tooltip.yichederrpg.set.cooldown", formatDecimal(5.0 * material.cooldownFactor()))
            );
        };
    }

    private List<Component> firstJobSetEffectLines(EquipmentSetHelper.SetInfo info) {
        EquipmentSetHelper.SetMaterial material = info.material();
        return switch (info.archetype()) {
            case STRENGTH -> List.of(
                    Component.translatable("tooltip.yichederrpg.set.effect.first_job.strength",
                            formatDecimal(70.0 * material.fourPieceScale())),
                    Component.translatable("tooltip.yichederrpg.set.cooldown", formatDecimal(5.0 * material.cooldownFactor()))
            );
            case INTELLIGENCE -> List.of(
                    Component.translatable("tooltip.yichederrpg.set.effect.first_job.intelligence",
                            formatDecimal(80.0 * material.fourPieceScale())),
                    Component.translatable("tooltip.yichederrpg.set.cooldown", formatDecimal(6.0 * material.cooldownFactor()))
            );
            case VITALITY -> List.of(
                    Component.translatable("tooltip.yichederrpg.set.effect.first_job.vitality_shield",
                            formatDecimal(35.0 * material.fourPieceScale())),
                    Component.translatable("tooltip.yichederrpg.set.effect.first_job.vitality_regen",
                            formatDecimal(3.0 * material.fourPieceScale())),
                    Component.translatable("tooltip.yichederrpg.set.cooldown", formatDecimal(16.0 * material.cooldownFactor()))
            );
            case AGILITY -> List.of(
                    Component.translatable("tooltip.yichederrpg.set.effect.first_job.agility",
                            formatDecimal(65.0 * material.fourPieceScale())),
                    Component.translatable("tooltip.yichederrpg.set.cooldown", formatDecimal(4.0 * material.cooldownFactor()))
            );
            case LUCK -> List.of(
                    Component.translatable("tooltip.yichederrpg.set.effect.first_job.luck",
                            formatDecimal(25.0 * (1.0 + material.triggerRateMod()))),
                    Component.translatable("tooltip.yichederrpg.set.cooldown", formatDecimal(4.0 * material.cooldownFactor()))
            );
        };
    }

    private Component readableSetName(EquipmentSetHelper.SetInfo info) {
        if (EquipmentSetHelper.isWorldBossSet(info.setId())) {
            return Component.translatable("set.yichederrpg.world_boss_myriad");
        }
        if ("starter_vitality".equals(info.setId())) {
            return Component.translatable("set.yichederrpg.starter_vitality");
        }
        if (EquipmentProgression.isFirstJobStarterSetId(info.setId())) {
            int tier = EquipmentProgression.classStarterTier(info.setId());
            return Component.translatable("set.yichederrpg.class_starter",
                    EquipmentProgression.stageName(tier),
                    ClassStarterEquipment.flowName(EquipmentProgression.classStarterClass(info.setId())));
        }
        if (EquipmentSetHelper.isGeneratedFirstJobSetId(info.setId())) {
            int tier = generatedJobSetTier(info.setId());
            if (tier > EquipmentProgression.FIRST_JOB_TIER) {
                return Component.literal(tier + "轉")
                        .append(readableSetMaterial(info.material()))
                        .append(readableSetArchetype(info.archetype()))
                        .append(Component.literal("套裝"));
            }
            return Component.translatable("set.yichederrpg.first_job_generated",
                    readableSetMaterial(info.material()),
                    readableSetArchetype(info.archetype()));
        }
        if (EquipmentSetHelper.isGeneratedNoviceSetId(info.setId())) {
            return Component.translatable("set.yichederrpg.novice_generated",
                    readableSetMaterial(info.material()),
                    readableSetArchetype(info.archetype()));
        }
        return Component.translatable("set.yichederrpg.generated",
                readableSetMaterial(info.material()),
                readableSetArchetype(info.archetype()));
    }

    private List<Component> starterSetEffectLines(String setId) {
        int tier = EquipmentProgression.classStarterTier(setId);
        int allStats = switch (tier) {
            case EquipmentProgression.SECOND_JOB_TIER -> 5;
            case EquipmentProgression.THIRD_JOB_TIER -> 8;
            default -> 3;
        };
        int health = switch (tier) {
            case EquipmentProgression.SECOND_JOB_TIER -> 140;
            case EquipmentProgression.THIRD_JOB_TIER -> 220;
            default -> 80;
        };
        int resource = switch (tier) {
            case EquipmentProgression.SECOND_JOB_TIER -> 70;
            case EquipmentProgression.THIRD_JOB_TIER -> 110;
            default -> 40;
        };
        return List.of(
                Component.translatable("tooltip.yichederrpg.set.effect.class_starter.stats", allStats),
                Component.translatable("tooltip.yichederrpg.set.effect.class_starter.resources", health, resource, resource)
        );
    }

    private int generatedJobSetTier(String setId) {
        if (setId != null && setId.startsWith("job_set_")) {
            int start = "job_set_".length();
            int end = setId.indexOf('_', start);
            if (end > start) {
                try {
                    return Integer.parseInt(setId.substring(start, end));
                } catch (NumberFormatException ignored) {
                    return EquipmentProgression.FIRST_JOB_TIER;
                }
            }
        }
        return EquipmentProgression.FIRST_JOB_TIER;
    }

    private Component readableSetMaterial(EquipmentSetHelper.SetMaterial material) {
        return switch (material) {
            case LEATHER -> Component.translatable("set_material.yichederrpg.leather");
            case CHAINMAIL -> Component.translatable("set_material.yichederrpg.chainmail");
            case IRON -> Component.translatable("set_material.yichederrpg.iron");
            case GOLDEN -> Component.translatable("set_material.yichederrpg.golden");
            case DIAMOND -> Component.translatable("set_material.yichederrpg.diamond");
            case NETHERITE -> Component.translatable("set_material.yichederrpg.netherite");
        };
    }

    private Component readableSetArchetype(EquipmentSetHelper.SetArchetype archetype) {
        return switch (archetype) {
            case STRENGTH -> Component.translatable("set_archetype.yichederrpg.strength");
            case INTELLIGENCE -> Component.translatable("set_archetype.yichederrpg.intelligence");
            case VITALITY -> Component.translatable("set_archetype.yichederrpg.vitality");
            case AGILITY -> Component.translatable("set_archetype.yichederrpg.agility");
            case LUCK -> Component.translatable("set_archetype.yichederrpg.luck");
        };
    }

    private Component readableAffinity(EquipmentAffinity affinity) {
        return switch (affinity) {
            case MELEE -> Component.translatable("equipment_affinity.yichederrpg.melee");
            case STABBING -> Component.translatable("equipment_affinity.yichederrpg.stabbing");
            case SHOOTING -> Component.translatable("equipment_affinity.yichederrpg.shooting");
            case FIREARM -> Component.translatable("equipment_affinity.yichederrpg.firearm");
            case ARCANE -> Component.translatable("equipment_affinity.yichederrpg.arcane");
            case GUARDIAN -> Component.translatable("equipment_affinity.yichederrpg.guardian");
            case SUPPORT -> Component.translatable("equipment_affinity.yichederrpg.support");
            case LUCK -> Component.translatable("equipment_affinity.yichederrpg.luck");
        };
    }

    private Component readableProfile(EquipmentProfile profile) {
        return Component.translatable(profile.translationKey());
    }

    private void appendEquipmentLevelBonuses(ItemStack stack, List<Component> tooltip) {
        int level = EquipmentLevelHelper.getTotalGrowthLevel(stack);
        if (level <= 0) {
            return;
        }
        List<Component> lines = buildEquipmentLevelLines(stack, level);
        if (lines.isEmpty()) {
            return;
        }
        tooltip.add(Component.empty());
        tooltip.add(Component.translatable("tooltip.yichederrpg.equipment_level_bonus", level).withStyle(ChatFormatting.DARK_GREEN));
        lines.forEach(tooltip::add);
    }

    private List<Component> buildEquipmentLevelLines(ItemStack stack, int level) {
        EquipmentType type = api.getEquipmentType(stack);
        List<Component> lines = new ArrayList<>();
        if (type.isWeapon() && !RiftGuardianWeaponHelper.usesDedicatedLevelBonus(stack)) {
            addBonusLine(lines, Component.translatable("attribute.yichederrpg.physical_attack"), level * 1.5);
        }
        for (RiftGuardianWeaponHelper.AttributeBonus bonus : RiftGuardianWeaponHelper.getIntrinsicBonuses(stack, level)) {
            addBonusLine(lines, Component.translatable("attribute.yichederrpg." + bonus.attributeId()), bonus.value());
        }

        switch (type) {
            case HELMET -> {
                addBonusLine(lines, Component.translatable("attribute.yichederrpg.defense"), level * 0.2);
                addBonusLine(lines, Component.translatable("attribute.yichederrpg.max_health"), level * 0.2);
            }
            case CHESTPLATE -> {
                addBonusLine(lines, Component.translatable("attribute.yichederrpg.defense"), level * 0.5);
                addBonusLine(lines, Component.translatable("attribute.yichederrpg.max_health"), level * 0.4);
            }
            case LEGGINGS -> {
                addBonusLine(lines, Component.translatable("attribute.yichederrpg.defense"), level * 0.3);
                addBonusLine(lines, Component.translatable("attribute.yichederrpg.max_health"), level * 0.3);
            }
            case BOOTS -> {
                addBonusLine(lines, Component.translatable("attribute.yichederrpg.defense"), level * 0.2);
                addBonusLine(lines, Component.translatable("attribute.yichederrpg.move_speed"), level * 0.1);
            }
            default -> {
                // no extra lines
            }
        }
        return lines;
    }

    private void appendRefineName(ItemStack stack, List<Component> tooltip) {
        int refineLevel = RpgItemDataBridge.getOrDefault(stack, ModDataComponents.REFINE_LEVEL, 0);
        if (refineLevel <= 0 || tooltip.isEmpty()) {
            return;
        }
        Component baseName = tooltip.get(0);
        tooltip.set(0, baseName.copy()
                .append(Component.literal(" +" + refineLevel).withStyle(ChatFormatting.GOLD)));
    }

    private void appendRefineInfo(ItemStack stack, List<Component> tooltip) {
        int refineLevel = RpgItemDataBridge.getOrDefault(stack, ModDataComponents.REFINE_LEVEL, 0);
        if (refineLevel <= 0) {
            return;
        }
        tooltip.add(Component.empty());
        tooltip.add(Component.translatable("tooltip.yichederrpg.refine_level", refineLevel).withStyle(ChatFormatting.AQUA));

        EquipmentType type = api.getEquipmentType(stack);
        var bonus = type.isWeapon()
                ? com.yichede.yichederrpg.api.refine.RefineBonus.forWeapon(refineLevel)
                : type.isArmor()
                    ? com.yichede.yichederrpg.api.refine.RefineBonus.forArmor(refineLevel)
                    : com.yichede.yichederrpg.api.refine.RefineBonus.NONE;

        if (type.isWeapon() && !RiftGuardianWeaponHelper.isSpellStaff(stack)) {
            tooltip.add(Component.translatable("tooltip.yichederrpg.refine.percent_bonus", Component.translatable("attribute.yichederrpg.physical_attack"), formatDecimal(bonus.attackBonus())).withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.translatable("tooltip.yichederrpg.refine.percent_bonus", Component.translatable("attribute.yichederrpg.attack_speed"), formatDecimal(refineLevel * 0.05)).withStyle(ChatFormatting.GOLD));
            if (refineLevel >= 15) {
                tooltip.add(Component.translatable("tooltip.yichederrpg.refine.milestone_speed").withStyle(ChatFormatting.GREEN));
            }
            if (refineLevel >= 20) {
                tooltip.add(Component.translatable("tooltip.yichederrpg.refine.milestone_lifesteal").withStyle(ChatFormatting.GREEN));
            }
        } else if (type.isWeapon()) {
            tooltip.add(Component.translatable("tooltip.yichederrpg.refine.percent_bonus", Component.translatable("attribute.yichederrpg.magic_attack"), formatDecimal(bonus.attackBonus())).withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.translatable("tooltip.yichederrpg.refine.percent_bonus", Component.translatable("attribute.yichederrpg.cooldown_reduction"), formatDecimal(refineLevel * 0.05)).withStyle(ChatFormatting.GOLD));
        } else if (type.isArmor()) {
            if (bonus.defenseBonus() > 0) {
                tooltip.add(Component.translatable("tooltip.yichederrpg.refine.percent_bonus", Component.translatable("attribute.yichederrpg.defense"), formatDecimal(bonus.defenseBonus())).withStyle(ChatFormatting.GOLD));
            }
            if (bonus.healthBonus() > 0) {
                tooltip.add(Component.translatable("tooltip.yichederrpg.refine.percent_bonus", Component.translatable("attribute.yichederrpg.max_health"), formatDecimal(bonus.healthBonus())).withStyle(ChatFormatting.GOLD));
            }
            if (bonus.damageReduction() > 0) {
                tooltip.add(Component.translatable("tooltip.yichederrpg.refine.percent_bonus", Component.translatable("attribute.yichederrpg.physical_reduction"), formatDecimal(bonus.damageReduction())).withStyle(ChatFormatting.GOLD));
            }
        }
    }

    private void appendPotentialInfo(ItemStack stack, List<Component> tooltip) {
        tooltip.add(Component.empty());
        tooltip.addAll(PotentialSystem.buildTooltip(stack));
    }

    private void addBonusLine(List<Component> lines, Component label, double value) {
        if (value <= 0) {
            return;
        }
        lines.add(Component.translatable("tooltip.yichederrpg.bonus_flat", label, formatDecimal(value)).withStyle(ChatFormatting.GOLD));
    }

    private void appendRiftGuardianWeaponInfo(ItemStack stack, List<Component> tooltip) {
        String weaponId = RpgItemDataBridge.getOrDefault(stack, ModDataComponents.RIFT_GUARDIAN_WEAPON_ID, "");
        if (weaponId.isBlank()) {
            return;
        }
        RiftGuardianWeaponHelper.getDefinition(weaponId).ifPresent(definition -> {
            tooltip.add(Component.empty());
            String exclusiveKey = RiftGuardianWeaponHelper.isWorldBossWeapon(stack)
                    ? "tooltip.yichederrpg.world_boss_weapon.exclusive"
                    : "tooltip.yichederrpg.rift_guardian_weapon.exclusive";
            tooltip.add(Component.translatable(exclusiveKey)
                    .withStyle(ChatFormatting.DARK_PURPLE));
            tooltip.add(Component.translatable(definition.tooltipKey()).withStyle(ChatFormatting.LIGHT_PURPLE));
            if (RiftGuardianWeaponHelper.isAssassinDagger(stack)) {
                tooltip.add(Component.translatable("tooltip.yichederrpg.assassin_dagger.offhand_half")
                        .withStyle(ChatFormatting.GRAY));
            }
        });
    }

    private String formatDecimal(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }
}

