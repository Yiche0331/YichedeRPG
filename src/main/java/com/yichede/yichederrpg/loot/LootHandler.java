package com.yichede.yichederrpg.loot;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.accessory.AccessorySpecialEffectHandler;
import com.yichede.yichederrpg.config.RPGConfig;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.Skill;
import com.yichede.yichederrpg.dungeon.DungeonEventHandler;
import com.yichede.yichederrpg.dungeon.DungeonManager;
import com.yichede.yichederrpg.dungeon.DungeonSavedData;
import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.dungeon.DungeonLootSavedData;
import com.yichede.yichederrpg.hubraid.HubRaidManager;
import com.yichede.yichederrpg.monster.MonsterAPIImpl;
import com.yichede.yichederrpg.monster.PesticideFrenzyHandler;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.registry.SkillBookVariants;
import com.yichede.yichederrpg.skill.skills.TreasureHunterSkill;
import com.yichede.yichederrpg.equipment.EquipmentLevelHelper;
import com.yichede.yichederrpg.equipment.EquipmentProgression;
import com.yichede.yichederrpg.equipment.EquipmentSetHelper;
import com.yichede.yichederrpg.equipment.DroppedEquipmentBaseBonusHelper;
import com.yichede.yichederrpg.equipment.RiftGuardianWeaponHelper;
import com.yichede.yichederrpg.equipment.RiftHunterBowHelper;
import com.yichede.yichederrpg.firearm.registry.FirearmItems;
import com.yichede.yichederrpg.dungeon.RiftGuardianCombatRules;
import com.yichede.yichederrpg.fivedomain.FiveDomainCoreType;
import com.yichede.yichederrpg.item.RiftAccessoryBoxItem;
import com.yichede.yichederrpg.item.SkillPageType;
import com.yichede.yichederrpg.job.ClassQuestManager;
import com.yichede.yichederrpg.job.PlayerEffectiveLevel;
import com.yichede.yichederrpg.job.PlayerClass;
import com.yichede.yichederrpg.monster.MobRpgEligibility;
import com.yichede.yichederrpg.platform.RpgArmorBridge;
import com.yichede.yichederrpg.platform.RpgRegistryBridge;
import com.yichede.yichederrpg.skill.SkillClassRequirementHelper;
import com.yichede.yichederrpg.skill.SkillUsageHelper;
import com.yichede.yichederrpg.skill.SkillWeaponRequirementHelper;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.*;
import net.minecraft.world.item.equipment.ArmorType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
@SuppressWarnings("nullness")
public class LootHandler {
    
    private static final Random RANDOM = new Random();
    
    // 基礎技能書掉落機率
    private static final double SKILL_PAGE_BASE_CHANCE = 0.015; // 1.5%
    
    // 額外裝備掉落機率
    private static final double EXTRA_EQUIPMENT_CHANCE = 0.15; // 15%
    private static final double SCROLL_RARE_CHANCE = 0.05; // 5%
    private static final double SCROLL_EPIC_CHANCE = 0.10; // 10%
    private static final double SCROLL_LEGENDARY_CHANCE = 0.15; // 15%
    private static final double RIFT_GUARDIAN_SCROLL_CHANCE = 0.40; // 40%
    private static final double SKILL_UPGRADE_POTION_BASE_CHANCE = 0.002; // 0.2%
    private static final double PESTICIDE_BASE_CHANCE = 0.05; // 5%
    private static final double FORGET_SCROLL_RARE_CHANCE = 0.003; // 0.3%
    private static final double FORGET_SCROLL_EPIC_CHANCE = 0.006; // 0.6%
    private static final double FORGET_SCROLL_LEGENDARY_CHANCE = 0.012; // 1.2%
    private static final double POTENTIAL_CUBE_RARE_CHANCE = 0.30; // 30%
    private static final double POTENTIAL_CUBE_EPIC_CHANCE = 0.20; // 20%
    private static final double POTENTIAL_CUBE_LEGENDARY_CHANCE = 0.15; // 15%
    private static final double POTENTIAL_CUBE_GUARDIAN_CHANCE = 0.35; // 35%
    private static final double ENHANCEMENT_TICKET_COMMON_CHANCE = 0.05; // 5%
    private static final double ENHANCEMENT_TICKET_UNCOMMON_CHANCE = 0.20; // 20%
    private static final double ENHANCEMENT_TICKET_RARE_CHANCE = 0.30; // 30%
    private static final double ENHANCEMENT_TICKET_EPIC_CHANCE = 0.40; // 40%
    private static final double ENHANCEMENT_TICKET_LEGENDARY_CHANCE = 0.45; // 45%
    private static final double ENHANCEMENT_TICKET_GUARDIAN_CHANCE = 0.70; // 70%
    private static final double MAI_LOTTERY_COMMON_CHANCE = 0.002; // 0.2%
    private static final double MAI_LOTTERY_UNCOMMON_CHANCE = 0.005; // 0.5%
    private static final double MAI_LOTTERY_RARE_CHANCE = 0.01; // 1%
    private static final double MAI_LOTTERY_EPIC_CHANCE = 0.02; // 2%
    private static final double MAI_LOTTERY_LEGENDARY_CHANCE = 0.03; // 3%
    private static final double MAI_LOTTERY_GUARDIAN_CHANCE = 0.05; // 5%
    private static final double RIFT_GUARDIAN_WEAPON_BASE_CHANCE = 0.06; // 6%
    private static final double RIFT_GUARDIAN_WEAPON_250_CHANCE = 0.08; // 8%
    private static final double RIFT_GUARDIAN_WEAPON_300_CHANCE = 0.10; // 10%
    private static final double RIFT_HUNTER_BOW_BOX_BASE_CHANCE = 0.03; // 3%
    private static final double RIFT_HUNTER_BOW_BOX_250_CHANCE = 0.04; // 4%
    private static final double RIFT_HUNTER_BOW_BOX_300_CHANCE = 0.05; // 5%
    private static final double ACCESSORY_FRAGMENT_UNCOMMON_CHANCE = 0.01; // 1%
    private static final double ACCESSORY_FRAGMENT_RARE_CHANCE = 0.03; // 3%
    private static final double ACCESSORY_FRAGMENT_EPIC_CHANCE = 0.08; // 8%
    private static final double ACCESSORY_FRAGMENT_LEGENDARY_CHANCE = 0.15; // 15%
    private static final double ACCESSORY_BOX_RARE_CHANCE = 0.003; // 0.3%
    private static final double ACCESSORY_BOX_EPIC_CHANCE = 0.012; // 1.2%
    private static final double ACCESSORY_BOX_LEGENDARY_CHANCE = 0.025; // 2.5%
    private static final double RIFT_GUARDIAN_ACCESSORY_BOX_CHANCE = 0.10; // 10%
    private static final double RIFT_GUARDIAN_ACCESSORY_DIRECT_CHANCE = 0.03; // 3%
    private static final double MID_ALCHEMY_FORMULA_BASE_CHANCE = 0.006; // 0.6%
    private static final double HIGH_ALCHEMY_FORMULA_BASE_CHANCE = 0.002; // 0.2%
    private static final double FIVE_DOMAIN_CORE_CHANCE = 0.05; // 5%

    private static final double PLAYER_DAMAGE_RATIO = 0.5;
    private static final String TREASURE_HUNTER_SKILL_ID = "yichederrpg:treasure_hunter";
    

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public static void onMobDrops(LivingDropsEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) {
            return;
        }

        if (!(entity instanceof Mob mob)) {
            redirectDungeonDrops(event, entity);
            return;
        }

        if (HubRaidManager.isRaidMob(mob)) {
            return;
        }

        if (ClassQuestManager.isTrainingMob(mob)) {
            event.getDrops().clear();
            return;
        }

        var monsterAPI = RPGSystemAPI.getMonsterAPI();
        var equipmentAPI = RPGSystemAPI.getEquipmentAPI();
        
        if (monsterAPI.isEmpty() || equipmentAPI.isEmpty()) {
            redirectDungeonDrops(event, mob);
            return;
        }
        
