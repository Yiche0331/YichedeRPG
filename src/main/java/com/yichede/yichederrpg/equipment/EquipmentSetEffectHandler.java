package com.yichede.yichederrpg.equipment;

import com.yichede.yichederrpg.attribute.AttributeAPIImpl;
import com.yichede.yichederrpg.attribute.AttributeTypes;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

public class EquipmentSetEffectHandler {

    private static final String TAG_PREFIX = "yichederrpg:set:";

    private static final String STR_STACK = TAG_PREFIX + "str_stack";
    private static final String STR_WINDOW_END = TAG_PREFIX + "str_window_end";
    private static final String STR_PROC_COUNT = TAG_PREFIX + "str_proc_count";
    private static final String STR_NEXT_PROC = TAG_PREFIX + "str_next_proc";
    private static final String STR_CD_END = TAG_PREFIX + "str_cd_end";

    private static final String INT_ECHO_READY_END = TAG_PREFIX + "int_echo_ready_end";
    private static final String INT_ECHO_CD_END = TAG_PREFIX + "int_echo_cd_end";

    private static final String VIT_SHIELD_VALUE = TAG_PREFIX + "vit_shield";
    private static final String VIT_REGEN_END = TAG_PREFIX + "vit_regen_end";
    private static final String VIT_REGEN_TICK = TAG_PREFIX + "vit_regen_tick";
    private static final String VIT_CD_END = TAG_PREFIX + "vit_cd_end";

    private static final String AGI_BUFF_END = TAG_PREFIX + "agi_buff_end";
    private static final String AGI_CD_END = TAG_PREFIX + "agi_cd_end";

    private static final String LUK_CD_END = TAG_PREFIX + "luk_cd_end";

    private final AttributeAPIImpl attributeAPI;

    public EquipmentSetEffectHandler(AttributeAPIImpl attributeAPI) {
        this.attributeAPI = attributeAPI;
    }

