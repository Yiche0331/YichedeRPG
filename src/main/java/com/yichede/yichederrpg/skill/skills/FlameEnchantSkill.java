package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.accessory.EquippedWeaponHelper;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.PassiveTriggerContext;
import com.yichede.yichederrpg.skill.PassiveSkill;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.SpellArea;
import com.yichede.yichederrpg.skill.SpellDamage;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;

public class FlameEnchantSkill extends PassiveSkill {
    private static final ThreadLocal<Boolean> APPLYING_BONUS_DAMAGE = ThreadLocal.withInitial(() -> false);
    private static final float BASE_BONUS_RATIO = 0.08F;
    private static final float BONUS_RATIO_PER_LEVEL = 0.02F;
    private static final float MAX_TARGET_HEALTH_RATIO = 0.05F;

    public FlameEnchantSkill() {
        super(
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "flame_enchant"),
            Component.translatable("skill.yichederrpg.flame_enchant"),
            Rarity.UNCOMMON,
            10,
            PassiveTriggerType.ON_ATTACK
        );
    }

    @Override
    public int getManaCost(int level) {
        return 0;
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable("skill_desc.yichederrpg.flame_enchant",
                formatPercent(bonusRatio(level)), formatPercent(MAX_TARGET_HEALTH_RATIO));
    }

    @Override
    public boolean canCast(Player player, int level) {
        return true;
    }

    @Override
    public void onPassiveTrigger(Player player, int level, PassiveTriggerContext context) {
        LivingEntity target = context.target();
        if (target == null || player.level().isClientSide() || !isWeaponAttack(player, context)) return;

        float damage = bonusFireDamage(level, context.damage(), target);
        if (damage <= 0.0F) {
            return;
        }

        ServerLevel serverLevel = (ServerLevel) player.level();
        APPLYING_BONUS_DAMAGE.set(true);
        try {
            SpellDamage.physicalBonus(serverLevel, player, target, damage, 4);
        } finally {
            APPLYING_BONUS_DAMAGE.set(false);
        }
        
        SkillVisualEffects.play(serverLevel, SkillVisualEffects.GENERIC_FIRE_HIT,
                target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D),
                0.6D, level, 0);
        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());
        if (runeLevel > 0) {
            target.igniteForSeconds(2.0F + runeLevel);
            for (LivingEntity nearby : SpellArea.livingTargets(serverLevel, player, target.position(),
                    1.65D + runeLevel * 0.22D, 2.0D, 5 + runeLevel)) {
                if (nearby != target) {
                    nearby.igniteForSeconds(1.0F + runeLevel * 0.5F);
                    SkillVisualEffects.play(serverLevel, SkillVisualEffects.GENERIC_FIRE_HIT,
                            nearby.position().add(0.0D, nearby.getBbHeight() * 0.5D, 0.0D),
                            0.5D, 0.8F, 0);
                }
            }
        }
    }

    public static boolean isApplyingBonusDamage() {
        return APPLYING_BONUS_DAMAGE.get();
    }

    private static boolean isWeaponAttack(Player player, PassiveTriggerContext context) {
        DamageSource source = context == null ? null : context.damageSource();
        if (isApplyingBonusDamage()
                || source != null && (source.is(DamageTypes.MAGIC) || source.is(DamageTypeTags.IS_PROJECTILE))) {
            return false;
        }
        ItemStack weapon = EquippedWeaponHelper.getPrimaryWeapon(player);
        return !weapon.isEmpty() && EquippedWeaponHelper.isWeaponItem(weapon);
    }

    private static float bonusFireDamage(int level, float weaponDamage, LivingEntity target) {
        if (weaponDamage <= 0.0F || target == null) {
            return 0.0F;
        }
        float uncapped = weaponDamage * bonusRatio(level);
        float cap = Math.max(1.0F, target.getMaxHealth() * MAX_TARGET_HEALTH_RATIO);
        return Math.max(1.0F, Math.min(uncapped, cap));
    }

    private static float bonusRatio(int level) {
        return BASE_BONUS_RATIO + Math.max(1, level) * BONUS_RATIO_PER_LEVEL;
    }

    private static String formatPercent(float value) {
        return String.format(Locale.ROOT, "%.0f", value * 100.0F);
    }
}
