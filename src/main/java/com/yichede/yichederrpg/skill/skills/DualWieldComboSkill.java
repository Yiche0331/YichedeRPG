package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.PassiveTriggerContext;
import com.yichede.yichederrpg.accessory.EquippedWeaponHelper;
import com.yichede.yichederrpg.equipment.EquipmentSetHelper;
import com.yichede.yichederrpg.equipment.RiftGuardianWeaponHelper;
import com.yichede.yichederrpg.event.ItemDurabilityHandler;
import com.yichede.yichederrpg.skill.PassiveSkill;
import com.yichede.yichederrpg.skill.SpellAnimationScheduler;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.SpellDamage;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

public class DualWieldComboSkill extends PassiveSkill {
    private static final Set<UUID> APPLYING_EXTRA_HIT = new HashSet<>();
    private static final int OFFHAND_SWING_DELAY_TICKS = 4;

    public DualWieldComboSkill() {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "dual_wield_combo"),
                Component.translatable("skill.yichederrpg.dual_wield_combo"),
                Rarity.RARE,
                10,
                PassiveTriggerType.ON_ATTACK
        );
    }

    @Override
    public int getStaminaCost(int level) {
        return 8 + level;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(8, 18 - level);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable(
                "skill_desc.yichederrpg.dual_wield_combo",
                format(triggerChance(level) * 100.0F),
                format(extraDamageMultiplier(level) * 100.0F),
                format(getCooldown(level) / 20.0D)
        );
    }

    @Override
    public boolean canCast(Player player, int level) {
        if (APPLYING_EXTRA_HIT.contains(player.getUUID())) {
            return false;
        }
        if (!isUsableAssassinDagger(player, EquippedWeaponHelper.getPrimaryWeapon(player))
                || !isUsableAssassinDagger(player, player.getOffhandItem())) {
            return false;
        }
        return player.getRandom().nextFloat() < triggerChance(level);
    }

    @Override
    public void onPassiveTrigger(Player player, int level, PassiveTriggerContext context) {
        LivingEntity target = context.target();
        if (target == null || player.level().isClientSide() || context.damage() <= 0.0F) {
            return;
        }

        float damage = Math.max(1.0F,
                context.damage() * extraDamageMultiplier(level)
                        + physicalAttack(player) * (0.025F + level * 0.003F));
        ServerLevel serverLevel = (ServerLevel) player.level();

        APPLYING_EXTRA_HIT.add(player.getUUID());
        try {
            SpellDamage.physical(serverLevel, player, target, damage);
        } finally {
            APPLYING_EXTRA_HIT.remove(player.getUUID());
        }

        triggerOffhandSwing(player);

        SkillVisualEffects.play(serverLevel, SkillVisualEffects.GENERIC_SWEEP_HIT,
                target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D),
                target.getBbWidth(), Math.max(1.0F, target.getBbHeight()), 0);
        serverLevel.playSound(
                null,
                target.getX(),
                target.getY(),
                target.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.PLAYERS,
                0.72F,
                1.55F
        );
    }

    private static void triggerOffhandSwing(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer) || serverPlayer.level().getServer() == null) {
            return;
        }
        UUID playerId = serverPlayer.getUUID();
        SpellAnimationScheduler.schedule(serverPlayer.level().getServer(), OFFHAND_SWING_DELAY_TICKS, server -> {
            ServerPlayer currentPlayer = server.getPlayerList().getPlayer(playerId);
            if (currentPlayer == null
                    || !isUsableAssassinDagger(currentPlayer, currentPlayer.getOffhandItem())) {
                return;
            }
            currentPlayer.swing(InteractionHand.OFF_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
        });
    }

    private static boolean isUsableAssassinDagger(Player player, ItemStack stack) {
        return RiftGuardianWeaponHelper.isAssassinDagger(stack)
                && !ItemDurabilityHandler.isBroken(stack)
                && EquipmentSetHelper.canUse(player, stack);
    }

    private static float triggerChance(int level) {
        return Math.min(0.42F, 0.16F + level * 0.026F);
    }

    private static float extraDamageMultiplier(int level) {
        return Math.min(0.72F, 0.34F + level * 0.038F);
    }

    private static float physicalAttack(Player player) {
        return (float) AssassinSkillHelper.physicalAttack(player);
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
