package com.yichede.yichederrpg.monster;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.entity.animal.dolphin.Dolphin;
import net.minecraft.world.entity.animal.equine.Llama;
import net.minecraft.world.entity.animal.panda.Panda;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.AbstractVillager;

public final class MobRpgEligibility {
    private MobRpgEligibility() {
    }

    public static boolean shouldUseRpgTemplate(Mob mob) {
        if (mob == null || mob instanceof AbstractVillager) {
            return false;
        }
        if (mob instanceof Enemy || mob.getType().getCategory() == MobCategory.MONSTER) {
            return true;
        }
        return retaliatesWhenHurt(mob);
    }

    public static boolean isPassiveNonRetaliating(Mob mob) {
        if (mob == null) {
            return false;
        }
        if (shouldUseRpgTemplate(mob)) {
            return false;
        }
        if (mob instanceof AbstractVillager || mob instanceof AbstractGolem) {
            return true;
        }

        MobCategory category = mob.getType().getCategory();
        return category == MobCategory.CREATURE
                || category == MobCategory.AMBIENT
                || category == MobCategory.AXOLOTLS
                || category == MobCategory.WATER_CREATURE
                || category == MobCategory.WATER_AMBIENT
                || category == MobCategory.UNDERGROUND_WATER_CREATURE;
    }

    public static boolean retaliatesWhenHurt(Mob mob) {
        return mob instanceof NeutralMob
                || mob instanceof Llama
                || mob instanceof Panda
                || mob instanceof Dolphin
                || isEvilRabbit(mob);
    }

    private static boolean isEvilRabbit(Mob mob) {
        return mob instanceof Rabbit rabbit && rabbit.getVariant() == Rabbit.Variant.EVIL;
    }
}
