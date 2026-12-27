package com.yichede.yichederrpg.hubraid;

import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.entity.HubRaidGuardEntity;
import com.yichede.yichederrpg.experience.ExperienceBalance;
import com.yichede.yichederrpg.network.packet.OpenHubGuardRecruitmentScreenPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.skill.SkillWeaponRequirementHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.function.Predicate;

public final class HubRaidGuardRecruitmentManager {
    private static final int IRON_PER_GUARD = 16;
    private static final int BREAD_PER_GUARD = 12;
    private static final int POWDER_PER_GUARD = 16;
    private static final int XP_PER_GUARD = 180;

    private HubRaidGuardRecruitmentManager() {
    }

    public static void openScreen(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        if (server != null) {
            RpgNetworkBridge.sendToPlayer(player, OpenHubGuardRecruitmentScreenPacket.from(snapshot(player, server)));
        }
    }

    public static void submitFromPlayer(ServerPlayer player, int requestedRoleId) {
        MinecraftServer server = player.level().getServer();
        if (server == null) {
            return;
        }
        if (!isNearQuestManager(player)) {
            player.sendSystemMessage(Component.literal("\u8acb\u9760\u8fd1\u4efb\u52d9\u7ba1\u7406\u54e1\u5f8c\u518d\u7e73\u4ea4\u62db\u52df\u6750\u6599\u3002")
                    .withStyle(ChatFormatting.GRAY));
            return;
        }
        HubRaidSavedData data = HubRaidSavedData.get(server);
        int pending = data.pendingGuardRecruitmentTotal();
        if (pending <= 0) {
            player.sendSystemMessage(Component.literal("\u76ee\u524d\u5b88\u885b\u968a\u7de8\u5236\u5b8c\u6574\uff0c\u6c92\u6709\u9700\u8981\u62db\u52df\u7684\u7a7a\u7f3a\u3002")
                    .withStyle(ChatFormatting.GRAY));
            return;
        }

        HubRaidGuardEntity.Role role = HubRaidGuardEntity.Role.byId(requestedRoleId);
        if (!data.hasPendingGuardRecruitment(role)) {
            player.sendSystemMessage(Component.literal("\u8a72\u5b88\u885b\u8077\u4f4d\u5df2\u7121\u7a7a\u7f3a\uff0c\u8acb\u91cd\u65b0\u78ba\u8a8d\u62db\u52df\u59d4\u8a17\u3002")
                    .withStyle(ChatFormatting.YELLOW));
            openScreen(player);
            return;
        }
        if (!hasBaseMaterials(player) || findRoleWeapon(player, role) < 0) {
            sendRequirement(player, role);
            openScreen(player);
            return;
        }

        consumeBaseMaterials(player);
        consumeFirstMatching(player, weaponMatcher(role));
        data.consumePendingGuardRecruitment(role);
        data.setDirty();
        int granted = ExperienceBalance.grantExperienceAndGetActual(player,
                ExperienceBalance.capToPlayerLevelLimit(XP_PER_GUARD, player));
        player.sendSystemMessage(Component.literal("\u5df2\u5b8c\u6210\u62db\u52df\uff1a" + role.displayName()
                + "\uff0c\u7372\u5f97 " + granted
                + " \u9ede\u7d93\u9a57\u3002\u5269\u9918\u7a7a\u7f3a\uff1a" + data.pendingGuardRecruitments)
                .withStyle(ChatFormatting.AQUA));

        ServerLevel hub = server.getLevel(ModDimensions.RPG_HUB_LEVEL);
        if (hub != null) {
            hub.playSound(null, player.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 0.8F, 1.1F);
        }
        openScreen(player);
    }

    public static OpenHubGuardRecruitmentScreenPacket.Snapshot snapshot(ServerPlayer player, MinecraftServer server) {
        HubRaidSavedData data = HubRaidSavedData.get(server);
        HubRaidGuardEntity.Role role = nextPendingRole(data);
        if (role == null) {
            return new OpenHubGuardRecruitmentScreenPacket.Snapshot(
                    false, -1, "", 0, 0,
                    count(player, Items.IRON_INGOT), IRON_PER_GUARD,
                    count(player, Items.BREAD), BREAD_PER_GUARD,
                    count(player, ModItems.SPIRIT_STONE_POWDER.get()), POWDER_PER_GUARD,
                    0, "", XP_PER_GUARD, false, ""
            );
        }

        int weaponOwned = countMatching(player, weaponMatcher(role));
        return new OpenHubGuardRecruitmentScreenPacket.Snapshot(
                true,
                role.id(),
                role.displayName(),
                data.pendingGuardRecruitmentFor(role),
                data.pendingGuardRecruitmentTotal(),
                count(player, Items.IRON_INGOT),
                IRON_PER_GUARD,
                count(player, Items.BREAD),
                BREAD_PER_GUARD,
                count(player, ModItems.SPIRIT_STONE_POWDER.get()),
                POWDER_PER_GUARD,
                weaponOwned,
                weaponRequirementLabel(role),
                XP_PER_GUARD,
                hasBaseMaterials(player) && weaponOwned > 0,
                pendingSummary(data)
        );
    }

