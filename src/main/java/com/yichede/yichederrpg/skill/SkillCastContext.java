package com.yichede.yichederrpg.skill;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.attribute.AttributeTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

public record SkillCastContext(
        ServerLevel level,
        Player caster,
        int skillLevel,
        Vec3 eyePosition,
        Vec3 viewVector,
        double physicalAttack,
        double magicAttack
) {

    public static Optional<SkillCastContext> create(Player caster, int skillLevel) {
        if (!(caster.level() instanceof ServerLevel serverLevel)) {
            return Optional.empty();
        }

        var attributeApi = RPGSystemAPI.getAttributeAPI();
        double physicalAttack = attributeApi
                .map(api -> api.getAttribute(caster, AttributeTypes.PHYSICAL_ATTACK))
                .orElse(0.0D);
        double magicAttack = attributeApi
                .map(api -> api.getAttribute(caster, AttributeTypes.MAGIC_ATTACK))
                .orElse(0.0D);

        return Optional.of(new SkillCastContext(
                serverLevel,
                caster,
                skillLevel,
                caster.getEyePosition(),
                caster.getViewVector(1.0F),
                physicalAttack,
                magicAttack
        ));
    }

    public SpellTargeting.SpellHit lookHit(double range) {
        return SpellTargeting.findLookHit(caster, range);
    }

    public Vec3 projectileStart(double forward, double yOffset) {
        return eyePosition.add(viewVector.scale(forward)).add(0.0D, yOffset, 0.0D);
    }

    public float magicDamage(double flatDamage, double magicAttackScale) {
        return (float) Math.max(1.0D, flatDamage + magicAttack * magicAttackScale);
    }

    public float physicalDamage(double flatDamage, double physicalAttackScale) {
        return (float) Math.max(1.0D, flatDamage + physicalAttack * physicalAttackScale);
    }
}