    public static void onPassiveSkillTriggered(Player player) {
        if (player.level().isClientSide()) {
            return;
        }
        Optional<EquipmentSetHelper.SetInfo> activeSet = EquipmentSetHelper.getActiveFourPieceSet(player);
        if (activeSet.isEmpty() || activeSet.get().archetype() != EquipmentSetHelper.SetArchetype.INTELLIGENCE) {
            return;
        }

        long now = player.level().getGameTime();
        long cdEnd = player.getPersistentData().getLongOr(INT_ECHO_CD_END, 0L);
        if (now < cdEnd) {
            return;
        }

        player.getPersistentData().putLong(INT_ECHO_READY_END, now + intelligenceReadyTicks(activeSet.get()));
    }

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }

        long now = player.level().getGameTime();

        long strWindowEnd = player.getPersistentData().getLongOr(STR_WINDOW_END, 0L);
        if (strWindowEnd > 0 && now > strWindowEnd) {
            player.getPersistentData().putLong(STR_WINDOW_END, 0);
            player.getPersistentData().putInt(STR_PROC_COUNT, 0);
            player.getPersistentData().putLong(STR_NEXT_PROC, 0);
            Optional<EquipmentSetHelper.SetInfo> active = EquipmentSetHelper.getActiveFourPieceSet(player);
            if (active.isPresent() && active.get().archetype() == EquipmentSetHelper.SetArchetype.STRENGTH) {
                long cooldownTicks = Math.round(strengthCooldownSeconds(active.get()) * 20.0);
                player.getPersistentData().putLong(STR_CD_END, now + cooldownTicks);
            }
        }

        long vitRegenEnd = player.getPersistentData().getLongOr(VIT_REGEN_END, 0L);
        if (vitRegenEnd > now) {
            float healPerTick = player.getPersistentData().getFloatOr(VIT_REGEN_TICK, 0.0F);
            if (healPerTick > 0 && !com.yichede.yichederrpg.resource.VoidLethalityHandler.shouldBlockHealing(player)) {
                RpgDamageBridge.heal(player, healPerTick);
            }
        }
    }

    @SubscribeEvent
    public void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD)) {
            return;
        }

        Optional<EquipmentSetHelper.SetInfo> activeSet = EquipmentSetHelper.getActiveFourPieceSet(player);
        if (activeSet.isEmpty()) {
            return;
        }

        EquipmentSetHelper.SetInfo setInfo = activeSet.get();
        if (EquipmentSetHelper.isWorldBossSet(setInfo.setId())) {
            return;
        }
        long now = player.level().getGameTime();

        if (setInfo.archetype() == EquipmentSetHelper.SetArchetype.VITALITY) {
            float shield = player.getPersistentData().getFloatOr(VIT_SHIELD_VALUE, 0.0F);
            if (shield > 0 && event.getAmount() > 0) {
                float blocked = Math.min(shield, event.getAmount());
                event.setAmount(event.getAmount() - blocked);
                player.getPersistentData().putFloat(VIT_SHIELD_VALUE, shield - blocked);
            }

            long cdEnd = player.getPersistentData().getLongOr(VIT_CD_END, 0L);
            if (now >= cdEnd) {
                double maxHealth = attributeAPI.getAttribute(player, AttributeTypes.MAX_HEALTH);
                if (maxHealth > 1 && player.getHealth() / maxHealth < 0.35) {
                    float shieldAmount = (float) (maxHealth * vitalityShieldRatio(setInfo) * setInfo.material().fourPieceScale());
                    float regenPerSec = (float) (maxHealth * vitalityRegenRatio(setInfo) * setInfo.material().fourPieceScale());
                    player.getPersistentData().putFloat(VIT_SHIELD_VALUE, shieldAmount);
                    player.getPersistentData().putFloat(VIT_REGEN_TICK, regenPerSec / 20.0f);
                    player.getPersistentData().putLong(VIT_REGEN_END, now + 80);
                    long cooldownTicks = Math.round(vitalityCooldownSeconds(setInfo) * 20.0);
                    player.getPersistentData().putLong(VIT_CD_END, now + cooldownTicks);
                }
            }
        }

        if (setInfo.archetype() == EquipmentSetHelper.SetArchetype.AGILITY) {
            long cdEnd = player.getPersistentData().getLongOr(AGI_CD_END, 0L);
            if (now >= cdEnd) {
                double evasionRate = Math.max(0.0, Math.min(70.0, attributeAPI.getAttribute(player, AttributeTypes.EVASION_RATE)));
                if (ThreadLocalRandom.current().nextDouble() * 100.0 < evasionRate) {
                    event.setAmount(0.0f);
                    player.getPersistentData().putLong(AGI_BUFF_END, now + agilityBuffTicks(setInfo));
                    long cooldownTicks = Math.round(agilityCooldownSeconds(setInfo) * 20.0);
                    player.getPersistentData().putLong(AGI_CD_END, now + cooldownTicks);
                }
            }
        }
    }

    @SubscribeEvent
    public void onLivingDamagePre(LivingDamageEvent.Pre event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer attacker)) {
            return;
        }

        Optional<EquipmentSetHelper.SetInfo> activeSet = EquipmentSetHelper.getActiveFourPieceSet(attacker);
        if (activeSet.isEmpty()) {
            return;
        }

        EquipmentSetHelper.SetInfo setInfo = activeSet.get();
        if (EquipmentSetHelper.isWorldBossSet(setInfo.setId())) {
            return;
        }
        long now = attacker.level().getGameTime();

        if (setInfo.archetype() == EquipmentSetHelper.SetArchetype.STRENGTH) {
            long cdEnd = attacker.getPersistentData().getLongOr(STR_CD_END, 0L);
            long windowEnd = attacker.getPersistentData().getLongOr(STR_WINDOW_END, 0L);

            if (windowEnd > now) {
                long nextProc = attacker.getPersistentData().getLongOr(STR_NEXT_PROC, 0L);
                int procCount = attacker.getPersistentData().getIntOr(STR_PROC_COUNT, 0);
                int maxProcs = strengthMaxProcs(setInfo);
                if (now >= nextProc && procCount < maxProcs) {
                    double ratio = strengthDamageBonusRatio(setInfo);
                    float boosted = (float) (event.getNewDamage() * (1.0 + ratio));
                    event.setNewDamage(boosted);

                    procCount += 1;
                    attacker.getPersistentData().putInt(STR_PROC_COUNT, procCount);
                    attacker.getPersistentData().putLong(STR_NEXT_PROC, now + 20);

                    if (procCount >= maxProcs) {
                        attacker.getPersistentData().putLong(STR_WINDOW_END, 0);
                        attacker.getPersistentData().putInt(STR_PROC_COUNT, 0);
                        attacker.getPersistentData().putLong(STR_NEXT_PROC, 0);
                        long cooldownTicks = Math.round(strengthCooldownSeconds(setInfo) * 20.0);
                        attacker.getPersistentData().putLong(STR_CD_END, now + cooldownTicks);
                    }
                }
                return;
            }

            if (now >= cdEnd) {
                int stack = attacker.getPersistentData().getIntOr(STR_STACK, 0) + 1;
                if (stack >= strengthRequiredStacks(setInfo)) {
                    attacker.getPersistentData().putInt(STR_STACK, 0);
                    attacker.getPersistentData().putLong(STR_WINDOW_END, now + strengthWindowTicks(setInfo));
                    attacker.getPersistentData().putInt(STR_PROC_COUNT, 0);
                    attacker.getPersistentData().putLong(STR_NEXT_PROC, now);
                } else {
                    attacker.getPersistentData().putInt(STR_STACK, stack);
                }
            }
        }

        if (setInfo.archetype() == EquipmentSetHelper.SetArchetype.INTELLIGENCE) {
            long readyEnd = attacker.getPersistentData().getLongOr(INT_ECHO_READY_END, 0L);
            if (readyEnd > now) {
                double ratio = intelligenceDamageBonusRatio(setInfo);
                event.setNewDamage((float) (event.getNewDamage() * (1.0 + ratio)));
                attacker.getPersistentData().putLong(INT_ECHO_READY_END, 0L);
                long cooldownTicks = Math.round(intelligenceCooldownSeconds(setInfo) * 20.0);
                attacker.getPersistentData().putLong(INT_ECHO_CD_END, now + cooldownTicks);
            }
        }

        if (setInfo.archetype() == EquipmentSetHelper.SetArchetype.AGILITY) {
            long buffEnd = attacker.getPersistentData().getLongOr(AGI_BUFF_END, 0L);
            if (buffEnd > now) {
                double ratio = agilityDamageBonusRatio(setInfo);
                event.setNewDamage((float) (event.getNewDamage() * (1.0 + ratio)));
                attacker.getPersistentData().putLong(AGI_BUFF_END, 0L);
            }
        }
    }

    @SubscribeEvent
    public void onLivingDrops(LivingDropsEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer killer)) {
            return;
        }

        Optional<EquipmentSetHelper.SetInfo> activeSet = EquipmentSetHelper.getActiveFourPieceSet(killer);
        if (activeSet.isEmpty() || activeSet.get().archetype() != EquipmentSetHelper.SetArchetype.LUCK) {
            return;
        }

        if (event.getDrops().isEmpty()) {
            return;
        }

        long now = killer.level().getGameTime();
        long cdEnd = killer.getPersistentData().getLongOr(LUK_CD_END, 0L);
        if (now < cdEnd) {
            return;
        }

        EquipmentSetHelper.SetInfo setInfo = activeSet.get();
        double chance = luckExtraDropChance(setInfo);
        if (ThreadLocalRandom.current().nextDouble() >= chance) {
            return;
        }

        List<ItemEntity> drops = new ArrayList<>(event.getDrops());
        LivingEntity entity = event.getEntity();
        int extraCopies = luckExtraDropCopies(setInfo);
        for (int i = 0; i < extraCopies; i++) {
            ItemEntity pick = drops.get(ThreadLocalRandom.current().nextInt(drops.size()));
            ItemStack copy = pick.getItem().copy();
            copy.setCount(1);

            ItemEntity extra = new ItemEntity(entity.level(), entity.getX(), entity.getY() + 0.5, entity.getZ(), copy);
            extra.setDefaultPickUpDelay();
            event.getDrops().add(extra);
        }

        long cooldownTicks = Math.round(luckCooldownSeconds(setInfo) * 20.0);
        killer.getPersistentData().putLong(LUK_CD_END, now + cooldownTicks);
    }

    private static boolean isFirstJobGeneratedSet(EquipmentSetHelper.SetInfo setInfo) {
        return EquipmentSetHelper.isGeneratedFirstJobSetId(setInfo.setId());
    }

    private static int strengthRequiredStacks(EquipmentSetHelper.SetInfo setInfo) {
        return isFirstJobGeneratedSet(setInfo) ? 4 : 5;
    }

    private static int strengthMaxProcs(EquipmentSetHelper.SetInfo setInfo) {
        return isFirstJobGeneratedSet(setInfo) ? 3 : 4;
    }

    private static long strengthWindowTicks(EquipmentSetHelper.SetInfo setInfo) {
        return isFirstJobGeneratedSet(setInfo) ? 120L : 100L;
    }

    private static double strengthCooldownSeconds(EquipmentSetHelper.SetInfo setInfo) {
        return (isFirstJobGeneratedSet(setInfo) ? 5.0 : 6.0) * setInfo.material().cooldownFactor();
    }

    private static double strengthDamageBonusRatio(EquipmentSetHelper.SetInfo setInfo) {
        double percent = isFirstJobGeneratedSet(setInfo) ? 70.0 : (120.0 / 3.0);
        return percent * setInfo.material().fourPieceScale() / 100.0;
    }

    private static long intelligenceReadyTicks(EquipmentSetHelper.SetInfo setInfo) {
        return isFirstJobGeneratedSet(setInfo) ? 120L : 100L;
    }

    private static double intelligenceCooldownSeconds(EquipmentSetHelper.SetInfo setInfo) {
        return (isFirstJobGeneratedSet(setInfo) ? 6.0 : 8.0) * setInfo.material().cooldownFactor();
    }

    private static double intelligenceDamageBonusRatio(EquipmentSetHelper.SetInfo setInfo) {
        double percent = isFirstJobGeneratedSet(setInfo) ? 80.0 : 50.0;
        return percent * setInfo.material().fourPieceScale() / 100.0;
    }

    private static double vitalityShieldRatio(EquipmentSetHelper.SetInfo setInfo) {
        return isFirstJobGeneratedSet(setInfo) ? 0.35 : 0.25;
    }

    private static double vitalityRegenRatio(EquipmentSetHelper.SetInfo setInfo) {
        return isFirstJobGeneratedSet(setInfo) ? 0.03 : 0.02;
    }

    private static double vitalityCooldownSeconds(EquipmentSetHelper.SetInfo setInfo) {
        return (isFirstJobGeneratedSet(setInfo) ? 16.0 : 20.0) * setInfo.material().cooldownFactor();
    }

    private static long agilityBuffTicks(EquipmentSetHelper.SetInfo setInfo) {
        return isFirstJobGeneratedSet(setInfo) ? 120L : 80L;
    }

    private static double agilityCooldownSeconds(EquipmentSetHelper.SetInfo setInfo) {
        return (isFirstJobGeneratedSet(setInfo) ? 4.0 : 6.0) * setInfo.material().cooldownFactor();
    }

    private static double agilityDamageBonusRatio(EquipmentSetHelper.SetInfo setInfo) {
        double percent = isFirstJobGeneratedSet(setInfo) ? 65.0 : 40.0;
        return percent * setInfo.material().fourPieceScale() / 100.0;
    }

    private static double luckExtraDropChance(EquipmentSetHelper.SetInfo setInfo) {
        double baseChance = isFirstJobGeneratedSet(setInfo) ? 0.25 : 0.20;
        return baseChance * (1.0 + setInfo.material().triggerRateMod());
    }

    private static int luckExtraDropCopies(EquipmentSetHelper.SetInfo setInfo) {
        return isFirstJobGeneratedSet(setInfo) ? 2 : 1;
    }

    private static double luckCooldownSeconds(EquipmentSetHelper.SetInfo setInfo) {
        return (isFirstJobGeneratedSet(setInfo) ? 4.0 : 5.0) * setInfo.material().cooldownFactor();
    }
}
