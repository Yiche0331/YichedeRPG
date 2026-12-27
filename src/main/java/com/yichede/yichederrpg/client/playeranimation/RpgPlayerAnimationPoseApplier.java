package com.yichede.yichederrpg.client.playeranimation;

import com.yichede.yichederrpg.playeranimation.RpgPlayerAnimationIds;
import com.yichede.yichederrpg.client.VisibleWeaponClientData;
import com.yichede.yichederrpg.skill.SkillWeaponRequirementHelper;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;

public final class RpgPlayerAnimationPoseApplier {
    private RpgPlayerAnimationPoseApplier() {
    }

    public static void apply(AbstractClientPlayer player, PlayerModel model) {
        RpgPlayerAnimationClientData.ActiveAnimation animation =
                RpgPlayerAnimationClientData.active(player.getUUID());
        if (animation == null) {
            if (shouldApplyFirearmCombatPose(player)) {
                applyFirearmCombatPose(player, model);
                syncWearParts(model);
            }
            return;
        }

        float progress = animation.progress(RpgPlayerAnimationClientData.currentGameTime());
        switch (animation.animationId()) {
            case RpgPlayerAnimationIds.WEAPON_SLASH -> {
                if (isHoldingDagger(player)) {
                    applyDaggerSlash(player, model, progress);
                } else {
                    applyWeaponSlash(player, model, progress);
                }
            }
            case RpgPlayerAnimationIds.SKILL_SLASH -> applySkillSlash(player, model, progress);
            case RpgPlayerAnimationIds.SKILL_SHOOT -> {
                if (isHoldingFirearm(player)) {
                    applyFirearmCombatPose(player, model);
                } else {
                    applySkillShoot(player, model, progress);
                }
            }
            case RpgPlayerAnimationIds.FIREARM_SHOOT -> applyFirearmCombatPose(player, model);
            case RpgPlayerAnimationIds.SKILL_DASH -> applySkillDash(player, model, progress);
            case RpgPlayerAnimationIds.SKILL_CAST -> applySkillCast(player, model, progress);
            case RpgPlayerAnimationIds.DAGGER_SLASH -> applyDaggerSlash(player, model, progress);
            case RpgPlayerAnimationIds.DAGGER_STAB -> applyDaggerStab(player, model, progress);
            case RpgPlayerAnimationIds.DAGGER_DASH -> applyDaggerDash(player, model, progress);
            default -> applySkillCast(player, model, progress);
        }

        syncWearParts(model);
    }

    private static void applyWeaponSlash(AbstractClientPlayer player, PlayerModel model, float progress) {
        float pulse = pulse(progress);
        float side = armSide(player);
        ModelPart mainArm = mainArm(player, model);
        ModelPart offArm = offArm(player, model);

        model.body.yRot += side * 0.28F * pulse;
        mainArm.xRot += -1.20F * pulse;
        mainArm.yRot += side * 0.55F * pulse;
        mainArm.zRot += side * 0.34F * pulse;
        offArm.xRot += -0.25F * pulse;
        offArm.yRot += -side * 0.18F * pulse;
        offArm.zRot += -side * 0.12F * pulse;
    }

    private static void applySkillSlash(AbstractClientPlayer player, PlayerModel model, float progress) {
        float windup = 1.0F - smooth(Math.clamp(progress / 0.35F, 0.0F, 1.0F));
        float strike = pulse(Math.clamp((progress - 0.12F) / 0.88F, 0.0F, 1.0F));
        float side = armSide(player);
        ModelPart mainArm = mainArm(player, model);
        ModelPart offArm = offArm(player, model);

        model.body.yRot += side * (0.22F * windup + 0.55F * strike);
        model.body.xRot += 0.08F * strike;
        mainArm.xRot += 0.48F * windup - 1.70F * strike;
        mainArm.yRot += side * (-0.55F * windup + 0.82F * strike);
        mainArm.zRot += side * (0.42F * windup + 0.45F * strike);
        offArm.xRot += -0.35F * strike;
        offArm.yRot += -side * 0.28F * strike;
    }

    private static void applySkillCast(AbstractClientPlayer player, PlayerModel model, float progress) {
        if (isHoldingStaff(player)) {
            applyStaffCast(player, model, progress);
            return;
        }

        float hold = hold(progress);
        model.body.xRot += 0.08F * hold;

        model.rightArm.xRot += -1.28F * hold;
        model.rightArm.yRot += -0.36F * hold;
        model.rightArm.zRot += 0.18F * hold;

        model.leftArm.xRot += -1.28F * hold;
        model.leftArm.yRot += 0.36F * hold;
        model.leftArm.zRot += -0.18F * hold;
    }

