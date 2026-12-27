package com.yichede.yichederrpg.api.skill;

import net.minecraft.world.entity.player.Player;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ISkillAPI {
    
    void registerSkill(Skill skill);
    
    Optional<Skill> getSkill(String skillId);
    
    Collection<Skill> getAllSkills();
    
    List<LearnedSkill> getLearnedSkills(Player player);
    
    boolean hasLearned(Player player, String skillId);
    
    boolean learnSkill(Player player, String skillId);

    boolean forgetSkill(Player player, String skillId);
    
    boolean upgradeSkill(Player player, String skillId);

    default boolean directUpgradeSkill(Player player, String skillId) {
        return upgradeSkill(player, skillId);
    }
    
    int getSkillLevel(Player player, String skillId);
    
    boolean checkAndTrigger(Player player, String skillId);
    
    long getCooldownRemaining(Player player, String skillId);
    
    boolean isOnCooldown(Player player, String skillId);
    
    boolean isGCDReady(Player player);

    List<String> getEquippedActiveSkills(Player player);

    SkillCastResult castEquippedActiveSkill(Player player, int slot);
    
    List<String> getEquippedPassiveSkills(Player player);
    
    boolean equipSkill(Player player, String skillId, int slot, boolean activeSlot);

    default boolean equipSkill(Player player, String skillId, int slot) {
        return equipSkill(player, skillId, slot, false);
    }
    
    void unequipSkill(Player player, int slot, boolean activeSlot);

    default void unequipSkill(Player player, int slot) {
        unequipSkill(player, slot, false);
    }
}
