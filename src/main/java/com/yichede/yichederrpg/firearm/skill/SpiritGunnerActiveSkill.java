package com.yichede.yichederrpg.firearm.skill;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.skill.ActiveSkill;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

abstract class SpiritGunnerActiveSkill extends ActiveSkill {
    protected SpiritGunnerActiveSkill(String id, Rarity rarity, int maxLevel,
                                      int baseCooldown, float castRange) {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, id),
                Component.translatable("skill.yichederrpg." + id),
                rarity,
                maxLevel,
                baseCooldown,
                0,
                castRange
        );
    }

    @Override
    public int getManaCost(int level) {
        return 0;
    }

    @Override
    public boolean canCast(Player player, int level) {
        return SpiritGunnerSkillHelper.hasUsableFirearm(player);
    }
}
