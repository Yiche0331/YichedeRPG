package com.yichede.yichederrpg.skill;

import com.yichede.yichederrpg.accessory.EquippedWeaponHelper;
import com.yichede.yichederrpg.api.skill.Skill;
import com.yichede.yichederrpg.equipment.EquipmentSetHelper;
import com.yichede.yichederrpg.equipment.RiftGuardianWeaponHelper;
import com.yichede.yichederrpg.firearm.item.FirearmItem;
import com.yichede.yichederrpg.gm.RpgGmTestMode;
import com.yichede.yichederrpg.platform.RpgRegistryBridge;
import com.yichede.yichederrpg.skill.client.SkillClientData;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.TridentItem;

import java.util.Set;

public final class SkillWeaponRequirementHelper {
    private static final Set<String> ANY_WEAPON_SKILLS = Set.of(
            id("life_steal")
    );

    private static final Set<String> MELEE_SKILLS = Set.of(
            id("courage_slash"),
            id("starburst_stream"),
            id("ground_stomp"),
            id("thorns"),
            id("holy_counter"),
            id("berserk"),
            id("blade_storm"),
            id("indomitable_will"),
            id("armor_break"),
            id("iron_will"),
            id("flame_enchant"),
            id("battle_focus"),
            id("berserker_soul"),
            id("mighty_strike"),
            id("jump_slash"),
            id("sunder_slash"),
            id("charge_slash"),
            id("ground_cleave"),
            id("whirlwind_slash"),
            id("battle_cry"),
            id("ironwall_stance"),
            id("execute_slash"),
            id("sword_flight"),
            id("heaven_splitter"),
            id("guardian_oath"),
            id("radiant_sword_domain"),
            id("titan_breaker")
    );

    private static final Set<String> DAGGER_SKILLS = Set.of(
            id("poison_touch"),
            id("combo_master"),
            id("dual_wield_combo"),
            id("backstab_mastery"),
            id("bleeding_cut"),
            id("execution"),
            id("critical_strike"),
            id("evasion"),
            id("shadow_step"),
            id("smoke_bomb"),
            id("assassins_mark"),
            id("sonic_throw"),
            id("shadow_wings"),
            id("void_chain_slash"),
            id("shadow_lotus"),
            id("nightfall_execution")
    );

    private static final Set<String> RANGED_SKILLS = Set.of(
            id("arrow_rain"),
            id("precision_shot"),
            id("steady_aim"),
            id("piercing_shot"),
            id("charged_shot"),
            id("tracking_shot"),
            id("binding_trap"),
            id("retreat_roll"),
            id("explosive_impact"),
            id("marksman"),
            id("wind_wings"),
            id("gale_piercer"),
            id("storm_arrow_volley"),
            id("falcon_focus")
    );

    private static final Set<String> STAFF_SKILLS = Set.of(
            id("mana_shield"),
            id("mana_drain"),
            id("frost_aura"),
            id("thunder_strike"),
            id("mana_bolt"),
            id("fireball_spell"),
            id("lightning_spell"),
            id("freeze_spell"),
            id("tornado_spell"),
            id("earth_spike"),
            id("furious_thunder"),
            id("blizzard_spell"),
            id("meteor_spell"),
            id("thunder_wings"),
            id("arcane_lance"),
            id("gravity_well"),
            id("mana_barrier")
    );

    private static final Set<String> FIREARM_SKILLS = Set.of(
            id("steady_grip"),
            id("spirit_round"),
            id("overcharged_shot"),
            id("spirit_bullet_sweep"),
            id("startrail_bullet_rain"),
            id("heartpiercer_snipe"),
            id("formation_breaker_grenade"),
            id("echo_ricochet"),
            id("bullet_storm"),
            id("judgment_gun_array"),
            id("point_blank_blast"),
            id("spirit_aura_wings")
    );

    private SkillWeaponRequirementHelper() {
    }

    public static Requirement requirementFor(Skill skill) {
        if (skill == null) {
            return Requirement.NONE;
        }
        String skillId = skill.getStringId();
        if (STAFF_SKILLS.contains(skillId)) {
            return Requirement.STAFF;
        }
        if (FIREARM_SKILLS.contains(skillId)) {
            return Requirement.FIREARM;
        }
        if (RANGED_SKILLS.contains(skillId)) {
            return Requirement.RANGED;
        }
        if (DAGGER_SKILLS.contains(skillId)) {
            return Requirement.DAGGER;
        }
        if (MELEE_SKILLS.contains(skillId)) {
            return Requirement.MELEE;
        }
        if (ANY_WEAPON_SKILLS.contains(skillId)) {
            return Requirement.ANY_WEAPON;
        }
        return Requirement.NONE;
    }

    public static boolean hasWeaponRequirement(Skill skill) {
        return requirementFor(skill) != Requirement.NONE;
    }

    public static boolean canUseCurrentWeapon(Player player, Skill skill) {
        return canUseCurrentWeapon(player, requirementFor(skill));
    }

