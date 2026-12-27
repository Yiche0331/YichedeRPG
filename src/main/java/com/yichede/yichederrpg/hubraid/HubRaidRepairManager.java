package com.yichede.yichederrpg.hubraid;

import com.yichede.yichederrpg.dimension.HubIslandGenerator;
import com.yichede.yichederrpg.dimension.HubRaidMirrorPortalHandler;
import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.experience.ExperienceBalance;
import com.yichede.yichederrpg.network.packet.OpenHubRaidRepairScreenPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.registry.ModBlocks;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class HubRaidRepairManager {
    private static final String TERRAIN_DAMAGE_COOLDOWN_TAG = "yichederrpg:hub_raid_terrain_damage_cooldown";
    private static final int WARNING_CLOSE_REMAINING_TICKS = 20 * 60;
    private static final int MAX_TRACKED_DAMAGE_BLOCKS = 260;
    private static final int NORMAL_DAMAGE_COOLDOWN_TICKS = 20 * 4;
    private static final int BOSS_DAMAGE_COOLDOWN_TICKS = 20 * 2;
    private static final double PARTICIPANT_EXTRA_FACTOR = 0.60D;

    private HubRaidRepairManager() {
    }

    public static void openScreen(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        if (server == null) {
            return;
        }
        RpgNetworkBridge.sendToPlayer(player, OpenHubRaidRepairScreenPacket.from(snapshot(server)));
    }

    public static void submitFromPlayer(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        if (server == null) {
            return;
        }
        if (!isNearQuestManager(player)) {
            player.sendSystemMessage(Component.literal("距離任務管理員太遠，無法提交倒影修復材料。").withStyle(ChatFormatting.GRAY));
            openScreen(player);
            return;
        }

        HubRaidRepairSavedData data = HubRaidRepairSavedData.get(server);
        if (!data.active) {
            player.sendSystemMessage(Component.literal("目前沒有開放中的倒影修復工程。").withStyle(ChatFormatting.GRAY));
            openScreen(player);
            return;
        }

        int acceptedTotal = 0;
        int xp = 0;
        for (RepairMaterial material : RepairMaterial.values()) {
            int required = data.required.getOrDefault(material.id, 0);
            int submitted = data.submitted.getOrDefault(material.id, 0);
            int remaining = Math.max(0, required - submitted);
            if (remaining <= 0) {
                continue;
            }
            int consumed = consumeMaterial(player, material, remaining);
            if (consumed <= 0) {
                continue;
            }
            data.submitted.put(material.id, submitted + consumed);
            acceptedTotal += consumed;
            xp += consumed * material.xpPerItem;
        }

        if (acceptedTotal <= 0) {
            player.sendSystemMessage(Component.literal("身上沒有目前仍缺少的修復材料。已滿的項目不會再收取。").withStyle(ChatFormatting.YELLOW));
            openScreen(player);
            return;
        }

        int granted = ExperienceBalance.grantExperienceAndGetActual(player,
                ExperienceBalance.capToPlayerLevelLimit(xp, player));
        data.setDirty();
        player.sendSystemMessage(Component.literal("已提交 " + acceptedTotal + " 個倒影修復材料，獲得 " + granted + " 經驗值。")
                .withStyle(ChatFormatting.AQUA));

        if (data.isComplete()) {
            completeRepairProject(server, data, player);
        }
        openScreen(player);
    }

    public static void openProjectAfterRaid(ServerLevel mirror, int enteredPlayers) {
        if (mirror == null || !ModDimensions.isRPGHubMirror(mirror)) {
            return;
        }
        HubRaidRepairSavedData data = HubRaidRepairSavedData.get(mirror.getServer());
        if (data.originalStates.isEmpty()) {
            data.clearProject();
            data.completed = true;
            data.setDirty();
            return;
        }

        int participants = Math.max(1, enteredPlayers);
        int damagedBlocks = data.originalStates.size();
        data.active = true;
        data.completed = false;
        data.expired = false;
        data.createdTick = mirror.getGameTime();
        data.closedTick = 0L;
        data.participantCount = participants;
        data.damageCountAtOpen = damagedBlocks;
        data.required.clear();
        data.submitted.clear();

        double participantMultiplier = 1.0D + Math.max(0, participants - 1) * PARTICIPANT_EXTRA_FACTOR;
        double damageMultiplier = Math.max(1.0D, Math.min(2.4D, 0.80D + damagedBlocks / 72.0D));
        for (RepairMaterial material : RepairMaterial.values()) {
            int amount = (int) Math.ceil(material.baseRequired * participantMultiplier * damageMultiplier);
            data.required.put(material.id, Math.max(1, amount));
            data.submitted.put(material.id, 0);
        }
        data.setDirty();

        broadcast(mirror.getServer(), Component.literal("倒影修復工程已發布：上一場共有 " + participants
                + " 名玩家進入戰場，需修復 " + damagedBlocks + " 處倒影破損。")
                .withStyle(ChatFormatting.AQUA));
    }

    public static void closeForIncomingWarning(MinecraftServer server, long now, long warningEndTick) {
        if (server == null || warningEndTick <= 0L || warningEndTick - now > WARNING_CLOSE_REMAINING_TICKS) {
            return;
        }
        HubRaidRepairSavedData data = HubRaidRepairSavedData.get(server);
        if (!data.active) {
            return;
        }
        data.active = false;
        data.expired = true;
        data.closedTick = now;
        data.setDirty();
        broadcast(server, Component.literal("倒影修復工程已因下一次突襲即將開始而關閉。未修復的破損會保留到後續工程。")
                .withStyle(ChatFormatting.YELLOW));
    }

    public static void closeForRaidCombatStart(MinecraftServer server, long now) {
        if (server == null) {
            return;
        }
        HubRaidRepairSavedData data = HubRaidRepairSavedData.get(server);
        if (!data.active) {
            return;
        }
        data.active = false;
        data.expired = true;
        data.closedTick = now;
        data.setDirty();
        broadcast(server, Component.literal("空島突襲已開始，倒影修復工程暫停提交。未修復破損會保留到後續工程。")
                .withStyle(ChatFormatting.YELLOW));
    }

    public static boolean damageObstruction(ServerLevel mirror, Mob mob, Vec3 target, boolean boss) {
        if (mirror == null || mob == null || target == null || !ModDimensions.isRPGHubMirror(mirror)) {
            return false;
        }
        HubRaidSavedData raid = HubRaidSavedData.get(mirror.getServer());
        if (!raid.active || raid.warning) {
            return false;
        }
        long now = mirror.getGameTime();
        long last = mob.getPersistentData().getLongOr(TERRAIN_DAMAGE_COOLDOWN_TAG, 0L);
        int cooldown = boss ? BOSS_DAMAGE_COOLDOWN_TICKS : NORMAL_DAMAGE_COOLDOWN_TICKS;
        if (now - last < cooldown) {
            return false;
        }

        int broken = 0;
        int maxBreaks = boss ? 4 : 1;
        for (BlockPos pos : obstructionCandidates(mob, target, boss)) {
            if (tryDamageBlock(mirror, pos, boss)) {
                broken++;
                if (broken >= maxBreaks) {
                    break;
                }
            }
        }
        if (broken <= 0) {
            return false;
        }
        mob.getPersistentData().putLong(TERRAIN_DAMAGE_COOLDOWN_TAG, now);
        return true;
    }

    private static boolean tryDamageBlock(ServerLevel mirror, BlockPos pos, boolean boss) {
        HubRaidRepairSavedData data = HubRaidRepairSavedData.get(mirror.getServer());
        if (data.originalStates.size() >= MAX_TRACKED_DAMAGE_BLOCKS && !data.originalStates.containsKey(pos)) {
            return false;
        }
        BlockState state = mirror.getBlockState(pos);
        if (!canDamageBlock(mirror, pos, state, boss)) {
            return false;
        }
        data.originalStates.putIfAbsent(pos.immutable(), Block.getId(state));
        data.setDirty();
        mirror.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        mirror.playSound(null, pos, boss ? SoundEvents.GENERIC_EXPLODE.value() : SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR,
                SoundSource.HOSTILE, boss ? 0.45F : 0.28F, boss ? 0.82F : 0.72F);
        mirror.sendParticles(boss ? ParticleTypes.EXPLOSION : ParticleTypes.SMOKE,
                pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                boss ? 2 : 8, 0.18D, 0.18D, 0.18D, boss ? 0.0D : 0.018D);
        mirror.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                boss ? 10 : 4, 0.22D, 0.20D, 0.22D, 0.018D);
        return true;
    }

    private static boolean canDamageBlock(ServerLevel mirror, BlockPos pos, BlockState state, boolean boss) {
        if (state.isAir() || !state.getFluidState().isEmpty()) {
            return false;
        }
        if (!boss && pos.getY() <= HubIslandGenerator.TOP_Y) {
            return false;
        }
        if (pos.getY() < HubIslandGenerator.TOP_Y || pos.getY() > HubIslandGenerator.TOP_Y + 34) {
            return false;
        }
        if (mirror.getBlockEntity(pos) != null) {
            return false;
        }
        if (state.is(ModBlocks.PSYNERGY_TURRET.get()) || state.is(ModBlocks.HUB_BARRIER_ANCHOR.get())
                || state.is(ModBlocks.HUB_RAID_CORE.get())) {
            return false;
        }
        if (state.is(Blocks.BEDROCK) || state.is(Blocks.BARRIER) || state.is(Blocks.REINFORCED_DEEPSLATE)) {
            return false;
        }
        if (state.getDestroySpeed(mirror, pos) < 0.0F) {
            return false;
        }
        return !isProtectedBattlePosition(mirror, pos);
    }

    private static boolean isProtectedBattlePosition(ServerLevel mirror, BlockPos pos) {
        BlockPos portal = HubRaidMirrorPortalHandler.getActivePortalCenter(mirror.getServer());
        BlockPos exit = HubRaidMirrorPortalHandler.getActivePortalExit(mirror.getServer());
        BlockPos core = new BlockPos(HubIslandGenerator.CENTER_X, HubIslandGenerator.TOP_Y + 1, HubIslandGenerator.CENTER_Z - 26);
        BlockPos entrance = new BlockPos(HubIslandGenerator.CENTER_X, HubIslandGenerator.TOP_Y + 1, HubIslandGenerator.CENTER_Z - 20);
        return near(pos, portal, 6, 8, 4)
                || near(pos, exit, 4, 5, 4)
                || near(pos, core, 3, 5, 3)
                || near(pos, entrance, 3, 5, 3);
    }

    private static boolean near(BlockPos pos, BlockPos center, int xz, int y, int z) {
        return Math.abs(pos.getX() - center.getX()) <= xz
                && Math.abs(pos.getY() - center.getY()) <= y
                && Math.abs(pos.getZ() - center.getZ()) <= z;
    }

    private static List<BlockPos> obstructionCandidates(Mob mob, Vec3 target, boolean boss) {
        LinkedHashSet<BlockPos> positions = new LinkedHashSet<>();
        Vec3 start = mob.position().add(0.0D, Math.max(0.8D, mob.getBbHeight() * 0.55D), 0.0D);
        Vec3 delta = target.subtract(start);
        Vec3 direction = delta.lengthSqr() < 0.001D ? new Vec3(0.0D, 0.0D, 1.0D) : delta.normalize();
        double maxDistance = boss ? 4.6D : 2.8D;
        int horizontalRadius = boss ? 1 : 0;
        int minY = boss ? -1 : 0;
        int maxY = boss ? 2 : 1;
        for (double distance = 0.8D; distance <= maxDistance; distance += 0.55D) {
            Vec3 point = start.add(direction.scale(distance));
            BlockPos base = BlockPos.containing(point.x, point.y, point.z);
            for (int dy = minY; dy <= maxY; dy++) {
                for (int dx = -horizontalRadius; dx <= horizontalRadius; dx++) {
                    for (int dz = -horizontalRadius; dz <= horizontalRadius; dz++) {
                        positions.add(base.offset(dx, dy, dz));
                    }
                }
            }
        }
        return positions.stream()
                .sorted(Comparator.comparingDouble(pos -> distanceSqr(pos, mob.blockPosition())))
                .toList();
    }

    private static double distanceSqr(BlockPos a, BlockPos b) {
        double dx = a.getX() - b.getX();
        double dy = a.getY() - b.getY();
        double dz = a.getZ() - b.getZ();
        return dx * dx + dy * dy + dz * dz;
    }

    private static void completeRepairProject(MinecraftServer server, HubRaidRepairSavedData data, ServerPlayer finisher) {
        ServerLevel mirror = server.getLevel(ModDimensions.RPG_HUB_MIRROR_LEVEL);
        if (mirror != null) {
            restoreDamagedBlocks(mirror, data);
        }
        data.active = false;
        data.completed = true;
        data.expired = false;
        data.closedTick = mirror == null ? 0L : mirror.getGameTime();
        data.originalStates.clear();
        data.setDirty();
        broadcast(server, Component.literal("倒影修復工程完成，破損地形已自動修復。")
                .withStyle(ChatFormatting.GREEN));
        if (finisher != null) {
            finisher.sendSystemMessage(Component.literal("你完成了最後一批修復材料提交。").withStyle(ChatFormatting.GOLD));
        }
    }

    private static void restoreDamagedBlocks(ServerLevel mirror, HubRaidRepairSavedData data) {
        List<BlockPos> positions = new ArrayList<>(data.originalStates.keySet());
        positions.sort(Comparator.comparingInt(BlockPos::getY));
        for (BlockPos pos : positions) {
            int stateId = data.originalStates.getOrDefault(pos, 0);
            BlockState state = Block.stateById(stateId);
            if (state == null || state.isAir()) {
                continue;
            }
            mirror.setBlock(pos, state, 3);
        }
        BlockPos core = new BlockPos(HubIslandGenerator.CENTER_X, HubIslandGenerator.TOP_Y + 1, HubIslandGenerator.CENTER_Z - 26);
        mirror.playSound(null, core, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.0F, 1.25F);
        mirror.sendParticles(ParticleTypes.END_ROD, core.getX() + 0.5D, core.getY() + 1.0D, core.getZ() + 0.5D,
                44, 3.0D, 1.8D, 3.0D, 0.035D);
    }

    public static OpenHubRaidRepairScreenPacket.Snapshot snapshot(MinecraftServer server) {
        HubRaidRepairSavedData data = HubRaidRepairSavedData.get(server);
        List<OpenHubRaidRepairScreenPacket.Entry> entries = new ArrayList<>();
        for (RepairMaterial material : RepairMaterial.values()) {
            entries.add(new OpenHubRaidRepairScreenPacket.Entry(
                    material.id,
                    material.label,
                    material.acceptedHint,
                    data.submitted.getOrDefault(material.id, 0),
                    data.required.getOrDefault(material.id, 0)
            ));
        }
        long closeSeconds = closeSeconds(server);
        String status = statusText(data, closeSeconds);
        boolean canSubmit = data.active && data.required.values().stream().anyMatch(value -> value > 0);
        return new OpenHubRaidRepairScreenPacket.Snapshot(
                data.active,
                data.completed,
                data.expired,
                data.participantCount,
                data.originalStates.size(),
                closeSeconds,
                status,
                canSubmit,
                entries
        );
    }

    private static long closeSeconds(MinecraftServer server) {
        HubRaidSavedData raid = HubRaidSavedData.get(server);
        ServerLevel hub = server.getLevel(ModDimensions.RPG_HUB_LEVEL);
        if (hub == null || !raid.active || !raid.warning) {
            return -1L;
        }
        long closeTick = raid.warningEndTick - WARNING_CLOSE_REMAINING_TICKS;
        return Math.max(0L, (closeTick - hub.getGameTime()) / 20L);
    }

    private static String statusText(HubRaidRepairSavedData data, long closeSeconds) {
        if (data.active) {
            if (closeSeconds >= 0L) {
                return "下一次突襲倒數最後 1 分鐘會關閉，距離關閉約 " + closeSeconds + " 秒。";
            }
            return "全服共通進度，提交已滿的項目不會再收材料。";
        }
        if (data.completed) {
            return "目前沒有待修復工程，上一份工程已完成。";
        }
        if (data.expired) {
            return "上一份修復工程已關閉，未修復破損會併入後續工程。";
        }
        if (!data.originalStates.isEmpty()) {
            return "倒影仍有破損，但修復工程尚未開放。";
        }
        return "目前沒有待修復工程。";
    }

    private static int consumeMaterial(ServerPlayer player, RepairMaterial material, int max) {
        int remaining = Math.max(0, max);
        int consumed = 0;
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (remaining <= 0) {
                break;
            }
            if (stack.isEmpty() || !material.matches(stack)) {
                continue;
            }
            int take = Math.min(remaining, stack.getCount());
            stack.shrink(take);
            remaining -= take;
            consumed += take;
        }
        if (consumed > 0) {
            player.getInventory().setChanged();
        }
        return consumed;
    }

    private static boolean isNearQuestManager(ServerPlayer player) {
        return !player.level().getEntitiesOfClass(Villager.class, player.getBoundingBox().inflate(8.0D),
                villager -> "quest_master".equals(villager.getPersistentData().getStringOr("yichederrpg:npc_type", ""))
        ).isEmpty();
    }

    private static void broadcast(MinecraftServer server, Component message) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.sendSystemMessage(message);
        }
    }

    private enum RepairMaterial {
        WOOD("wood", "木材", "任意木板或原木", 48, 2,
                Items.OAK_PLANKS, Items.SPRUCE_PLANKS, Items.BIRCH_PLANKS, Items.JUNGLE_PLANKS,
                Items.ACACIA_PLANKS, Items.DARK_OAK_PLANKS, Items.MANGROVE_PLANKS, Items.CHERRY_PLANKS,
                Items.BAMBOO_PLANKS, Items.OAK_LOG, Items.SPRUCE_LOG, Items.BIRCH_LOG, Items.JUNGLE_LOG,
                Items.ACACIA_LOG, Items.DARK_OAK_LOG, Items.MANGROVE_LOG, Items.CHERRY_LOG),
        STONE("stone", "石材", "鵝卵石、石頭、石磚或深板岩", 64, 2,
                Items.COBBLESTONE, Items.STONE, Items.STONE_BRICKS, Items.DEEPSLATE,
                Items.COBBLED_DEEPSLATE, Items.POLISHED_DEEPSLATE, Items.DEEPSLATE_BRICKS),
        GLASS("glass", "玻璃", "玻璃或玻璃片", 24, 3,
                Items.GLASS, Items.GLASS_PANE),
        GLOW("glow", "導光材料", "螢石粉、紫水晶碎片、青金石或紅石", 16, 4,
                Items.GLOWSTONE_DUST, Items.AMETHYST_SHARD, Items.LAPIS_LAZULI, Items.REDSTONE),
        SPIRIT("spirit", "靈石粉", "靈石粉", 18, 5);

        private final String id;
        private final String label;
        private final String acceptedHint;
        private final int baseRequired;
        private final int xpPerItem;
        private final Set<Item> acceptedItems;

        RepairMaterial(String id, String label, String acceptedHint, int baseRequired, int xpPerItem, Item... acceptedItems) {
            this.id = id;
            this.label = label;
            this.acceptedHint = acceptedHint;
            this.baseRequired = baseRequired;
            this.xpPerItem = xpPerItem;
            this.acceptedItems = Set.of(acceptedItems);
        }

        RepairMaterial(String id, String label, String acceptedHint, int baseRequired, int xpPerItem) {
            this.id = id;
            this.label = label;
            this.acceptedHint = acceptedHint;
            this.baseRequired = baseRequired;
            this.xpPerItem = xpPerItem;
            this.acceptedItems = Set.of();
        }

        private boolean matches(ItemStack stack) {
            if (this == SPIRIT) {
                return stack.is(ModItems.SPIRIT_STONE_POWDER.get());
            }
            for (Item item : acceptedItems) {
                if (stack.is(item)) {
                    return true;
                }
            }
            return false;
        }
    }
}
