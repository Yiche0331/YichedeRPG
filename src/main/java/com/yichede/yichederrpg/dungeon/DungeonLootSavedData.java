package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgSavedDataBridge;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class DungeonLootSavedData extends SavedData {
    private static final String DATA_NAME = YiCheDeRPG.MOD_ID + "_dungeon_loot";
    public static final int PAGE_SIZE = 54;
    public static final int MAX_PAGES = 10;
    public static final int MAX_LOOT_SLOTS = PAGE_SIZE * MAX_PAGES;
    
    private final Map<UUID, List<ItemStack>> lootStorage = new HashMap<>();
    private RewardReceiptScopes receiptScopes = new RewardReceiptScopes();
    private final java.util.Set<String> receipts = new java.util.HashSet<>();
    private final Map<UUID, Integer> pendingExperience = new HashMap<>();
    private static final Codec<Map<UUID, Integer>> XP_CODEC = Codec.unboundedMap(Codec.STRING.xmap(UUID::fromString, UUID::toString), Codec.INT);

    public DungeonLootSavedData() {}

    private static final Codec<Map<UUID, List<ItemStack>>> MAP_CODEC = Codec.unboundedMap(
            Codec.STRING.xmap(UUID::fromString, UUID::toString),
            ItemStack.CODEC.listOf()
    );

    public static final Codec<DungeonLootSavedData> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    MAP_CODEC.fieldOf("lootStorage").forGetter(d -> d.lootStorage),
                    Codec.STRING.listOf().optionalFieldOf("receipts", List.of()).forGetter(d -> List.copyOf(d.receipts)),
                    XP_CODEC.optionalFieldOf("pendingExperience", Map.of()).forGetter(d -> d.pendingExperience),
                    CompoundTag.CODEC.optionalFieldOf("receiptScopes", new CompoundTag()).forGetter(d -> d.receiptScopes.save())
            ).apply(instance, (loot, receipts, xp, scopes) -> {
                DungeonLootSavedData data = new DungeonLootSavedData();
                loot.forEach((uuid, stacks) -> data.lootStorage.put(uuid, copyNormalized(stacks)));
                data.receipts.addAll(receipts);
                data.pendingExperience.putAll(xp);
                data.receiptScopes = RewardReceiptScopes.load(scopes);
                return data;
            })
    );

    public static final SavedDataType<DungeonLootSavedData> TYPE =
            RpgSavedDataBridge.type(DATA_NAME, DungeonLootSavedData::new, DungeonLootSavedData::load, DungeonLootSavedData::save);

    public static DungeonLootSavedData get(ServerLevel level) {
        return RpgSavedDataBridge.overworld(level, TYPE);
    }

    public static DungeonLootSavedData load(CompoundTag tag, HolderLookup.Provider provider) {
        return CODEC.parse(provider.createSerializationContext(NbtOps.INSTANCE), tag)
                .result()
                .orElseGet(DungeonLootSavedData::new);
    }

    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        CODEC.encodeStart(provider.createSerializationContext(NbtOps.INSTANCE), this)
                .result()
                .filter(CompoundTag.class::isInstance)
                .map(CompoundTag.class::cast)
                .ifPresent(tag::merge);
        return tag;
    }

    public void addLoot(UUID playerUuid, ItemStack stack) {
        if (stack.isEmpty()) return;
        List<ItemStack> items = lootStorage.compute(playerUuid, (uuid, existing) ->
                existing == null ? new ArrayList<>() : new ArrayList<>(existing));

        ItemStack remaining = stack.copy();
        for (ItemStack existing : items) {
            if (!ItemStack.isSameItemSameComponents(existing, remaining)) {
                continue;
            }
            int room = existing.getMaxStackSize() - existing.getCount();
            if (room <= 0) {
                continue;
            }
            int moved = Math.min(room, remaining.getCount());
            existing.grow(moved);
            remaining.shrink(moved);
            if (remaining.isEmpty()) {
                break;
            }
        }
        // Overflow remains claimable. Entry and continuous drop producers stop filling a full inbox.
        while (!remaining.isEmpty()) {
            ItemStack split = remaining.copy();
            split.setCount(Math.min(remaining.getCount(), Math.max(1, remaining.getMaxStackSize())));
            items.add(split);
            remaining.shrink(split.getCount());
        }
        setDirty();
    }

    public boolean isFull(UUID player) { return lootStorage.getOrDefault(player, List.of()).size() >= MAX_LOOT_SLOTS; }

    /** Receipt and reward are serialized in the same SavedData, never in separate files. */
    public boolean grantOnce(UUID player, String receipt, List<ItemStack> rewards) {
        return grantOnce(player, receipt, rewards, 0);
    }
    public boolean grantOnce(UUID player, String receipt, List<ItemStack> rewards, int experience) {
        UUID scope = RewardReceiptScopes.scope(receipt);
        if (scope != null && receiptScopes.closed(scope)) return false;
        String key = player + "/" + receipt;
        if (receipts.contains(key)) return false;
        rewards.forEach(stack -> addLoot(player, stack));
        if (experience > 0) pendingExperience.merge(player, experience, (a, b) -> (int) Math.min(Integer.MAX_VALUE, (long) a + b));
        receipts.add(key); setDirty(); return true;
    }

    public void claimExperience(net.minecraft.server.level.ServerPlayer player) {
        Integer amount = pendingExperience.remove(player.getUUID());
        if (amount == null || amount <= 0) return;
        com.yichede.yichederrpg.experience.ExperienceBalance.grantExperienceAndGetActual(player, amount);
        setDirty();
    }

    /** Apply only withdrawals, preserving rewards appended while a loot menu was open. */
    public void withdrawPage(UUID player, List<ItemStack> before, List<ItemStack> after) {
        List<ItemStack> keep = copyNonEmpty(after);
        List<ItemStack> all = new ArrayList<>(getLoot(player));
        for (ItemStack original : before) {
            int removed = original.getCount();
            for (ItemStack retained : keep) if (ItemStack.isSameItemSameComponents(original, retained)) {
                int amount = Math.min(removed, retained.getCount()); retained.shrink(amount); removed -= amount;
            }
            for (ItemStack existing : all) if (removed > 0 && ItemStack.isSameItemSameComponents(original, existing)) {
                int amount = Math.min(removed, existing.getCount()); existing.shrink(amount); removed -= amount;
            }
        }
        replaceLoot(player, all);
    }

    public void observeReceiptScope(UUID id) { receiptScopes.observe(id); setDirty(); }

    public UUID allocateReceiptScope() { UUID id = receiptScopes.allocate(); setDirty(); return id; }

    public void retireReceipts(UUID instance) {
        // Tombstone and loot are committed in this same SavedData; stale session replay stays blocked.
        receiptScopes.close(instance);
        receipts.removeIf(key -> key.contains("/" + instance + "/")); setDirty();
    }

    public void compactRecoveredReceipts(java.util.Set<UUID> activeScopes) {
        receiptScopes.closeAllExcept(activeScopes);
        for (String key : java.util.List.copyOf(receipts)) {
            int slash = key.indexOf('/');
            UUID scope = slash < 0 ? null : RewardReceiptScopes.scope(key.substring(slash + 1));
            if (scope != null && !activeScopes.contains(scope)) { receiptScopes.close(scope); receipts.remove(key); }
        }
        setDirty();
    }

    public boolean isReceiptScopeClosed(UUID id) { return receiptScopes.closed(id); }

    public int receiptCount() { return receipts.size(); }
    public int scopeTombstoneCount() { return receiptScopes.tombstoneCount(); }

    public List<ItemStack> getLoot(UUID playerUuid) {
        return copyNormalized(lootStorage.getOrDefault(playerUuid, List.of()));
    }

    public int getTotalPages(UUID playerUuid) {
        int size = getLoot(playerUuid).size();
        return Math.max(1, (size + PAGE_SIZE - 1) / PAGE_SIZE);
    }

    public void replacePage(UUID playerUuid, int page, List<ItemStack> pageItems) {
        List<ItemStack> items = new ArrayList<>(getLoot(playerUuid));
        int safePage = Math.max(0, Math.min(page, getTotalPages(playerUuid) - 1));
        int start = Math.min(safePage * PAGE_SIZE, items.size());
        int end = Math.min(start + PAGE_SIZE, items.size());
        items.subList(start, end).clear();

        List<ItemStack> cleanedPage = copyNonEmpty(pageItems);
        items.addAll(start, cleanedPage);
        replaceLoot(playerUuid, items);
    }

    public void replaceLoot(UUID playerUuid, List<ItemStack> items) {
        List<ItemStack> cleaned = copyNormalized(items);
        if (cleaned.isEmpty()) {
            lootStorage.remove(playerUuid);
        } else {
            lootStorage.put(playerUuid, cleaned);
        }
        setDirty();
    }

    public void clearLoot(UUID playerUuid) {
        lootStorage.remove(playerUuid);
        setDirty();
    }

    private static List<ItemStack> copyNonEmpty(List<ItemStack> items) {
        List<ItemStack> cleaned = new ArrayList<>();
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) {
                cleaned.add(stack.copy());
            }
        }
        return cleaned;
    }

    private static List<ItemStack> copyNormalized(List<ItemStack> items) {
        List<ItemStack> cleaned = new ArrayList<>();
        for (ItemStack stack : items) {
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack remaining = stack.copy();
            int maxStackSize = Math.max(1, remaining.getMaxStackSize());
            while (!remaining.isEmpty()) {
                ItemStack split = remaining.copy();
                split.setCount(Math.min(remaining.getCount(), maxStackSize));
                cleaned.add(split);
                remaining.shrink(split.getCount());
            }
        }
        return cleaned;
    }



}