        // 檢查是否為動物（被動生物）
        boolean isAnimal = isPassiveAnimal(mob);
        
        Rarity monsterRarity = monsterAPI.get().getRarity(mob);
        boolean pesticideFrenzied = PesticideFrenzyHandler.isFrenzied(mob);
        Rarity lootRarity = !isAnimal && pesticideFrenzied ? PesticideFrenzyHandler.upgradeLootRarity(monsterRarity) : monsterRarity;
        Player treasurePlayer = resolveLootPlayer(event, mob);
        if (!isAnimal && treasurePlayer != null) {
            lootRarity = AccessorySpecialEffectHandler.adjustLootRarity(treasurePlayer, lootRarity, RANDOM);
        }
        int treasureHunterLevel = !isAnimal ? getEquippedSkillLevel(treasurePlayer, TREASURE_HUNTER_SKILL_ID) : 0;
        double lootMultiplier = monsterRarity.getLootMultiplier();
        boolean dungeonMob = ModDimensions.isDungeon(mob.level());
        boolean riftGuardian = mob.getPersistentData().getBooleanOr(DungeonEventHandler.RIFT_GUARDIAN_TAG, false);
        if (riftGuardian) {
            lootMultiplier *= Math.max(1.0D, mob.getPersistentData().getDoubleOr(DungeonEventHandler.RIFT_GUARDIAN_LOOT_MULTIPLIER_TAG, 1.0D));
        }
        if (!isAnimal && pesticideFrenzied) {
            lootMultiplier *= PesticideFrenzyHandler.LOOT_MULTIPLIER;
        }
        if (!isAnimal && treasurePlayer != null) {
            lootMultiplier *= AccessorySpecialEffectHandler.getDropRateMultiplier(treasurePlayer);
        }
        if (!isAnimal && treasurePlayer != null && treasureHunterLevel > 0) {
            lootMultiplier *= 1.0 + TreasureHunterSkill.getDropRateBonus(treasurePlayer, treasureHunterLevel);
            SkillUsageHelper.recordTrigger(treasurePlayer, TREASURE_HUNTER_SKILL_ID);
        }
        int monsterLevel = monsterAPI.get().getMonsterLevel(mob);
        int equipmentDropLevel = resolveEquipmentDropLevel(mob, monsterLevel, treasurePlayer);
        int equipmentDropRequiredCap = resolveEquipmentDropRequiredCap(mob, treasurePlayer);
        boolean playerParticipated = treasurePlayer != null || hasQualifiedPlayerDamage(mob);
        tryDropFiveDomainCore(event, mob, playerParticipated);
        
        // 動物只增加掉落數量，不掉落裝備
        if (isAnimal) {
            handleAnimalDrops(event, mob, lootMultiplier);
        } else if (hasQualifiedPlayerDamage(mob)) {
            // 處理現有掉落物 - 為所有裝備添加詞綴
            for (ItemEntity itemEntity : event.getDrops()) {
                ItemStack stack = itemEntity.getItem();
                if (isEquipment(stack)) {
                    Rarity equipRarity = rollEquipmentRarity(lootRarity, treasurePlayer, treasureHunterLevel);
                    applyDroppedEquipmentProgression(stack, equipmentDropLevel, lootRarity, equipmentDropRequiredCap);
                    equipmentAPI.get().generateRandomAffixes(stack, equipRarity);
                    EquipmentSetHelper.tryAssignRareSet(stack, equipRarity, RANDOM);
                    DroppedEquipmentBaseBonusHelper.applyBaseBonuses(stack);
                }
            }
            
            // 技能書掉落
            if (RANDOM.nextDouble() < SKILL_PAGE_BASE_CHANCE * lootMultiplier) {
                ItemStack skillPages = createRandomSkillPages(lootRarity, treasurePlayer, treasureHunterLevel);
                if (!skillPages.isEmpty()) addDrop(event, mob, skillPages);
            }
            
            // 額外隨機裝備掉落
            if (RANDOM.nextDouble() < EXTRA_EQUIPMENT_CHANCE * lootMultiplier) {
                ItemStack equipment = createRandomEquipment(lootRarity, equipmentDropLevel, treasurePlayer,
                        treasureHunterLevel, equipmentDropRequiredCap);
                if (!equipment.isEmpty()) addDrop(event, mob, equipment);
            }
            
            // 精煉石掉落
            ItemStack refineStone = createRandomRefineStone(lootRarity);
            if (!refineStone.isEmpty()) addDrop(event, mob, refineStone);

            if (!riftGuardian) {
                ItemStack blessingScroll = createRandomScrollDrop(lootRarity, ModItems.BLESSING_SCROLL.get());
                if (!blessingScroll.isEmpty()) addDrop(event, mob, blessingScroll);

                ItemStack protectionScroll = createRandomScrollDrop(lootRarity, ModItems.PROTECTION_SCROLL.get());
                if (!protectionScroll.isEmpty()) addDrop(event, mob, protectionScroll);
            }

            ItemStack utilityDrop = createRandomUtilityDrop(lootRarity, lootMultiplier);
            if (!utilityDrop.isEmpty()) addDrop(event, mob, utilityDrop);

            ItemStack alchemyFormula = createRandomAlchemyFormulaDrop(lootRarity, monsterLevel, dungeonMob, riftGuardian, lootMultiplier);
            if (!alchemyFormula.isEmpty()) addDrop(event, mob, alchemyFormula);

            if (!riftGuardian) {
                ItemStack potentialCube = createRandomPotentialCube(lootRarity);
                if (!potentialCube.isEmpty()) addDrop(event, mob, potentialCube);
            }

            ItemStack enhancementTicket = createRandomTicketDrop(lootRarity, riftGuardian, ModItems.ENHANCEMENT_TICKET.get());
            if (!enhancementTicket.isEmpty()) addDrop(event, mob, enhancementTicket);

            ItemStack supplyTicket = createRandomTicketDrop(lootRarity, riftGuardian, ModItems.SUPPLY_TICKET.get());
            if (!supplyTicket.isEmpty()) addDrop(event, mob, supplyTicket);

            ItemStack maiLottery = createRandomTicketDrop(lootRarity, riftGuardian, ModItems.MAI_LOTTERY.get());
            if (!maiLottery.isEmpty()) addDrop(event, mob, maiLottery);

            if (!riftGuardian) {
                if (dungeonMob) {
                    ItemStack accessoryFragment = createRandomAccessoryFragmentDrop(lootRarity, lootMultiplier);
                    if (!accessoryFragment.isEmpty()) addDrop(event, mob, accessoryFragment);
                }
                ItemStack accessoryBox = createRandomAccessoryBoxDrop(lootRarity, lootMultiplier);
                if (!accessoryBox.isEmpty()) addDrop(event, mob, accessoryBox);
            }
            
            // 稀有怪額外掉落
            if (lootRarity.ordinal() >= Rarity.RARE.ordinal()) {
                if (RANDOM.nextDouble() < 0.3 * lootMultiplier) {
                    ItemStack material = createRandomMaterial(lootRarity);
                    if (!material.isEmpty()) addDrop(event, mob, material);
                }
            }

            if (riftGuardian && dungeonMob) {
                addRiftGuardianBonusDrops(event, mob, lootRarity);
            }
        }

        // 副本戰利品重導向邏輯
        if (!isAnimal && playerParticipated) {
            ItemStack pesticide = createRandomPesticideDrop(lootMultiplier);
            if (!pesticide.isEmpty()) addDrop(event, mob, pesticide);

            ItemStack forgetScroll = createRandomForgetScrollDrop(lootRarity, lootMultiplier);
            if (!forgetScroll.isEmpty()) addDrop(event, mob, forgetScroll);

            ItemStack skillForgetScroll = createRandomSkillForgetScrollDrop(lootRarity, lootMultiplier);
            if (!skillForgetScroll.isEmpty()) addDrop(event, mob, skillForgetScroll);
        }

        if (!dungeonMob) {
            removeRiftFragmentDrops(event);
        }

