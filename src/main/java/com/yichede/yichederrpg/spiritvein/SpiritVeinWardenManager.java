package com.yichede.yichederrpg.spiritvein;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.npc.villager.VillagerType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

public final class SpiritVeinWardenManager {
    public static final String NPC_TYPE = "spirit_vein_warden";
    public static final String VEIN_ID_TAG = "yichederrpg:spirit_vein_id";
    private static final String NPC_TYPE_TAG = "yichederrpg:npc_type";
    private static final int SEARCH_RADIUS = 28;

    private SpiritVeinWardenManager() {
    }

    public static void ensureWarden(ServerLevel level, SpiritVein vein) {
        if (findExistingWarden(level, vein)) {
            return;
        }

        BlockPos spawnPos = findSpawnPos(level, vein.center());
        Villager villager = EntityTypes.VILLAGER.create(level, EntitySpawnReason.EVENT);
        if (villager == null) {
            return;
        }

        villager.setPos(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D);
        villager.setYRot(180.0F);
        villager.setYBodyRot(180.0F);
        villager.setYHeadRot(180.0F);
        villager.setCustomName(Component.literal("靈脈守望者").withStyle(ChatFormatting.AQUA));
        villager.setCustomNameVisible(true);
        villager.setPermanentlyInvulnerable(true);
        villager.setSilent(true);
        villager.setNoAi(true);
        villager.setPersistenceRequired();
        villager.setVillagerData(villager.getVillagerData()
                .withType(level.registryAccess(), VillagerType.PLAINS)
                .withProfession(level.registryAccess(), VillagerProfession.CARTOGRAPHER)
                .withLevel(5));
        villager.getPersistentData().putString(NPC_TYPE_TAG, NPC_TYPE);
        villager.getPersistentData().putString(VEIN_ID_TAG, vein.id());
        villager.getPersistentData().putInt("yichederrpg:rarity", 4);
        villager.getPersistentData().putInt("yichederrpg:level", 999);

        var health = villager.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            health.setBaseValue(9999.0D);
            villager.setHealth(9999.0F);
        }

        level.addFreshEntity(villager);
    }

    private static boolean findExistingWarden(ServerLevel level, SpiritVein vein) {
        AABB area = new AABB(vein.center()).inflate(SEARCH_RADIUS, 16.0D, SEARCH_RADIUS);
        return !level.getEntitiesOfClass(Villager.class, area, villager ->
                NPC_TYPE.equals(villager.getPersistentData().getStringOr(NPC_TYPE_TAG, ""))
                        && vein.id().equals(villager.getPersistentData().getStringOr(VEIN_ID_TAG, ""))).isEmpty();
    }

    private static BlockPos findSpawnPos(ServerLevel level, BlockPos center) {
        for (int radius = 4; radius <= 18; radius += 2) {
            for (int dx = -radius; dx <= radius; dx += 2) {
                for (int dz = -radius; dz <= radius; dz += 2) {
                    if (Math.abs(dx) != radius && Math.abs(dz) != radius) {
                        continue;
                    }
                    BlockPos candidate = surfaceAt(level, center.getX() + dx, center.getZ() + dz);
                    if (isValidSpawnPos(level, candidate)) {
                        return candidate;
                    }
                }
            }
        }
        return surfaceAt(level, center.getX() + 2, center.getZ() + 2);
    }

    private static BlockPos surfaceAt(ServerLevel level, int x, int z) {
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        return new BlockPos(x, y, z);
    }

    private static boolean isValidSpawnPos(ServerLevel level, BlockPos pos) {
        BlockState ground = level.getBlockState(pos.below());
        return !ground.isAir()
                && !ground.is(BlockTags.LEAVES)
                && level.getBlockState(pos).isAir()
                && level.getBlockState(pos.above()).isAir();
    }
}