    private static HubRaidGuardEntity.Role nextPendingRole(HubRaidSavedData data) {
        for (HubRaidGuardEntity.Role role : HubRaidGuardEntity.Role.values()) {
            if (data.pendingGuardRecruitmentFor(role) > 0) {
                return role;
            }
        }
        return null;
    }

    private static void sendRequirement(ServerPlayer player, HubRaidGuardEntity.Role role) {
        if (role == null) {
            return;
        }
        player.sendSystemMessage(Component.literal("\u62db\u52df " + role.displayName()
                + " \u9700\u8981\uff1a\u9435\u9320 x" + IRON_PER_GUARD
                + "\u3001\u9eb5\u5305 x" + BREAD_PER_GUARD
                + "\u3001\u9748\u77f3\u7c89 x" + POWDER_PER_GUARD
                + "\u3001" + weaponRequirementLabel(role) + "\u3002").withStyle(ChatFormatting.YELLOW));
    }

    private static boolean hasBaseMaterials(ServerPlayer player) {
        return count(player, Items.IRON_INGOT) >= IRON_PER_GUARD
                && count(player, Items.BREAD) >= BREAD_PER_GUARD
                && count(player, ModItems.SPIRIT_STONE_POWDER.get()) >= POWDER_PER_GUARD;
    }

    private static void consumeBaseMaterials(ServerPlayer player) {
        consume(player, Items.IRON_INGOT, IRON_PER_GUARD);
        consume(player, Items.BREAD, BREAD_PER_GUARD);
        consume(player, ModItems.SPIRIT_STONE_POWDER.get(), POWDER_PER_GUARD);
    }

    private static int findRoleWeapon(ServerPlayer player, HubRaidGuardEntity.Role role) {
        return findMatching(player, weaponMatcher(role));
    }

    private static Predicate<ItemStack> weaponMatcher(HubRaidGuardEntity.Role role) {
        return switch (role) {
            case MAGE -> SkillWeaponRequirementHelper::isStaff;
            case GUNNER -> SkillWeaponRequirementHelper::isFirearm;
            case ARCHER -> SkillWeaponRequirementHelper::isRangedWeapon;
            case WARRIOR -> stack -> SkillWeaponRequirementHelper.isMeleeWeapon(stack)
                    && !SkillWeaponRequirementHelper.isDagger(stack);
            case ASSASSIN -> SkillWeaponRequirementHelper::isDagger;
        };
    }

    private static String weaponRequirementLabel(HubRaidGuardEntity.Role role) {
        return switch (role) {
            case MAGE -> "\u4efb\u610f\u6cd5\u6756 x1";
            case GUNNER -> "\u4efb\u610f\u9748\u80fd\u69cd\u68b0 x1";
            case ARCHER -> "\u4efb\u610f\u5f13\u6216\u5f29 x1";
            case WARRIOR -> "\u4efb\u610f\u8fd1\u6230\u6b66\u5668\uff08\u975e\u5315\u9996\uff09 x1";
            case ASSASSIN -> "\u4efb\u610f\u5315\u9996 x1";
        };
    }

    private static int count(ServerPlayer player, Item item) {
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static void consume(ServerPlayer player, Item item, int amount) {
        int remaining = Math.max(0, amount);
        for (int i = 0; i < player.getInventory().getContainerSize() && remaining > 0; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.is(item)) {
                continue;
            }
            int taken = Math.min(remaining, stack.getCount());
            stack.shrink(taken);
            remaining -= taken;
        }
        player.getInventory().setChanged();
    }

    private static int findMatching(ServerPlayer player, Predicate<ItemStack> matcher) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && matcher.test(stack)) {
                return i;
            }
        }
        return -1;
    }

    private static int countMatching(ServerPlayer player, Predicate<ItemStack> matcher) {
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && matcher.test(stack)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static String pendingSummary(HubRaidSavedData data) {
        StringBuilder summary = new StringBuilder();
        for (HubRaidGuardEntity.Role role : HubRaidGuardEntity.Role.values()) {
            int pending = data.pendingGuardRecruitmentFor(role);
            if (pending <= 0) {
                continue;
            }
            if (!summary.isEmpty()) {
                summary.append("\u3001");
            }
            summary.append(role.displayName()).append(" x").append(pending);
        }
        return summary.toString();
    }

    private static boolean isNearQuestManager(ServerPlayer player) {
        return !player.level().getEntitiesOfClass(net.minecraft.world.entity.npc.villager.Villager.class,
                player.getBoundingBox().inflate(8.0D),
                villager -> "quest_master".equals(villager.getPersistentData()
                        .getStringOr("yichederrpg:npc_type", ""))).isEmpty();
    }

    private static boolean consumeFirstMatching(ServerPlayer player, Predicate<ItemStack> matcher) {
        int index = findMatching(player, matcher);
        if (index < 0) {
            return false;
        }
        player.getInventory().getItem(index).shrink(1);
        player.getInventory().setChanged();
        return true;
    }
}