        if (isAnimal) {
            removeRestrictedCreatureDrops(event);
        } else {
            AccessorySpecialEffectHandler.applyLootBonuses(event, mob, treasurePlayer);
        }
        if (!dungeonMob) {
            removeRiftFragmentDrops(event);
        }
        redirectDungeonDrops(event, mob);
    }

    private static void removeRiftFragmentDrops(LivingDropsEvent event) {
        event.getDrops().removeIf(itemEntity -> {
            ItemStack stack = itemEntity.getItem();
            return stack.is(ModItems.RIFT_WEAPON_FRAGMENT.get())
                    || stack.is(ModItems.RIFT_ACCESSORY_FRAGMENT.get());
        });
    }

    private static boolean redirectDungeonDrops(LivingDropsEvent event, LivingEntity entity) {
        if (entity instanceof Player
                || event.getDrops().isEmpty()
                || !(entity.level() instanceof ServerLevel level)
                || !ModDimensions.isDungeon(level)) {
            return false;
        }

        ServerPlayer owner = resolveDungeonLootOwner(event, entity, level);
        if (owner == null) {
            return false;
        }

        DungeonLootSavedData lootData = DungeonLootSavedData.get(level);
        if (lootData.isFull(owner.getUUID())) return false;
        for (ItemEntity itemEntity : event.getDrops()) {
            ItemStack stack = itemEntity.getItem();
            if (!stack.isEmpty()) {
                lootData.addLoot(owner.getUUID(), stack.copy());
            }
        }
        event.getDrops().clear();
        return true;
    }

    private static ServerPlayer resolveDungeonLootOwner(LivingDropsEvent event, LivingEntity entity, ServerLevel level) {
        if (event.getSource().getEntity() instanceof ServerPlayer sourcePlayer) {
            return sourcePlayer;
        }
        if (entity.getLastHurtByMob() instanceof ServerPlayer lastHurtByPlayer) {
            return lastHurtByPlayer;
        }
        if (entity.getKillCredit() instanceof ServerPlayer killCredit) {
            return killCredit;
        }

        DungeonSavedData.InstanceInfo entityInstance = DungeonManager.findInstanceAt(level, entity.blockPosition()).orElse(null);
        ServerPlayer nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (ServerPlayer player : level.players()) {
            if (entityInstance != null) {
                DungeonSavedData.InstanceInfo playerInstance = DungeonManager.findInstanceAt(level, player.blockPosition()).orElse(null);
                if (playerInstance == null || !playerInstance.uuid().equals(entityInstance.uuid())) {
                    continue;
                }
            }
            double distance = player.distanceToSqr(entity);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = player;
            }
        }
        return nearest;
    }

    private static void tryDropFiveDomainCore(LivingDropsEvent event, Mob mob, boolean playerParticipated) {
        if (!playerParticipated || !(mob instanceof Enemy)
                || ModDimensions.isRPGHub(mob.level())
                || ModDimensions.isNestSpace(mob.level())) {
            return;
        }
        if (RANDOM.nextDouble() >= FIVE_DOMAIN_CORE_CHANCE) {
            return;
        }
        FiveDomainCoreType type = FiveDomainCoreType.forMobLocation(mob);
        if (type != null) {
            addDrop(event, mob, type.stack());
        }
    }

    private static boolean isEquipment(ItemStack stack) {
        if (stack.is(ItemTags.SWORDS)) return true;
        if (stack.is(ItemTags.SPEARS)) return true;
        if (stack.is(ItemTags.AXES)) return true;
        if (stack.is(ItemTags.PICKAXES)) return true;
        if (stack.is(ItemTags.SHOVELS)) return true;
        if (stack.is(ItemTags.HOES)) return true;
        
        Item item = stack.getItem();
        return RpgArmorBridge.isHumanoidArmor(stack) || item instanceof BowItem || item instanceof CrossbowItem || item instanceof TridentItem || item instanceof ShieldItem;
    }
    
    private static void addDrop(LivingDropsEvent event, LivingEntity entity, ItemStack stack) {
        ItemEntity itemEntity = new ItemEntity(entity.level(), entity.getX(), entity.getY() + 0.5, entity.getZ(), stack);
        itemEntity.setDefaultPickUpDelay();
        event.getDrops().add(itemEntity);
    }
    
    private static ItemStack createRandomSkillPages(Rarity monsterRarity, Player player, int treasureHunterLevel) {
        List<SkillBookVariants.SkillBookEntry> candidates = skillBookDropCandidates(monsterRarity, player, 1);
        if (candidates.isEmpty()) {
            return ItemStack.EMPTY;
        }
        SkillBookVariants.SkillBookEntry selected = selectClassWeightedSkillBook(candidates, player);
        if (selected == null) {
            return ItemStack.EMPTY;
        }
        if (player != null && treasureHunterLevel > 0) {
            double upgradeChance = TreasureHunterSkill.getRarityBonus(player, treasureHunterLevel);
            if (RANDOM.nextDouble() < upgradeChance) {
                int selectedRarity = selected.rarity().ordinal();
                List<SkillBookVariants.SkillBookEntry> upgraded = skillBookDropCandidates(monsterRarity, player, 2).stream()
                        .filter(entry -> entry.rarity().ordinal() > selectedRarity
                                && canDropSkillBookFor(player, entry))
                        .toList();
                if (!upgraded.isEmpty()) {
                    selected = selectClassWeightedSkillBook(upgraded, player);
                }
            }
        }
        SkillPageType pageType = skillPageTypeFor(selected, player);
        int count = randomSkillPageCount(monsterRarity, selected.rarity(), player, treasureHunterLevel);
        return new ItemStack(pageType.item(), count);
    }

    private static SkillPageType skillPageTypeFor(SkillBookVariants.SkillBookEntry entry, Player player) {
        return skillForEntry(entry)
                .map(skill -> {
                    if (SkillClassRequirementHelper.isUniversal(skill)) {
                        return SkillPageType.COMMON;
                    }
                    return SkillPageType.fromWeaponRequirement(SkillWeaponRequirementHelper.requirementFor(skill));
                })
                .orElse(SkillPageType.COMMON);
    }

    private static int randomSkillPageCount(Rarity monsterRarity, Rarity selectedRarity, Player player, int treasureHunterLevel) {
        int count = switch (monsterRarity) {
            case COMMON, UNCOMMON -> 1;
            case RARE -> 1 + RANDOM.nextInt(2);
            case EPIC -> 2 + RANDOM.nextInt(2);
            case LEGENDARY -> 3 + RANDOM.nextInt(2);
        };
        if (selectedRarity.ordinal() >= Rarity.EPIC.ordinal() && RANDOM.nextDouble() < 0.35D) {
            count++;
        }
        if (player != null && treasureHunterLevel > 0
                && RANDOM.nextDouble() < TreasureHunterSkill.getRarityBonus(player, treasureHunterLevel)) {
            count++;
        }
        return Math.max(1, Math.min(6, count));
    }

    private static List<SkillBookVariants.SkillBookEntry> skillBookDropCandidates(Rarity monsterRarity, Player player, int rarityBonus) {
        int maxRarity = Math.min(Rarity.LEGENDARY.ordinal(), monsterRarity.ordinal() + rarityBonus);
        return SkillBookVariants.all().stream()
                .filter(entry -> entry.rarity().ordinal() <= maxRarity)
                .filter(entry -> canDropSkillBookFor(player, entry))
                .toList();
    }

    private static boolean canDropSkillBookFor(Player player, SkillBookVariants.SkillBookEntry entry) {
        return skillForEntry(entry)
                .map(skill -> {
                    if (player == null) {
                        return SkillClassRequirementHelper.isUniversal(skill);
                    }
                    PlayerClass currentClass = SkillClassRequirementHelper.currentClass(player);
                    if (currentClass == PlayerClass.NONE) {
                        return SkillClassRequirementHelper.isUniversal(skill);
                    }
                    return SkillClassRequirementHelper.canUse(currentClass, skill);
                })
                .orElse(false);
    }

    private static SkillBookVariants.SkillBookEntry selectClassWeightedSkillBook(List<SkillBookVariants.SkillBookEntry> candidates,
                                                                                 Player player) {
        if (candidates.isEmpty()) {
            return null;
        }
        if (player == null) {
            return pickRandom(candidates);
        }

        SkillPageType currentWeaponType = SkillPageType.fromCurrentWeapon(player);
        List<SkillBookVariants.SkillBookEntry> weaponSkills = currentWeaponType == SkillPageType.COMMON
                ? List.of()
                : candidates.stream()
                .filter(entry -> skillPageTypeFor(entry, player) == currentWeaponType)
                .toList();
        List<SkillBookVariants.SkillBookEntry> universalSkills = candidates.stream()
                .filter(LootHandler::isUniversalSkill)
                .toList();
        List<SkillBookVariants.SkillBookEntry> otherSkills = candidates.stream()
                .filter(entry -> skillPageTypeFor(entry, player) != currentWeaponType && !isUniversalSkill(entry))
                .toList();

        double roll = RANDOM.nextDouble();
        if (roll < 0.60D && !weaponSkills.isEmpty()) {
            return pickRandom(weaponSkills);
        }
        if (roll < 0.85D && !universalSkills.isEmpty()) {
            return pickRandom(universalSkills);
        }
        if (!otherSkills.isEmpty()) {
            return pickRandom(otherSkills);
        }
        if (!weaponSkills.isEmpty()) {
            return pickRandom(weaponSkills);
        }
        if (!universalSkills.isEmpty()) {
            return pickRandom(universalSkills);
        }
        return pickRandom(candidates);
    }

    private static boolean isUniversalSkill(SkillBookVariants.SkillBookEntry entry) {
        return skillForEntry(entry)
                .map(SkillClassRequirementHelper::isUniversal)
                .orElse(false);
    }

    private static java.util.Optional<Skill> skillForEntry(SkillBookVariants.SkillBookEntry entry) {
        return RPGSystemAPI.getSkillAPI().flatMap(api -> api.getSkill(entry.skillId()));
    }

    private static SkillBookVariants.SkillBookEntry pickRandom(List<SkillBookVariants.SkillBookEntry> candidates) {
        return candidates.get(RANDOM.nextInt(candidates.size()));
    }
    
    private static ItemStack createRandomEquipment(Rarity monsterRarity, int monsterLevel, Player player,
            int treasureHunterLevel, int maxRequiredGrowthLevel) {
        var equipmentAPI = RPGSystemAPI.getEquipmentAPI();
        if (equipmentAPI.isEmpty()) return ItemStack.EMPTY;

        int equipmentTier = calculateEquipmentTier(monsterLevel);
        PlayerClass requiredClass = equipmentTier >= EquipmentProgression.FIRST_JOB_TIER
                ? randomJobClassForTier(equipmentTier)
                : PlayerClass.NONE;
        ItemStack equipment = getRandomBaseEquipment(monsterRarity, monsterLevel, requiredClass);
        if (equipment.isEmpty()) return ItemStack.EMPTY;

        applyDroppedEquipmentProgression(equipment, monsterLevel, monsterRarity, maxRequiredGrowthLevel);
        Rarity equipRarity = rollEquipmentRarity(monsterRarity, player, treasureHunterLevel);
        equipmentAPI.get().generateRandomAffixes(equipment, equipRarity);
        EquipmentSetHelper.tryAssignRareSet(equipment, equipRarity, RANDOM);
        DroppedEquipmentBaseBonusHelper.applyBaseBonuses(equipment);
        return equipment;
    }

    private static Player resolveLootPlayer(LivingDropsEvent event, LivingEntity entity) {
        Player player = extractPlayer(event.getSource().getEntity());
        if (player != null) {
            return player;
        }
        player = extractPlayer(event.getSource().getDirectEntity());
        if (player != null) {
            return player;
        }
        return entity.getLastHurtByMob() instanceof Player lastHurtByPlayer ? lastHurtByPlayer : null;
    }

    private static Player extractPlayer(Entity entity) {
        if (entity instanceof Player player) {
            return player;
        }
        if (entity instanceof OwnableEntity ownable && ownable.getOwner() instanceof Player owner) {
            return owner;
        }
        if (entity instanceof Projectile projectile) {
            return extractPlayer(projectile.getOwner());
        }
        return null;
    }

    private static int resolveEquipmentDropLevel(Mob mob, int monsterLevel, Player player) {
        if (!ModDimensions.isNestSpace(mob.level()) || player == null) {
            return monsterLevel;
        }

        return Math.max(1, PlayerEffectiveLevel.totalGrowthLevel(player));
    }

    private static int resolveEquipmentDropRequiredCap(Mob mob, Player player) {
        if (!ModDimensions.isNestSpace(mob.level()) || player == null) {
            return 0;
        }

        return Math.max(1, PlayerEffectiveLevel.totalGrowthLevel(player));
    }
    
    private static ItemStack getRandomBaseEquipment(Rarity monsterRarity, int monsterLevel, PlayerClass requiredClass) {
        if (calculateEquipmentTier(monsterLevel) >= EquipmentProgression.FIRST_JOB_TIER) {
            return getRandomFirstJobBaseEquipment(monsterRarity, monsterLevel, requiredClass);
        }

        return getRandomNoviceBaseEquipment(monsterLevel);
    }

    private static ItemStack getRandomNoviceBaseEquipment(int monsterLevel) {
        List<ItemStack> equipments = new ArrayList<>();
        int localLevel = Math.max(1, Math.min(EquipmentProgression.LEVELS_PER_TIER, monsterLevel));

        if (localLevel <= 15) {
            addArmorSet(equipments, Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS);
            addWeaponSet(equipments, Items.WOODEN_SWORD, Items.WOODEN_AXE, Items.BOW);
            addWeaponSet(equipments, Items.STONE_SWORD, Items.STONE_AXE, Items.BOW);
        } else if (localLevel <= 30) {
            addArmorSet(equipments, Items.CHAINMAIL_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.CHAINMAIL_BOOTS);
            addWeaponSet(equipments, Items.STONE_SWORD, Items.STONE_AXE, Items.BOW);
            addWeaponSet(equipments, Items.STONE_SWORD, Items.STONE_AXE, Items.CROSSBOW);
        } else if (localLevel <= 45) {
            addArmorSet(equipments, Items.GOLDEN_HELMET, Items.GOLDEN_CHESTPLATE, Items.GOLDEN_LEGGINGS, Items.GOLDEN_BOOTS);
            addWeaponSet(equipments, Items.GOLDEN_SWORD, Items.GOLDEN_AXE, Items.BOW);
            addWeaponSet(equipments, Items.GOLDEN_SWORD, Items.GOLDEN_AXE, Items.CROSSBOW);
        } else if (localLevel <= 65) {
            addArmorSet(equipments, Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS);
            addWeaponSet(equipments, Items.IRON_SWORD, Items.IRON_AXE, Items.BOW);
            addWeaponSet(equipments, Items.IRON_SWORD, Items.IRON_AXE, Items.CROSSBOW);
        } else if (localLevel <= 85) {
            addArmorSet(equipments, Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS);
            addWeaponSet(equipments, Items.DIAMOND_SWORD, Items.DIAMOND_AXE, Items.TRIDENT);
            addWeaponSet(equipments, Items.DIAMOND_SWORD, Items.DIAMOND_AXE, Items.CROSSBOW);
        } else {
            addArmorSet(equipments, Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS);
            equipments.add(new ItemStack(Items.NETHERITE_SWORD));
            equipments.add(new ItemStack(Items.NETHERITE_AXE));
            equipments.add(new ItemStack(Items.TRIDENT));
            equipments.add(new ItemStack(Items.CROSSBOW));
        }

        addNoviceFirearms(equipments, localLevel);

        return equipments.isEmpty() ? ItemStack.EMPTY : equipments.get(RANDOM.nextInt(equipments.size())).copy();
    }

    private static void addNoviceFirearms(List<ItemStack> equipments, int localLevel) {
        if (localLevel >= 15) {
            equipments.add(new ItemStack(FirearmItems.SPIRIT_PISTOL.get()));
        }
        if (localLevel >= 30) {
            equipments.add(new ItemStack(FirearmItems.SPIRIT_REVOLVER.get()));
        }
        if (localLevel >= 45) {
            equipments.add(new ItemStack(FirearmItems.SPIRIT_RIFLE.get()));
        }
        if (localLevel >= 65) {
            equipments.add(new ItemStack(FirearmItems.SPIRIT_SMG.get()));
            equipments.add(new ItemStack(FirearmItems.SPIRIT_SHOTGUN.get()));
        }
        if (localLevel >= 85) {
            equipments.add(new ItemStack(FirearmItems.SPIRIT_SNIPER.get()));
        }
    }

    private static ItemStack getRandomFirstJobBaseEquipment(Rarity monsterRarity, int monsterLevel, PlayerClass requiredClass) {
        List<ItemStack> equipments = new ArrayList<>();
        int localLevel = EquipmentProgression.localLevel(monsterLevel);

        addFirstJobArmorSet(equipments, requiredClass, localLevel);
        addFirstJobWeapons(equipments, requiredClass, localLevel);

        return equipments.isEmpty() ? ItemStack.EMPTY : equipments.get(RANDOM.nextInt(equipments.size())).copy();
    }

    private static void addFirstJobArmorSet(List<ItemStack> equipments, PlayerClass requiredClass, int localLevel) {
        if (requiredClass == PlayerClass.NONE) {
            return;
        }
        for (ArmorType type : List.of(ArmorType.HELMET, ArmorType.CHESTPLATE,
                ArmorType.LEGGINGS, ArmorType.BOOTS)) {
            ItemStack armor = ModItems.createFirstJobArmor(requiredClass, localLevel, type);
            if (!armor.isEmpty()) {
                equipments.add(armor);
            }
        }
    }

    private static void addFirstJobWeapons(List<ItemStack> equipments, PlayerClass requiredClass, int localLevel) {
        switch (requiredClass) {
            case WARRIOR -> {
                if (localLevel <= 20) {
                    equipments.add(new ItemStack(Items.IRON_SWORD));
                    equipments.add(new ItemStack(Items.IRON_AXE));
                } else if (localLevel <= 40) {
                    equipments.add(new ItemStack(ModItems.RIFT_JUDICATOR.get()));
                    equipments.add(new ItemStack(Items.DIAMOND_AXE));
                } else if (localLevel <= 60) {
                    equipments.add(new ItemStack(ModItems.RIFT_JUDICATOR.get()));
                    equipments.add(new ItemStack(ModItems.VOID_FAULT_AXE.get()));
                } else if (localLevel <= 80) {
                    equipments.add(new ItemStack(ModItems.VOID_FAULT_AXE.get()));
                    equipments.add(new ItemStack(ModItems.ABYSS_ECHO_TRIDENT.get()));
                } else {
                    equipments.add(new ItemStack(ModItems.GATEBREAKER_MACE.get()));
                    equipments.add(new ItemStack(ModItems.RIFT_JUDICATOR.get()));
                }
            }
            case ASSASSIN -> {
                if (localLevel <= 20) {
                    equipments.add(new ItemStack(ModItems.SHADOWSTEP_DAGGER.get()));
                } else if (localLevel <= 40) {
                    equipments.add(new ItemStack(ModItems.VENOMFANG_DAGGER.get()));
                    equipments.add(new ItemStack(ModItems.SHADOWSTEP_DAGGER.get()));
                } else if (localLevel <= 60) {
                    equipments.add(new ItemStack(ModItems.BLOODTRACE_DUALBLADE.get()));
                    equipments.add(new ItemStack(ModItems.NIGHTCROW_DAGGER.get()));
                } else if (localLevel <= 80) {
                    equipments.add(new ItemStack(ModItems.SOULBREAKER_STILETTO.get()));
                    equipments.add(new ItemStack(ModItems.NIGHTCROW_DAGGER.get()));
                } else {
                    equipments.add(new ItemStack(ModItems.PHANTOM_FANG_DAGGER.get()));
                    equipments.add(new ItemStack(ModItems.SOULBREAKER_STILETTO.get()));
                }
            }
            case HUNTER -> {
                if (localLevel <= 20) {
                    equipments.add(new ItemStack(Items.BOW));
                    equipments.add(new ItemStack(Items.CROSSBOW));
                } else if (localLevel <= 40) {
                    equipments.add(new ItemStack(ModItems.STARFALL_HUNTER_BOW.get()));
                    equipments.add(new ItemStack(ModItems.RIFT_JUDGMENT_CROSSBOW.get()));
                } else if (localLevel <= 60) {
                    equipments.add(new ItemStack(ModItems.THUNDERFEATHER_BOW.get()));
                    equipments.add(new ItemStack(ModItems.FROSTMOON_STRING_BOW.get()));
                } else if (localLevel <= 80) {
                    equipments.add(new ItemStack(ModItems.BLOODTHORN_NIGHT_BOW.get()));
                    equipments.add(new ItemStack(ModItems.MIASMA_VINE_BOW.get()));
                } else {
                    equipments.add(new ItemStack(ModItems.VOID_DRAW_BOW.get()));
                    equipments.add(new ItemStack(ModItems.DAWNSTAR_PIERCER_BOW.get()));
                }
            }
            case SPIRIT_GUNNER -> {
                if (localLevel <= 20) {
                    equipments.add(new ItemStack(FirearmItems.SPIRIT_PISTOL.get()));
                    equipments.add(new ItemStack(FirearmItems.SPIRIT_REVOLVER.get()));
                } else if (localLevel <= 40) {
                    equipments.add(new ItemStack(FirearmItems.SPIRIT_RIFLE.get()));
                    equipments.add(new ItemStack(FirearmItems.SPIRIT_SMG.get()));
                    equipments.add(new ItemStack(FirearmItems.SPIRIT_SHOTGUN.get()));
                } else if (localLevel <= 60) {
                    equipments.add(new ItemStack(FirearmItems.SPIRIT_RIFLE.get()));
                    equipments.add(new ItemStack(FirearmItems.SPIRIT_SMG.get()));
                    equipments.add(new ItemStack(FirearmItems.SPIRIT_SNIPER.get()));
                    equipments.add(new ItemStack(FirearmItems.SPIRIT_SHOTGUN.get()));
                } else if (localLevel <= 80) {
                    equipments.add(new ItemStack(FirearmItems.SPIRIT_SNIPER.get()));
                    equipments.add(new ItemStack(FirearmItems.SPIRIT_GRENADE_LAUNCHER.get()));
                    equipments.add(new ItemStack(FirearmItems.SPIRIT_MACHINE_GUN.get()));
                } else {
                    equipments.add(new ItemStack(FirearmItems.SPIRIT_SNIPER.get()));
                    equipments.add(new ItemStack(FirearmItems.SPIRIT_GRENADE_LAUNCHER.get()));
                    equipments.add(new ItemStack(FirearmItems.SPIRIT_MACHINE_GUN.get()));
                    equipments.add(new ItemStack(FirearmItems.SPIRIT_RIFLE.get()));
                }
                equipments.add(new ItemStack(FirearmItems.SPIRIT_BULLET.get(), 32));
                if (localLevel >= 55) {
                    equipments.add(new ItemStack(FirearmItems.HIGH_PURITY_SPIRIT_BULLET.get(), 16));
                }
            }
            case MAGE -> {
                if (localLevel <= 20) {
                    equipments.add(new ItemStack(ModItems.APPRENTICE_STAFF.get()));
                } else if (localLevel <= 40) {
                    equipments.add(new ItemStack(ModItems.PYROCORE_STAFF.get()));
                    equipments.add(new ItemStack(ModItems.APPRENTICE_STAFF.get()));
                } else if (localLevel <= 60) {
                    equipments.add(new ItemStack(ModItems.THUNDERCALL_STAFF.get()));
                    equipments.add(new ItemStack(ModItems.FROSTSTAR_STAFF.get()));
                } else if (localLevel <= 80) {
                    equipments.add(new ItemStack(ModItems.TEMPEST_STAFF.get()));
                    equipments.add(new ItemStack(ModItems.FROSTSTAR_STAFF.get()));
                } else {
                    equipments.add(new ItemStack(ModItems.ASTRAL_STAFF.get()));
                    equipments.add(new ItemStack(ModItems.TEMPEST_STAFF.get()));
                }
            }
            default -> {
            }
        }
    }

    private static void addArmorSet(List<ItemStack> equipments, Item helmet, Item chestplate, Item leggings, Item boots) {
        equipments.add(new ItemStack(helmet));
        equipments.add(new ItemStack(chestplate));
        equipments.add(new ItemStack(leggings));
        equipments.add(new ItemStack(boots));
    }

    private static void addWeaponSet(List<ItemStack> equipments, Item sword, Item axe, Item ranged) {
        equipments.add(new ItemStack(sword));
        equipments.add(new ItemStack(axe));
        equipments.add(new ItemStack(ranged));
    }
    
    private static Rarity rollEquipmentRarity(Rarity monsterRarity, Player player, int treasureHunterLevel) {
        double roll = RANDOM.nextDouble() * 100;
        double bonus = monsterRarity.ordinal() * 8;
        if (player != null && treasureHunterLevel > 0) {
            bonus += TreasureHunterSkill.getRarityBonus(player, treasureHunterLevel) * 100.0;
        }
        if (roll < 50 - bonus) return Rarity.COMMON;
        if (roll < 80 - bonus) return Rarity.UNCOMMON;
        if (roll < 94 - bonus / 2) return Rarity.RARE;
        if (roll < 99) return Rarity.EPIC;
        return Rarity.LEGENDARY;
    }
    
    private static ItemStack createRandomMaterial(Rarity rarity) {
        return switch (rarity) {
            case RARE -> new ItemStack(Items.GOLD_INGOT, 1 + RANDOM.nextInt(3));
            case EPIC -> new ItemStack(Items.DIAMOND, 1 + RANDOM.nextInt(2));
            case LEGENDARY -> new ItemStack(Items.NETHERITE_SCRAP, 1);
            default -> ItemStack.EMPTY;
        };
    }
    
    private static ItemStack createRandomRefineStone(Rarity rarity) {
        double baseChance = RPGConfig.INSTANCE.refineStoneBaseChance.get();
        double lootMultiplier = rarity.getLootMultiplier();
        if (RANDOM.nextDouble() < baseChance * lootMultiplier) {
            Item stoneItem = switch (rarity) {
                case COMMON, UNCOMMON -> ModItems.REFINE_STONE_NORMAL.get();
                case RARE -> ModItems.REFINE_STONE_ADVANCED.get();
                case EPIC -> ModItems.REFINE_STONE_PREMIUM.get();
                case LEGENDARY -> ModItems.REFINE_STONE_LEGENDARY.get();
            };
            return new ItemStack(stoneItem);
        }
        return ItemStack.EMPTY;
    }

    private static ItemStack createRandomUtilityDrop(Rarity rarity, double lootMultiplier) {
        if (RANDOM.nextDouble() < SKILL_UPGRADE_POTION_BASE_CHANCE * lootMultiplier) {
            return new ItemStack(ModItems.SKILL_UPGRADE_POTION.get());
        }
        return ItemStack.EMPTY;
    }

    private static ItemStack createRandomAlchemyFormulaDrop(Rarity rarity, int monsterLevel,
                                                            boolean dungeonMob, boolean riftGuardian,
                                                            double lootMultiplier) {
        double multiplier = Math.min(2.5D, Math.max(1.0D, lootMultiplier));
        boolean highEligible = (dungeonMob || riftGuardian || monsterLevel >= 55)
                && rarity.ordinal() >= Rarity.RARE.ordinal();
        if (highEligible) {
            double highChance = HIGH_ALCHEMY_FORMULA_BASE_CHANCE * multiplier
                    * (riftGuardian ? 4.0D : dungeonMob ? 1.8D : 1.0D);
            if (RANDOM.nextDouble() < highChance) {
                return randomHighAlchemyFormula();
            }
        }

        boolean midEligible = monsterLevel >= 15 && rarity.ordinal() >= Rarity.UNCOMMON.ordinal();
        if (midEligible) {
            double midChance = MID_ALCHEMY_FORMULA_BASE_CHANCE * multiplier * (dungeonMob ? 1.35D : 1.0D);
            if (RANDOM.nextDouble() < midChance) {
                return randomMidAlchemyFormula();
            }
        }
        return ItemStack.EMPTY;
    }

    private static ItemStack randomMidAlchemyFormula() {
        Item item = switch (RANDOM.nextInt(6)) {
            case 0 -> ModItems.SPIRIT_GATHERING_PILL_FORMULA.get();
            case 1 -> ModItems.MIND_FOCUS_PILL_FORMULA.get();
            case 2 -> ModItems.BODY_TEMPERING_PILL_FORMULA.get();
            case 3 -> ModItems.GALE_PILL_FORMULA.get();
            case 4 -> ModItems.FIRE_WARD_PILL_FORMULA.get();
            default -> ModItems.WATER_WARD_PILL_FORMULA.get();
        };
        return new ItemStack(item);
    }

    private static ItemStack randomHighAlchemyFormula() {
        Item item = switch (RANDOM.nextInt(3)) {
            case 0 -> ModItems.BARRIER_BREAKING_PILL_FORMULA.get();
            case 1 -> ModItems.MERIDIAN_GUARD_PILL_FORMULA.get();
            default -> ModItems.MYSTIC_ORIGIN_PILL_FORMULA.get();
        };
        return new ItemStack(item);
    }

    private static ItemStack createRandomScrollDrop(Rarity rarity, Item item) {
        double chance = switch (rarity) {
            case RARE -> SCROLL_RARE_CHANCE;
            case EPIC -> SCROLL_EPIC_CHANCE;
            case LEGENDARY -> SCROLL_LEGENDARY_CHANCE;
            default -> 0.0;
        };
        return chance > 0.0 && RANDOM.nextDouble() < chance ? new ItemStack(item) : ItemStack.EMPTY;
    }

    private static ItemStack createRandomPesticideDrop(double lootMultiplier) {
        double multiplier = Math.min(2.0, Math.max(1.0, lootMultiplier));
        return RANDOM.nextDouble() < PESTICIDE_BASE_CHANCE * multiplier
                ? new ItemStack(ModItems.PESTICIDE.get())
                : ItemStack.EMPTY;
    }

    private static ItemStack createRandomForgetScrollDrop(Rarity rarity, double lootMultiplier) {
        return createRandomForgetScrollDrop(rarity, lootMultiplier, ModItems.FORGET_SCROLL.get());
    }

    private static ItemStack createRandomSkillForgetScrollDrop(Rarity rarity, double lootMultiplier) {
        return createRandomForgetScrollDrop(rarity, lootMultiplier, ModItems.SKILL_FORGET_SCROLL.get());
    }

    private static ItemStack createRandomForgetScrollDrop(Rarity rarity, double lootMultiplier, Item item) {
        if (rarity.ordinal() < Rarity.RARE.ordinal()) {
            return ItemStack.EMPTY;
        }

        double baseChance = switch (rarity) {
            case RARE -> FORGET_SCROLL_RARE_CHANCE;
            case EPIC -> FORGET_SCROLL_EPIC_CHANCE;
            case LEGENDARY -> FORGET_SCROLL_LEGENDARY_CHANCE;
            default -> 0.0;
        };
        double multiplier = Math.min(2.0, Math.max(1.0, lootMultiplier));
        return RANDOM.nextDouble() < baseChance * multiplier
                ? new ItemStack(item)
                : ItemStack.EMPTY;
    }

    private static ItemStack createRandomPotentialCube(Rarity rarity) {
        if (rarity.ordinal() < Rarity.RARE.ordinal()) {
            return ItemStack.EMPTY;
        }

        double chance = switch (rarity) {
            case RARE -> POTENTIAL_CUBE_RARE_CHANCE;
            case EPIC -> POTENTIAL_CUBE_EPIC_CHANCE;
            case LEGENDARY -> POTENTIAL_CUBE_LEGENDARY_CHANCE;
            default -> 0.0;
        };

        if (RANDOM.nextDouble() >= chance) {
            return ItemStack.EMPTY;
        }

        return createPotentialCubeByRarity(rarity);
    }

    private static ItemStack createRandomGuardianPotentialCube(Rarity rarity) {
        if (RANDOM.nextDouble() >= POTENTIAL_CUBE_GUARDIAN_CHANCE) {
            return ItemStack.EMPTY;
        }
        return createPotentialCubeByRarity(rarity.ordinal() >= Rarity.LEGENDARY.ordinal() ? Rarity.LEGENDARY : rarity);
    }

    private static ItemStack createPotentialCubeByRarity(Rarity rarity) {
        Item item = switch (rarity) {
            case RARE -> ModItems.POTENTIAL_CUBE_BASIC.get();
            case EPIC -> RANDOM.nextDouble() < 0.75
                    ? ModItems.POTENTIAL_CUBE_BASIC.get()
                    : ModItems.POTENTIAL_CUBE_ADVANCED.get();
            case LEGENDARY -> {
                double roll = RANDOM.nextDouble();
                if (roll < 0.60) {
                    yield ModItems.POTENTIAL_CUBE_BASIC.get();
                }
                if (roll < 0.90) {
                    yield ModItems.POTENTIAL_CUBE_ADVANCED.get();
                }
                yield ModItems.POTENTIAL_CUBE_RADIANT.get();
            }
            default -> ModItems.POTENTIAL_CUBE_BASIC.get();
        };
        return new ItemStack(item);
    }

    private static ItemStack createRandomTicketDrop(Rarity rarity, boolean riftGuardian, Item item) {
        if (item == ModItems.MAI_LOTTERY.get()) {
            return createRandomMaiLotteryDrop(rarity, riftGuardian);
        }
        double chance = riftGuardian ? ENHANCEMENT_TICKET_GUARDIAN_CHANCE : switch (rarity) {
            case COMMON -> ENHANCEMENT_TICKET_COMMON_CHANCE;
            case UNCOMMON -> ENHANCEMENT_TICKET_UNCOMMON_CHANCE;
            case RARE -> ENHANCEMENT_TICKET_RARE_CHANCE;
            case EPIC -> ENHANCEMENT_TICKET_EPIC_CHANCE;
            case LEGENDARY -> ENHANCEMENT_TICKET_LEGENDARY_CHANCE;
        };
        return RANDOM.nextDouble() < chance
                ? new ItemStack(item, rollTicketCount(rarity, riftGuardian))
                : ItemStack.EMPTY;
    }

    private static ItemStack createRandomMaiLotteryDrop(Rarity rarity, boolean riftGuardian) {
        double chance = riftGuardian ? MAI_LOTTERY_GUARDIAN_CHANCE : switch (rarity) {
            case COMMON -> MAI_LOTTERY_COMMON_CHANCE;
            case UNCOMMON -> MAI_LOTTERY_UNCOMMON_CHANCE;
            case RARE -> MAI_LOTTERY_RARE_CHANCE;
            case EPIC -> MAI_LOTTERY_EPIC_CHANCE;
            case LEGENDARY -> MAI_LOTTERY_LEGENDARY_CHANCE;
        };
        return RANDOM.nextDouble() < chance
                ? new ItemStack(ModItems.MAI_LOTTERY.get(), rollMaiLotteryCount(rarity, riftGuardian))
                : ItemStack.EMPTY;
    }

    private static int rollMaiLotteryCount(Rarity rarity, boolean riftGuardian) {
        if (riftGuardian) {
            return RANDOM.nextDouble() < 0.20D ? 2 : 1;
        }
        return rarity == Rarity.LEGENDARY && RANDOM.nextDouble() < 0.10D ? 2 : 1;
    }

    private static int rollTicketCount(Rarity rarity, boolean riftGuardian) {
        if (riftGuardian) {
            return 2 + RANDOM.nextInt(4);
        }
        return switch (rarity) {
            case EPIC -> 1 + RANDOM.nextInt(3);
            case LEGENDARY -> 1 + RANDOM.nextInt(5);
            default -> 1;
        };
    }

    private static void addRiftGuardianBonusDrops(LivingDropsEvent event, Mob mob, Rarity rarity) {
        addDrop(event, mob, createRiftWeaponFragment(1 + RANDOM.nextInt(3)));
        addDrop(event, mob, new ItemStack(ModItems.RIFT_ACCESSORY_FRAGMENT.get(), 8 + RANDOM.nextInt(8)));

        ItemStack guardianWeapon = createRandomRiftGuardianWeaponDrop(mob);
        if (!guardianWeapon.isEmpty()) {
            addDrop(event, mob, guardianWeapon);
        }

        ItemStack bowBox = createRandomRiftHunterBowBoxDrop(mob);
        if (!bowBox.isEmpty()) {
            addDrop(event, mob, bowBox);
        }

        if (RANDOM.nextDouble() < RIFT_GUARDIAN_ACCESSORY_BOX_CHANCE) {
            addDrop(event, mob, new ItemStack(ModItems.RIFT_UNIDENTIFIED_ACCESSORY_BOX.get()));
        }

        if (RANDOM.nextDouble() < RIFT_GUARDIAN_ACCESSORY_DIRECT_CHANCE) {
            ItemStack accessory = RiftAccessoryBoxItem.createRandomAccessory(RiftAccessoryBoxItem.BoxType.UNIDENTIFIED, RANDOM);
            if (!accessory.isEmpty()) {
                addDrop(event, mob, accessory);
            }
        }

        int refineCount = switch (rarity) {
            case COMMON, UNCOMMON -> 1;
            case RARE -> 2;
            case EPIC -> 3;
            case LEGENDARY -> 4;
        };
        Item refineItem = switch (rarity) {
            case COMMON, UNCOMMON -> ModItems.REFINE_STONE_ADVANCED.get();
            case RARE -> ModItems.REFINE_STONE_PREMIUM.get();
            case EPIC, LEGENDARY -> ModItems.REFINE_STONE_LEGENDARY.get();
        };
        addDrop(event, mob, new ItemStack(refineItem, refineCount));

        ItemStack material = createRandomMaterial(rarity.ordinal() >= Rarity.RARE.ordinal() ? rarity : Rarity.RARE);
        if (!material.isEmpty()) {
            addDrop(event, mob, material);
        }

        if (rarity.ordinal() >= Rarity.RARE.ordinal()) {
            ItemStack cube = createRandomGuardianPotentialCube(rarity);
            if (!cube.isEmpty()) {
                addDrop(event, mob, cube);
            }
        }

        if (rarity == Rarity.LEGENDARY) {
            if (RANDOM.nextDouble() < RIFT_GUARDIAN_SCROLL_CHANCE) {
                addDrop(event, mob, new ItemStack(ModItems.BLESSING_SCROLL.get()));
            }
            if (RANDOM.nextDouble() < RIFT_GUARDIAN_SCROLL_CHANCE) {
                addDrop(event, mob, new ItemStack(ModItems.PROTECTION_SCROLL.get()));
            }
            if (RANDOM.nextDouble() < 0.18) {
                addDrop(event, mob, new ItemStack(ModItems.SKILL_UPGRADE_POTION.get()));
            }
        } else if (rarity == Rarity.EPIC && RANDOM.nextDouble() < 0.08) {
            addDrop(event, mob, new ItemStack(ModItems.SKILL_UPGRADE_POTION.get()));
        }
    }

    private static ItemStack createRiftWeaponFragment(int count) {
        return new ItemStack(ModItems.RIFT_WEAPON_FRAGMENT.get(), count);
    }

    private static ItemStack createRandomRiftGuardianWeaponDrop(Mob guardian) {
        int guardianLevel = RiftGuardianCombatRules.getGuardianLevel(guardian);
        double chance = guardianLevel >= 300
                ? RIFT_GUARDIAN_WEAPON_300_CHANCE
                : guardianLevel >= 250
                    ? RIFT_GUARDIAN_WEAPON_250_CHANCE
                    : RIFT_GUARDIAN_WEAPON_BASE_CHANCE;
        return RANDOM.nextDouble() < chance
                ? RiftGuardianWeaponHelper.createRandomWeapon(RANDOM, guardianLevel)
                : ItemStack.EMPTY;
    }

    private static ItemStack createRandomRiftHunterBowBoxDrop(Mob guardian) {
        int guardianLevel = RiftGuardianCombatRules.getGuardianLevel(guardian);
        double chance = guardianLevel >= 300
                ? RIFT_HUNTER_BOW_BOX_300_CHANCE
                : guardianLevel >= 250
                    ? RIFT_HUNTER_BOW_BOX_250_CHANCE
                    : RIFT_HUNTER_BOW_BOX_BASE_CHANCE;
        return RANDOM.nextDouble() < chance
                ? RiftHunterBowHelper.createBowBox(guardianLevel)
                : ItemStack.EMPTY;
    }

    private static ItemStack createRandomAccessoryFragmentDrop(Rarity rarity, double lootMultiplier) {
        double chance = switch (rarity) {
            case UNCOMMON -> ACCESSORY_FRAGMENT_UNCOMMON_CHANCE;
            case RARE -> ACCESSORY_FRAGMENT_RARE_CHANCE;
            case EPIC -> ACCESSORY_FRAGMENT_EPIC_CHANCE;
            case LEGENDARY -> ACCESSORY_FRAGMENT_LEGENDARY_CHANCE;
            default -> 0.0;
        };
        if (chance <= 0.0 || RANDOM.nextDouble() >= chance * boundedLootMultiplier(lootMultiplier)) {
            return ItemStack.EMPTY;
        }
        int count = switch (rarity) {
            case EPIC -> 1 + RANDOM.nextInt(2);
            case LEGENDARY -> 2 + RANDOM.nextInt(3);
            default -> 1;
        };
        return new ItemStack(ModItems.RIFT_ACCESSORY_FRAGMENT.get(), count);
    }

    private static ItemStack createRandomAccessoryBoxDrop(Rarity rarity, double lootMultiplier) {
        double chance = switch (rarity) {
            case RARE -> ACCESSORY_BOX_RARE_CHANCE;
            case EPIC -> ACCESSORY_BOX_EPIC_CHANCE;
            case LEGENDARY -> ACCESSORY_BOX_LEGENDARY_CHANCE;
            default -> 0.0;
        };
        return chance > 0.0 && RANDOM.nextDouble() < chance * boundedLootMultiplier(lootMultiplier)
                ? new ItemStack(ModItems.RIFT_UNIDENTIFIED_ACCESSORY_BOX.get())
                : ItemStack.EMPTY;
    }

    private static double boundedLootMultiplier(double lootMultiplier) {
        return Math.min(2.0, Math.max(1.0, lootMultiplier));
    }
    
    private static boolean isPassiveAnimal(Mob mob) {
        return MobRpgEligibility.isPassiveNonRetaliating(mob);
    }
    
    private static void handleAnimalDrops(LivingDropsEvent event, Mob mob, double multiplier) {
        if (event.getDrops().isEmpty()) {
            return;
        }

        double bonusChance = Math.min(0.35, 0.12 * boundedLootMultiplier(multiplier));
        if (RANDOM.nextDouble() >= bonusChance) {
            return;
        }

        List<ItemEntity> originalDrops = new ArrayList<>(event.getDrops());
        for (ItemEntity itemEntity : originalDrops) {
            ItemStack stack = itemEntity.getItem().copy();
            if (stack.isEmpty() || isRestrictedCreatureDrop(stack)) {
                continue;
            }
            stack.setCount(Math.min(1, stack.getMaxStackSize()));
            addDrop(event, mob, stack);
        }
    }

    private static void removeRestrictedCreatureDrops(LivingDropsEvent event) {
        event.getDrops().removeIf(itemEntity -> isRestrictedCreatureDrop(itemEntity.getItem()));
    }

    private static boolean isRestrictedCreatureDrop(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (RpgItemDataBridge.getOrDefault(stack, ModDataComponents.IS_RPG_EQUIPMENT, false)
                || RpgItemDataBridge.has(stack, ModDataComponents.EQUIPMENT_LEVEL)
                || RpgItemDataBridge.has(stack, ModDataComponents.RIFT_GUARDIAN_WEAPON_ID)) {
            return true;
        }
        return YiCheDeRPG.MOD_ID.equals(RpgRegistryBridge.itemId(stack.getItem()).getNamespace());
    }

    private static void applyDroppedEquipmentProgression(ItemStack stack, int monsterLevel, Rarity monsterRarity) {
        applyDroppedEquipmentProgression(stack, monsterLevel, monsterRarity, 0);
    }

    private static void applyDroppedEquipmentProgression(ItemStack stack, int monsterLevel, Rarity monsterRarity,
            int maxRequiredGrowthLevel) {
        int tier = calculateEquipmentTier(monsterLevel);
        int equipLevel = calculateEquipmentLocalLevel(monsterLevel, monsterRarity);
        if (maxRequiredGrowthLevel > 0) {
            int requiredGrowthLevel = EquipmentProgression.tierBaseGrowthLevel(tier) + equipLevel;
            if (requiredGrowthLevel > maxRequiredGrowthLevel) {
                int cappedGrowthLevel = Math.max(1, maxRequiredGrowthLevel);
                tier = calculateEquipmentTier(cappedGrowthLevel);
                equipLevel = EquipmentProgression.localLevel(cappedGrowthLevel);
            }
        }
        EquipmentLevelHelper.setLevel(stack, equipLevel);
        EquipmentProgression.setTier(stack, tier);
    }

    private static int calculateEquipmentTier(int monsterLevel) {
        return Math.min(
                EquipmentProgression.MAX_JOB_TIER,
                EquipmentProgression.tierForTotalLevel(monsterLevel)
        );
    }

    private static int calculateEquipmentLocalLevel(int monsterLevel, Rarity monsterRarity) {
        int rarityBonus = Math.max(1, RPGConfig.INSTANCE.equipLevelPerRarity.get()) * monsterRarity.ordinal();
        int localLevel = EquipmentProgression.localLevel(monsterLevel);
        int maxLocal = EquipmentProgression.LEVELS_PER_TIER;
        return EquipmentLevelHelper.clampLevel(Math.min(maxLocal, Math.max(1, localLevel + rarityBonus)));
    }

    private static PlayerClass randomFirstJobClass() {
        return switch (RANDOM.nextInt(5)) {
            case 0 -> PlayerClass.WARRIOR;
            case 1 -> PlayerClass.ASSASSIN;
            case 2 -> PlayerClass.HUNTER;
            case 3 -> PlayerClass.SPIRIT_GUNNER;
            default -> PlayerClass.MAGE;
        };
    }

    private static PlayerClass randomJobClassForTier(int tier) {
        PlayerClass base = randomFirstJobClass();
        if (tier >= EquipmentProgression.THIRD_JOB_TIER) {
            return base.thirdJobClass();
        }
        if (tier >= EquipmentProgression.SECOND_JOB_TIER) {
            return base.secondJobClass();
        }
        return base;
    }

    private static boolean hasQualifiedPlayerDamage(Mob mob) {
        double recorded = mob.getPersistentData().getDoubleOr(MonsterAPIImpl.PLAYER_DAMAGE_TAG, 0.0D);
        double maxHealth = mob.getMaxHealth();
        return recorded >= maxHealth * PLAYER_DAMAGE_RATIO;
    }

    private static int getEquippedSkillLevel(Player player, String skillId) {
        if (player == null) {
            return 0;
        }
        var skillAPI = RPGSystemAPI.getSkillAPI();
        if (skillAPI.isEmpty() || !skillAPI.get().getEquippedPassiveSkills(player).contains(skillId)) {
            return 0;
        }
        return skillAPI.get().getSkillLevel(player, skillId);
    }
}