    private static void applyStaffCast(AbstractClientPlayer player, PlayerModel model, float progress) {
        float windup = 1.0F - smooth(Math.clamp(progress / 0.35F, 0.0F, 1.0F));
        float hold = hold(progress);
        float release = smooth(Math.clamp((progress - 0.62F) / 0.38F, 0.0F, 1.0F)) * hold;
        float drawX = Mth.sin(progress * Mth.PI * 2.0F) * hold;
        float drawY = Mth.cos(progress * Mth.PI * 2.0F) * hold;
        float side = armSide(player);
        ModelPart mainArm = mainArm(player, model);
        ModelPart offArm = offArm(player, model);

        model.body.yRot += side * (0.10F * hold + 0.08F * drawX - 0.08F * release);
        model.body.xRot += 0.04F * hold;
        mainArm.xRot += 0.14F * windup - 1.18F * hold - 0.12F * release;
        mainArm.yRot += side * (0.22F * hold + 0.18F * drawX);
        mainArm.zRot += side * (0.42F * hold + 0.16F * drawY + 0.10F * release);
        offArm.xRot += -0.58F * hold;
        offArm.yRot += -side * (0.24F * hold + 0.10F * drawX);
        offArm.zRot += -side * (0.16F * hold + 0.06F * drawY);
    }

    private static void applySkillShoot(AbstractClientPlayer player, PlayerModel model, float progress) {
        float hold = hold(progress);
        float side = armSide(player);
        ModelPart mainArm = mainArm(player, model);
        ModelPart offArm = offArm(player, model);

        model.body.yRot += side * 0.16F * hold;
        mainArm.xRot += -1.42F * hold;
        mainArm.yRot += side * 0.10F * hold;
        mainArm.zRot += side * 0.05F * hold;
        offArm.xRot += -1.05F * hold;
        offArm.yRot += -side * 0.35F * hold;
    }

    private static void applyFirearmCombatPose(AbstractClientPlayer player, PlayerModel model) {
        float side = armSide(player);
        ModelPart mainArm = mainArm(player, model);
        ModelPart offArm = offArm(player, model);
        float headX = Math.clamp(model.head.xRot, -0.70F, 0.70F);
        float headY = Math.clamp(model.head.yRot, -0.85F, 0.85F);

        model.body.xRot += 0.015F;
        model.body.yRot += side * 0.03F;
        mainArm.x += side * 0.35F;
        offArm.x -= side * 0.65F;
        mainArm.xRot = -1.12F + headX * 0.28F;
        mainArm.yRot = -side * 0.12F + headY * 0.45F;
        mainArm.zRot = side * 0.04F;
        offArm.xRot = -1.10F + headX * 0.22F;
        offArm.yRot = side * 0.30F + headY * 0.35F;
        offArm.zRot = -side * 0.24F;
    }

    private static void applySkillDash(AbstractClientPlayer player, PlayerModel model, float progress) {
        float lean = pulse(progress);
        float side = armSide(player);
        ModelPart mainArm = mainArm(player, model);
        ModelPart offArm = offArm(player, model);

        model.body.xRot += 0.22F * lean;
        mainArm.xRot += 0.58F * lean;
        mainArm.zRot += side * 0.22F * lean;
        offArm.xRot += 0.36F * lean;
        offArm.zRot += -side * 0.18F * lean;
        model.rightLeg.xRot += -0.28F * lean;
        model.leftLeg.xRot += -0.28F * lean;
    }

    private static void applyDaggerSlash(AbstractClientPlayer player, PlayerModel model, float progress) {
        float snap = pulse(progress);
        float guard = hold(progress);
        float side = armSide(player);
        ModelPart mainArm = mainArm(player, model);
        ModelPart offArm = offArm(player, model);

        model.body.yRot += side * 0.22F * snap;
        model.body.xRot += 0.05F * snap;
        mainArm.xRot += -0.72F * snap;
        mainArm.yRot += side * 0.32F * snap;
        mainArm.zRot += side * 0.72F * snap;
        offArm.xRot += -0.38F * guard;
        offArm.yRot += -side * 0.22F * guard;
        offArm.zRot += -side * 0.16F * guard;
    }

