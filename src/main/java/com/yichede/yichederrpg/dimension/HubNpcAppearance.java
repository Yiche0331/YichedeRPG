package com.yichede.yichederrpg.dimension;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.npc.villager.VillagerType;

/** One appearance table for initial hub generation and NPC respawning. */
public final class HubNpcAppearance {
    private HubNpcAppearance() {
    }

    public static void apply(Villager villager, String type) {
        villager.setVillagerData(villager.getVillagerData()
                .withType(villager.registryAccess(), villagerTypeFor(type))
                .withProfession(villager.registryAccess(), professionFor(type))
                .withLevel(5));
    }

    private static ResourceKey<VillagerType> villagerTypeFor(String type) {
        return switch (type) {
            case "nether_teleporter" -> VillagerType.SWAMP;
            case "party_manager" -> VillagerType.SAVANNA;
            case "spirit_main_guide" -> VillagerType.PLAINS;
            case "supply_manager" -> VillagerType.SAVANNA;
            case "forge_master", "dismantle_master" -> VillagerType.TAIGA;
            case "skill_instructor" -> VillagerType.PLAINS;
            default -> VillagerType.PLAINS;
        };
    }

    private static ResourceKey<VillagerProfession> professionFor(String type) {
        return switch (type) {
            case "quest_master" -> VillagerProfession.LIBRARIAN;
            case "dismantle_master" -> VillagerProfession.LEATHERWORKER;
            case "forge_master" -> VillagerProfession.ARMORER;
            case "nether_teleporter" -> VillagerProfession.CLERIC;
            case "party_manager" -> VillagerProfession.CARTOGRAPHER;
            case "spirit_main_guide" -> VillagerProfession.CARTOGRAPHER;
            case "supply_manager" -> VillagerProfession.TOOLSMITH;
            case "skill_instructor" -> VillagerProfession.LIBRARIAN;
            default -> VillagerProfession.NONE;
        };
    }
}