    public static boolean canUseCurrentWeapon(Player player, Requirement requirement) {
        if (RpgGmTestMode.isEnabled(player) || SkillClientData.isGmTestMode()) {
            return true;
        }
        return switch (requirement) {
            case NONE -> true;
            case ANY_WEAPON -> isAnyWeapon(primaryUsableWeapon(player));
            case MELEE -> isMeleeWeapon(primaryUsableWeapon(player));
            case DAGGER -> isDagger(primaryUsableWeapon(player)) || isDagger(usableOffhandWeapon(player));
            case RANGED -> isRangedWeapon(primaryUsableWeapon(player));
            case STAFF -> isStaff(primaryUsableWeapon(player));
            case FIREARM -> isFirearm(primaryUsableWeapon(player));
        };
    }

    public static Component failureMessage(Player player, Skill skill) {
        Requirement requirement = requirementFor(skill);
        if (canUseCurrentWeapon(player, requirement)) {
            return null;
        }
        return Component.translatable("message.yichederrpg.skill_weapon_required", label(requirement));
    }

    public static Component requirementLabel(Skill skill) {
        return label(requirementFor(skill));
    }

    public static Component label(Requirement requirement) {
        return Component.translatable(requirement.translationKey());
    }

    public static Requirement currentWeaponRequirement(Player player) {
        ItemStack primary = primaryUsableWeapon(player);
        if (isFirearm(primary)) {
            return Requirement.FIREARM;
        }
        if (isStaff(primary)) {
            return Requirement.STAFF;
        }
        if (isRangedWeapon(primary)) {
            return Requirement.RANGED;
        }
        if (isDagger(primary) || isDagger(usableOffhandWeapon(player))) {
            return Requirement.DAGGER;
        }
        if (isMeleeWeapon(primary)) {
            return Requirement.MELEE;
        }
        if (isAnyWeapon(primary)) {
            return Requirement.ANY_WEAPON;
        }
        return Requirement.NONE;
    }

    public static boolean isAnyWeapon(ItemStack stack) {
        return isUsable(stack) && EquippedWeaponHelper.isWeaponItem(stack);
    }

    public static boolean isMeleeWeapon(ItemStack stack) {
        if (!isUsable(stack) || isStaff(stack) || isFirearm(stack) || isRangedWeapon(stack)) {
            return false;
        }
        return stack.is(ItemTags.SWORDS)
                || stack.is(ItemTags.SPEARS)
                || stack.is(ItemTags.AXES)
                || stack.getItem() instanceof MaceItem
                || stack.getItem() instanceof TridentItem
                || isDagger(stack);
    }

    public static boolean isDagger(ItemStack stack) {
        if (!isUsable(stack)) {
            return false;
        }
        if (RiftGuardianWeaponHelper.isAssassinDagger(stack)) {
            return true;
        }
        String path = itemPath(stack);
        return path.contains("dagger")
                || path.contains("dualblade")
                || path.contains("stiletto");
    }

    public static boolean isRangedWeapon(ItemStack stack) {
        if (!isUsable(stack)) {
            return false;
        }
        return stack.getItem() instanceof BowItem
                || stack.getItem() instanceof CrossbowItem
                || stack.is(ItemTags.BOW_ENCHANTABLE)
                || stack.is(ItemTags.CROSSBOW_ENCHANTABLE);
    }

    public static boolean isStaff(ItemStack stack) {
        if (!isUsable(stack)) {
            return false;
        }
        return RiftGuardianWeaponHelper.isSpellStaff(stack)
                || itemPath(stack).contains("staff");
    }

    public static boolean isFirearm(ItemStack stack) {
        return isUsable(stack) && stack.getItem() instanceof FirearmItem;
    }

    private static ItemStack primaryUsableWeapon(Player player) {
        if (player == null) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = EquippedWeaponHelper.getPrimaryWeapon(player);
        return isUsable(player, stack) ? stack : ItemStack.EMPTY;
    }

    private static ItemStack usableOffhandWeapon(Player player) {
        if (player == null) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = player.getOffhandItem();
        return isUsable(player, stack) ? stack : ItemStack.EMPTY;
    }

    private static boolean isUsable(ItemStack stack) {
        return stack != null && !stack.isEmpty() && EquipmentSetHelper.canUse(null, stack);
    }

    private static boolean isUsable(Player player, ItemStack stack) {
        return stack != null && !stack.isEmpty() && EquipmentSetHelper.canUse(player, stack);
    }

    private static String itemPath(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return "";
        }
        Identifier id = RpgRegistryBridge.itemId(stack.getItem());
        return id == null ? "" : id.getPath();
    }

    private static String id(String skillPath) {
        return "yichederrpg:" + skillPath;
    }

    public enum Requirement {
        NONE("skill_weapon.yichederrpg.none"),
        ANY_WEAPON("skill_weapon.yichederrpg.any_weapon"),
        MELEE("skill_weapon.yichederrpg.melee"),
        DAGGER("skill_weapon.yichederrpg.dagger"),
        RANGED("skill_weapon.yichederrpg.ranged"),
        STAFF("skill_weapon.yichederrpg.staff"),
        FIREARM("skill_weapon.yichederrpg.firearm");

        private final String translationKey;

        Requirement(String translationKey) {
            this.translationKey = translationKey;
        }

        public String translationKey() {
            return translationKey;
        }
    }
}
