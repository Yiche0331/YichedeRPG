package com.yichede.yichederrpg.lottery;

import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.util.PlayerRewardDelivery;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public final class MaiLotteryManager {
    public static final int MIN_NUMBER = 1;
    public static final int MAX_NUMBER = 50;
    public static final int PICKS_PER_TICKET = 10;
    public static final long DRAW_INTERVAL_TICKS = 20L * 60L * 60L * 2L;
    public static final long REVEAL_INTERVAL_TICKS = 40L;

    private static final int MIN_REDEEM_HITS = 3;
    private static final Random RANDOM = new Random();

    private MaiLotteryManager() {
    }

    public static void submit(ServerPlayer player, List<Integer> numbers) {
        List<Integer> normalized = normalize(numbers);
        if (normalized.size() != PICKS_PER_TICKET) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.mai_lottery.invalid_selection"), true);
            return;
        }
        if (!consumeBlankTicket(player)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.mai_lottery.missing_ticket"), true);
            return;
        }

        MinecraftServer server = player.level().getServer();
        MaiLotterySavedData data = MaiLotterySavedData.get(server);
        data.ensureScheduled(server.overworld().getGameTime(), DRAW_INTERVAL_TICKS);
        String ticketId = UUID.randomUUID().toString();
        data.addEntry(new MaiLotterySavedData.Entry(
                ticketId,
                player.getUUID(),
                player.getGameProfile().name(),
                data.currentDrawId(),
                normalized
        ));

        ItemStack receipt = createReceipt(ticketId, data.currentDrawId(), normalized);
        PlayerRewardDelivery.giveOrDrop(player, receipt);
        player.getInventory().setChanged();
        player.closeContainer();
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(
                "message.yichederrpg.mai_lottery.submitted",
                data.currentDrawId(),
                formatNumbers(normalized)
        ), false);
    }

    public static void redeem(ServerPlayer player, String ticketId) {
        if (ticketId == null || ticketId.isBlank()) {
            return;
        }
        if (!hasTicket(player, ticketId)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.mai_lottery.missing_receipt"), true);
            return;
        }
        MaiLotterySavedData data = MaiLotterySavedData.get(player.level().getServer());
        MaiLotterySavedData.Result result = data.resultFor(ticketId).orElse(null);
        if (result == null) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(
                    "message.yichederrpg.mai_lottery.pending_result",
                    receiptDrawId(findTicket(player, ticketId))
            ), true);
            return;
        }
        if (result.closed()) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.mai_lottery.already_closed"), true);
            return;
        }
        if (!isWinningHit(result.hits())) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.mai_lottery.not_winning"), true);
            return;
        }
        List<ItemStack> rewards = rewardsForHits(result.hits());
        if (rewards.isEmpty()) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.mai_lottery.not_winning"), true);
            return;
        }
        if (!canFitRewardsAfterRemovingTicket(player, ticketId, rewards)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.mai_lottery.inventory_full"), true);
            return;
        }
        if (!removeTicket(player, ticketId)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.mai_lottery.missing_receipt"), true);
            return;
        }

        for (ItemStack reward : rewards) {
            PlayerRewardDelivery.giveOrDrop(player, reward);
        }
        data.closeResult(ticketId);
        player.getInventory().setChanged();
        player.closeContainer();
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(
                "message.yichederrpg.mai_lottery.redeemed",
                result.drawId(),
                Component.translatable(prizeTranslationKey(result.hits()))
        ), true);
    }

    public static void recycle(ServerPlayer player, String ticketId) {
        if (ticketId == null || ticketId.isBlank()) {
            return;
        }
        if (!hasTicket(player, ticketId)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.mai_lottery.missing_receipt"), true);
            return;
        }
        MaiLotterySavedData data = MaiLotterySavedData.get(player.level().getServer());
        MaiLotterySavedData.Result result = data.resultFor(ticketId).orElse(null);
        if (result == null) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(
                    "message.yichederrpg.mai_lottery.pending_result",
                    receiptDrawId(findTicket(player, ticketId))
            ), true);
            return;
        }
        if (result.closed()) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.mai_lottery.already_closed"), true);
            return;
        }
        if (isWinningHit(result.hits())) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.mai_lottery.recycle_winning"), true);
            return;
        }
        if (!removeTicket(player, ticketId)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.mai_lottery.missing_receipt"), true);
            return;
        }
        data.closeResult(ticketId);
        player.getInventory().setChanged();
        player.closeContainer();
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(
                "message.yichederrpg.mai_lottery.recycled",
                result.drawId()
        ), true);
    }

    public static void tick(MinecraftServer server) {
        MaiLotterySavedData data = MaiLotterySavedData.get(server);
        long now = server.overworld().getGameTime();
        data.ensureScheduled(now, DRAW_INTERVAL_TICKS);

        if (data.drawing()) {
            tickDrawing(server, data, now);
            return;
        }

        if (now >= data.nextDrawGameTime()) {
            startDraw(server, data, now);
        }
    }

    public static boolean isRegistered(ItemStack stack) {
        return RpgItemDataBridge.has(stack, ModDataComponents.LOTTERY_DRAW_ID)
                && RpgItemDataBridge.has(stack, ModDataComponents.LOTTERY_NUMBERS)
                && RpgItemDataBridge.has(stack, ModDataComponents.LOTTERY_TICKET_ID);
    }

    public static boolean refreshReceipt(ItemStack stack, MinecraftServer server) {
        if (!isRegistered(stack)) {
            return false;
        }
        MaiLotterySavedData data = MaiLotterySavedData.get(server);
        MaiLotterySavedData.Result result = data.resultFor(receiptTicketId(stack)).orElse(null);
        if (result == null) {
            return false;
        }
        RpgItemDataBridge.set(stack, ModDataComponents.LOTTERY_WINNING_NUMBERS, List.copyOf(result.winningNumbers()));
        RpgItemDataBridge.set(stack, ModDataComponents.LOTTERY_HITS, result.hits());
        RpgItemDataBridge.set(stack, ModDataComponents.LOTTERY_CLOSED, result.closed());
        return true;
    }

    public static String formatNumbers(List<Integer> numbers) {
        return numbers.stream()
                .map(String::valueOf)
                .collect(Collectors.joining(", "));
    }

    public static String receiptTicketId(ItemStack stack) {
        return RpgItemDataBridge.getOrDefault(stack, ModDataComponents.LOTTERY_TICKET_ID, "");
    }

    public static List<Integer> receiptNumbers(ItemStack stack) {
        return RpgItemDataBridge.getOrDefault(stack, ModDataComponents.LOTTERY_NUMBERS, List.of());
    }

    public static int receiptDrawId(ItemStack stack) {
        return RpgItemDataBridge.getOrDefault(stack, ModDataComponents.LOTTERY_DRAW_ID, 0);
    }

    public static boolean receiptHasResult(ItemStack stack) {
        return RpgItemDataBridge.has(stack, ModDataComponents.LOTTERY_WINNING_NUMBERS)
                && RpgItemDataBridge.has(stack, ModDataComponents.LOTTERY_HITS);
    }

    public static List<Integer> receiptWinningNumbers(ItemStack stack) {
        return RpgItemDataBridge.getOrDefault(stack, ModDataComponents.LOTTERY_WINNING_NUMBERS, List.of());
    }

    public static int receiptHits(ItemStack stack) {
        return RpgItemDataBridge.getOrDefault(stack, ModDataComponents.LOTTERY_HITS, 0);
    }

    public static boolean receiptClosed(ItemStack stack) {
        return RpgItemDataBridge.getOrDefault(stack, ModDataComponents.LOTTERY_CLOSED, false);
    }

    public static boolean isWinningHit(int hits) {
        return hits >= MIN_REDEEM_HITS;
    }

    public static String prizeTranslationKey(int hits) {
        if (hits >= 10) {
            return "prize.yichederrpg.mai_lottery.jackpot";
        }
        return switch (hits) {
            case 9 -> "prize.yichederrpg.mai_lottery.grand";
            case 8 -> "prize.yichederrpg.mai_lottery.third";
            case 7 -> "prize.yichederrpg.mai_lottery.fourth";
            case 6 -> "prize.yichederrpg.mai_lottery.fifth";
            case 5 -> "prize.yichederrpg.mai_lottery.sixth";
            case 4 -> "prize.yichederrpg.mai_lottery.seventh";
            case 3 -> "prize.yichederrpg.mai_lottery.eighth";
            default -> "prize.yichederrpg.mai_lottery.none";
        };
    }

    private static void startDraw(MinecraftServer server, MaiLotterySavedData data, long now) {
        if (data.entries().isEmpty()) {
            broadcast(server, Component.translatable("message.yichederrpg.mai_lottery.draw_empty", data.currentDrawId())
                    .withStyle(ChatFormatting.GRAY));
            data.skipEmptyDraw(now, DRAW_INTERVAL_TICKS);
            return;
        }

        data.startDrawing(now + REVEAL_INTERVAL_TICKS, randomDrawNumbers());
        broadcast(server, Component.translatable(
                "message.yichederrpg.mai_lottery.draw_start",
                data.currentDrawId()
        ).withStyle(ChatFormatting.GOLD));
    }

    private static void tickDrawing(MinecraftServer server, MaiLotterySavedData data, long now) {
        if (data.revealIndex() >= PICKS_PER_TICKET || data.drawNumbers().size() < PICKS_PER_TICKET) {
            finishDraw(server, data, now);
            return;
        }
        if (now < data.nextRevealGameTime()) {
            return;
        }

        int index = data.revealIndex() + 1;
        int number = data.revealNext(now + REVEAL_INTERVAL_TICKS);
        broadcast(server, Component.translatable(
                "message.yichederrpg.mai_lottery.reveal",
                data.currentDrawId(),
                index,
                number
        ).withStyle(ChatFormatting.YELLOW));

        if (data.revealIndex() >= PICKS_PER_TICKET) {
            finishDraw(server, data, now);
        }
    }

    private static void finishDraw(MinecraftServer server, MaiLotterySavedData data, long now) {
        List<Integer> winningNumbers = new ArrayList<>(data.revealedNumbers());
        Set<Integer> winningSet = new HashSet<>(winningNumbers);
        broadcast(server, Component.translatable(
                "message.yichederrpg.mai_lottery.draw_done",
                data.currentDrawId(),
                formatNumbers(winningNumbers)
        ).withStyle(ChatFormatting.GOLD));

        int bestHits = 0;
        List<String> bestPlayers = new ArrayList<>();
        for (MaiLotterySavedData.Entry entry : data.entries()) {
            int hits = countHits(entry.numbers(), winningSet);
            data.addResult(new MaiLotterySavedData.Result(
                    entry.ticketId(),
                    entry.playerId(),
                    entry.playerName(),
                    entry.drawId(),
                    List.copyOf(entry.numbers()),
                    List.copyOf(winningNumbers),
                    hits,
                    false
            ));
            ServerPlayer online = server.getPlayerList().getPlayer(entry.playerId());
            if (online != null) {
                refreshPlayerTickets(online, entry.ticketId());
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(online, Component.translatable(
                        "message.yichederrpg.mai_lottery.personal_result",
                        entry.drawId(),
                        hits
                ), false);
            }
            if (hits > bestHits) {
                bestHits = hits;
                bestPlayers.clear();
                bestPlayers.add(entry.playerName());
            } else if (hits == bestHits && hits > 0 && !bestPlayers.contains(entry.playerName())) {
                bestPlayers.add(entry.playerName());
            }
        }

        if (bestHits > 0) {
            broadcast(server, Component.translatable(
                    "message.yichederrpg.mai_lottery.best_result",
                    bestHits,
                    String.join(", ", bestPlayers)
            ).withStyle(ChatFormatting.GREEN));
        } else {
            broadcast(server, Component.translatable("message.yichederrpg.mai_lottery.no_winner")
                    .withStyle(ChatFormatting.GRAY));
        }

        data.finishAndScheduleNext(now, DRAW_INTERVAL_TICKS);
    }

    private static ItemStack createReceipt(String ticketId, int drawId, List<Integer> numbers) {
        ItemStack stack = new ItemStack(ModItems.MAI_LOTTERY.get());
        RpgItemDataBridge.set(stack, ModDataComponents.LOTTERY_TICKET_ID, ticketId);
        RpgItemDataBridge.set(stack, ModDataComponents.LOTTERY_DRAW_ID, drawId);
        RpgItemDataBridge.set(stack, ModDataComponents.LOTTERY_NUMBERS, List.copyOf(numbers));
        RpgItemDataBridge.set(stack, ModDataComponents.LOTTERY_CLOSED, false);
        stack.set(DataComponents.CUSTOM_NAME, Component.translatable("item.yichederrpg.mai_lottery.registered")
                .withStyle(ChatFormatting.GOLD));
        return stack;
    }

    private static List<Integer> randomDrawNumbers() {
        List<Integer> pool = IntStream.rangeClosed(MIN_NUMBER, MAX_NUMBER)
                .boxed()
                .collect(Collectors.toCollection(ArrayList::new));
        Collections.shuffle(pool);
        return new ArrayList<>(pool.subList(0, PICKS_PER_TICKET));
    }

    private static int countHits(List<Integer> numbers, Set<Integer> winningNumbers) {
        int hits = 0;
        for (int number : numbers) {
            if (winningNumbers.contains(number)) {
                hits++;
            }
        }
        return hits;
    }

    private static List<Integer> normalize(List<Integer> numbers) {
        TreeSet<Integer> normalized = new TreeSet<>();
        for (int number : numbers) {
            if (number < MIN_NUMBER || number > MAX_NUMBER) {
                return List.of();
            }
            normalized.add(number);
        }
        return new ArrayList<>(normalized);
    }

    private static List<ItemStack> rewardsForHits(int hits) {
        List<ItemStack> rewards = new ArrayList<>();
        if (hits >= 10) {
            rewards.add(new ItemStack(ModItems.REFINE_STONE_LEGENDARY.get(), 8));
            rewards.add(new ItemStack(ModItems.PROTECTION_SCROLL.get(), 10));
            rewards.add(new ItemStack(ModItems.BLESSING_SCROLL.get(), 6));
            rewards.add(new ItemStack(ModItems.POTENTIAL_CUBE_RADIANT.get(), 5));
            rewards.add(new ItemStack(ModItems.REPAIR_STONE.get(), 10));
            rewards.add(new ItemStack(ModItems.SELECT_SKILL_BOOK.get(), 2));
            rewards.add(new ItemStack(ModItems.SKILL_UPGRADE_POTION.get(), 5));
            rewards.add(new ItemStack(ModItems.RIFT_UNIDENTIFIED_ACCESSORY_BOX.get(), 5));
            rewards.add(new ItemStack(ModItems.RIFT_HUNTER_BOW_BOX.get(), 2));
        } else if (hits == 9) {
            rewards.add(new ItemStack(ModItems.REFINE_STONE_LEGENDARY.get(), 4));
            rewards.add(new ItemStack(ModItems.PROTECTION_SCROLL.get(), 6));
            rewards.add(new ItemStack(ModItems.BLESSING_SCROLL.get(), 3));
            rewards.add(new ItemStack(ModItems.POTENTIAL_CUBE_RADIANT.get(), 3));
            rewards.add(new ItemStack(ModItems.REPAIR_STONE.get(), 6));
            rewards.add(new ItemStack(ModItems.SELECT_SKILL_BOOK.get(), 1));
            rewards.add(new ItemStack(ModItems.SKILL_UPGRADE_POTION.get(), 3));
            rewards.add(new ItemStack(ModItems.RIFT_UNIDENTIFIED_ACCESSORY_BOX.get(), 3));
            rewards.add(new ItemStack(ModItems.RIFT_HUNTER_BOW_BOX.get(), 1));
        } else if (hits == 8) {
            rewards.add(new ItemStack(ModItems.REFINE_STONE_LEGENDARY.get(), 2));
            rewards.add(new ItemStack(ModItems.PROTECTION_SCROLL.get(), 4));
            rewards.add(new ItemStack(ModItems.BLESSING_SCROLL.get(), 2));
            rewards.add(new ItemStack(ModItems.POTENTIAL_CUBE_RADIANT.get(), 2));
            rewards.add(new ItemStack(ModItems.REPAIR_STONE.get(), 4));
            rewards.add(new ItemStack(ModItems.RIFT_UNIDENTIFIED_ACCESSORY_BOX.get(), 2));
        } else if (hits == 7) {
            rewards.add(new ItemStack(ModItems.REFINE_STONE_LEGENDARY.get(), 1));
            rewards.add(new ItemStack(ModItems.PROTECTION_SCROLL.get(), 3));
            rewards.add(new ItemStack(ModItems.BLESSING_SCROLL.get(), 1));
            rewards.add(new ItemStack(ModItems.POTENTIAL_CUBE_RADIANT.get(), 1));
            rewards.add(randomReward(
                    new ItemStack(ModItems.RIFT_UNIDENTIFIED_ACCESSORY_BOX.get(), 1),
                    new ItemStack(ModItems.RIFT_RING_ACCESSORY_BOX.get(), 1),
                    new ItemStack(ModItems.RIFT_NECKLACE_ACCESSORY_BOX.get(), 1)
            ));
        } else if (hits == 6) {
            rewards.add(new ItemStack(ModItems.REFINE_STONE_PREMIUM.get(), 4));
            rewards.add(new ItemStack(ModItems.PROTECTION_SCROLL.get(), 2));
            rewards.add(new ItemStack(ModItems.POTENTIAL_CUBE_ADVANCED.get(), 2));
            rewards.add(new ItemStack(ModItems.RIFT_UNIDENTIFIED_ACCESSORY_BOX.get(), 1));
        } else if (hits == 5) {
            rewards.add(new ItemStack(ModItems.REFINE_STONE_PREMIUM.get(), 2));
            rewards.add(new ItemStack(ModItems.PROTECTION_SCROLL.get(), 1));
            rewards.add(new ItemStack(ModItems.SUPPLY_TICKET.get(), 3));
        } else if (hits == 4) {
            rewards.add(new ItemStack(ModItems.REFINE_STONE_ADVANCED.get(), 2));
            rewards.add(new ItemStack(ModItems.REPAIR_STONE.get(), 1));
            rewards.add(new ItemStack(ModItems.SUPPLY_TICKET.get(), 1));
        } else if (hits == 3) {
            rewards.add(new ItemStack(ModItems.REFINE_STONE_NORMAL.get(), 5));
            rewards.add(new ItemStack(ModItems.SUPPLY_TICKET.get(), 1));
        }
        return rewards.stream()
                .filter(stack -> !stack.isEmpty())
                .toList();
    }

    private static ItemStack randomReward(ItemStack... choices) {
        if (choices.length == 0) {
            return ItemStack.EMPTY;
        }
        return choices[RANDOM.nextInt(choices.length)].copy();
    }

    private static boolean consumeBlankTicket(ServerPlayer player) {
        if (player.getAbilities().instabuild) {
            return true;
        }
        if (consumeBlankTicket(player.getInventory().getNonEquipmentItems())) {
            return true;
        }
        return consumeBlankTicket(java.util.List.of(player.getOffhandItem()));
    }

    private static boolean consumeBlankTicket(List<ItemStack> stacks) {
        for (ItemStack stack : stacks) {
            if (stack.is(ModItems.MAI_LOTTERY.get()) && !isRegistered(stack)) {
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }

    private static ItemStack findTicket(ServerPlayer player, String ticketId) {
        ItemStack stack = findTicket(player.getInventory().getNonEquipmentItems(), ticketId);
        if (!stack.isEmpty()) {
            return stack;
        }
        return findTicket(java.util.List.of(player.getOffhandItem()), ticketId);
    }

    private static void refreshPlayerTickets(ServerPlayer player, String ticketId) {
        MinecraftServer server = player.level().getServer();
        boolean changed = refreshPlayerTickets(player.getInventory().getNonEquipmentItems(), ticketId, server);
        changed |= refreshPlayerTickets(java.util.List.of(player.getOffhandItem()), ticketId, server);
        if (changed) {
            player.getInventory().setChanged();
            player.inventoryMenu.broadcastChanges();
        }
    }

    private static boolean refreshPlayerTickets(List<ItemStack> stacks, String ticketId, MinecraftServer server) {
        boolean changed = false;
        for (ItemStack stack : stacks) {
            if (isMatchingTicket(stack, ticketId)) {
                changed |= refreshReceipt(stack, server);
            }
        }
        return changed;
    }

    private static ItemStack findTicket(List<ItemStack> stacks, String ticketId) {
        for (ItemStack stack : stacks) {
            if (isMatchingTicket(stack, ticketId)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private static boolean hasTicket(ServerPlayer player, String ticketId) {
        return !findTicket(player, ticketId).isEmpty();
    }

    private static boolean removeTicket(ServerPlayer player, String ticketId) {
        if (removeTicket(player.getInventory().getNonEquipmentItems(), ticketId)) {
            return true;
        }
        return removeTicket(java.util.List.of(player.getOffhandItem()), ticketId);
    }

    private static boolean removeTicket(List<ItemStack> stacks, String ticketId) {
        for (ItemStack stack : stacks) {
            if (!isMatchingTicket(stack, ticketId)) {
                continue;
            }
            stack.shrink(1);
            return true;
        }
        return false;
    }

    private static boolean isMatchingTicket(ItemStack stack, String ticketId) {
        return !stack.isEmpty()
                && stack.is(ModItems.MAI_LOTTERY.get())
                && isRegistered(stack)
                && ticketId.equals(receiptTicketId(stack));
    }

    private static boolean canFitRewardsAfterRemovingTicket(ServerPlayer player, String ticketId, List<ItemStack> rewards) {
        List<ItemStack> simulatedSlots = copySlots(player.getInventory().getNonEquipmentItems());
        boolean removedFromMainInventory = removeTicket(simulatedSlots, ticketId);
        if (!removedFromMainInventory && findTicket(java.util.List.of(player.getOffhandItem()), ticketId).isEmpty()) {
            return false;
        }
        for (ItemStack reward : rewards) {
            if (!canInsert(simulatedSlots, reward.copy())) {
                return false;
            }
        }
        return true;
    }

    private static List<ItemStack> copySlots(List<ItemStack> slots) {
        List<ItemStack> copies = new ArrayList<>(slots.size());
        for (ItemStack stack : slots) {
            copies.add(stack.copy());
        }
        return copies;
    }

    private static boolean canInsert(List<ItemStack> slots, ItemStack stack) {
        if (stack.isEmpty()) {
            return true;
        }
        ItemStack remaining = stack.copy();
        for (ItemStack slot : slots) {
            if (!slot.isEmpty() && ItemStack.isSameItemSameComponents(slot, remaining)) {
                int room = slot.getMaxStackSize() - slot.getCount();
                if (room > 0) {
                    int moved = Math.min(room, remaining.getCount());
                    slot.grow(moved);
                    remaining.shrink(moved);
                    if (remaining.isEmpty()) {
                        return true;
                    }
                }
            }
        }
        for (int i = 0; i < slots.size(); i++) {
            if (!slots.get(i).isEmpty()) {
                continue;
            }
            int moved = Math.min(remaining.getCount(), remaining.getMaxStackSize());
            ItemStack placed = remaining.copy();
            placed.setCount(moved);
            slots.set(i, placed);
            remaining.shrink(moved);
            if (remaining.isEmpty()) {
                return true;
            }
        }
        return remaining.isEmpty();
    }

    private static void broadcast(MinecraftServer server, Component message) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, message, false);
        }
    }
}