    private static void applyDaggerStab(AbstractClientPlayer player, PlayerModel model, float progress) {
        float windup = 1.0F - smooth(Math.clamp(progress / 0.30F, 0.0F, 1.0F));
        float thrust = pulse(Math.clamp((progress - 0.08F) / 0.92F, 0.0F, 1.0F));
        float side = armSide(player);
        ModelPart mainArm = mainArm(player, model);
        ModelPart offArm = offArm(player, model);

        model.body.xRot += 0.16F * thrust;
        model.body.yRot += side * (-0.16F * windup + 0.10F * thrust);
        mainArm.xRot += 0.30F * windup - 1.38F * thrust;
        mainArm.yRot += side * (-0.34F * windup + 0.12F * thrust);
        mainArm.zRot += side * (-0.42F * windup + 0.18F * thrust);
        offArm.xRot += -0.46F * thrust;
        offArm.yRot += -side * 0.26F * thrust;
        model.rightLeg.xRot += -0.12F * thrust;
        model.leftLeg.xRot += 0.10F * thrust;
    }

    private static void applyDaggerDash(AbstractClientPlayer player, PlayerModel model, float progress) {
        float lean = hold(progress);
        float cut = pulse(Math.clamp((progress - 0.20F) / 0.80F, 0.0F, 1.0F));
        float side = armSide(player);
        ModelPart mainArm = mainArm(player, model);
        ModelPart offArm = offArm(player, model);

        model.body.xRot += 0.30F * lean;
        model.body.yRot += side * 0.18F * cut;
        mainArm.xRot += 0.45F * lean - 1.08F * cut;
        mainArm.yRot += side * 0.28F * cut;
        mainArm.zRot += side * 0.34F * cut;
        offArm.xRot += 0.36F * lean;
        offArm.zRot += -side * 0.24F * lean;
        model.rightLeg.xRot += -0.30F * lean;
        model.leftLeg.xRot += -0.18F * lean;
    }

    private static ModelPart mainArm(AbstractClientPlayer player, PlayerModel model) {
        return player.getMainArm() == HumanoidArm.LEFT ? model.leftArm : model.rightArm;
    }

    private static ModelPart offArm(AbstractClientPlayer player, PlayerModel model) {
        return player.getMainArm() == HumanoidArm.LEFT ? model.rightArm : model.leftArm;
    }

    private static float armSide(AbstractClientPlayer player) {
        return player.getMainArm() == HumanoidArm.LEFT ? -1.0F : 1.0F;
    }

    private static boolean isHoldingStaff(AbstractClientPlayer player) {
        return SkillWeaponRequirementHelper.isStaff(animationWeapon(player));
    }

    private static boolean isHoldingDagger(AbstractClientPlayer player) {
        return SkillWeaponRequirementHelper.isDagger(animationWeapon(player));
    }

    private static boolean isHoldingFirearm(AbstractClientPlayer player) {
        return SkillWeaponRequirementHelper.isFirearm(animationWeapon(player));
    }

    private static boolean shouldApplyFirearmCombatPose(AbstractClientPlayer player) {
        return isHoldingFirearm(player) && VisibleWeaponClientData.isWeaponAttackActive(player);
    }

    private static ItemStack animationWeapon(AbstractClientPlayer player) {
        ItemStack weapon = VisibleWeaponClientData.getVisibleWeapon(player);
        return weapon.isEmpty() ? player.getMainHandItem() : weapon;
    }

    private static float pulse(float progress) {
        return Mth.sin(Mth.PI * Math.clamp(progress, 0.0F, 1.0F));
    }

    private static float hold(float progress) {
        float rise = smooth(Math.clamp(progress / 0.22F, 0.0F, 1.0F));
        float fall = 1.0F - smooth(Math.clamp((progress - 0.78F) / 0.22F, 0.0F, 1.0F));
        return rise * fall;
    }

    private static float smooth(float progress) {
        float t = Math.clamp(progress, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    private static void syncWearParts(PlayerModel model) {
        copyPose(model.hat, model.head);
        copyPose(model.jacket, model.body);
        copyPose(model.rightSleeve, model.rightArm);
        copyPose(model.leftSleeve, model.leftArm);
        copyPose(model.rightPants, model.rightLeg);
        copyPose(model.leftPants, model.leftLeg);
    }

    private static void copyPose(ModelPart target, ModelPart source) {
        target.loadPose(source.storePose());
        target.xScale = source.xScale;
        target.yScale = source.yScale;
        target.zScale = source.zScale;
    }
}
