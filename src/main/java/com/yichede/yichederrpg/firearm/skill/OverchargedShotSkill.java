package com.yichede.yichederrpg.firearm.skill;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.accessory.EquippedWeaponHelper;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.firearm.FirearmServerState;
import com.yichede.yichederrpg.firearm.item.FirearmItem;
import com.yichede.yichederrpg.skill.ActiveSkill;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public class OverchargedShotSkill extends ActiveSkill {
    public OverchargedShotSkill() {
        super(Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "overcharged_shot"),
                Component.translatable("skill.yichederrpg.overcharged_shot"),
                Rarity.UNCOMMON, 5, 170, 0, 24.0F);
    }

    @Override
    public int getStaminaCost(int level) {
        return 18 + level * 3;
    }

    @Override
    public boolean canCast(Player player, int level) {
        ItemStack weapon = EquippedWeaponHelper.getPrimaryWeapon(player);
        return !weapon.isEmpty() && weapon.getItem() instanceof FirearmItem;
    }

    @Override
    public SkillCastResult cast(Player player, int level) {
        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());
        FirearmServerState.addOverchargedShot(player, level, 1 + Math.max(0, runeLevel));
        if (player.level() instanceof ServerLevel serverLevel) {
            Vec3 pos = player.position().add(0.0D, player.getBbHeight() * 0.58D, 0.0D);
            SkillVisualEffects.play(serverLevel, SkillVisualEffects.OVERCHARGED_SHOT_READY,
                    pos, pos.add(player.getLookAngle().scale(1.2D + runeLevel * 0.15D)),
                    0.8D + runeLevel * 0.08D, 0.75F + level * 0.06F, 0);
        }
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.firearm.overcharged_ready"), true);
        return SkillCastResult.success();
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable("skill.yichederrpg.overcharged_shot.desc",
                String.format(java.util.Locale.ROOT, "%.0f", damageBonusPercent(level)));
    }

    public static float damageMultiplier(int level) {
        return 1.0F + damageBonusPercent(level) / 100.0F;
    }

    public static float damageBonusPercent(int level) {
        return 25.0F + Math.max(1, level) * 5.0F;
    }
}
