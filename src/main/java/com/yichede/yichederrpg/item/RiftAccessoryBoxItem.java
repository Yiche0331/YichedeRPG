package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.util.PlayerRewardDelivery;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;

@SuppressWarnings({"null", "MissingNullability"})
public class RiftAccessoryBoxItem extends Item {
    private final BoxType boxType;

    public RiftAccessoryBoxItem(BoxType boxType, Properties properties) {
        super(properties);
        this.boxType = boxType;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.FAIL;
        }

        ItemStack reward = createRandomAccessory(boxType, new Random(serverPlayer.getRandom().nextLong()));
        if (reward.isEmpty()) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(serverPlayer, Component.translatable(
                    "message.yichederrpg.rift_accessory_box.empty_pool"
            ).withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }

        boolean consumesBox = !serverPlayer.getAbilities().instabuild;
        boolean replacesHeldStack = consumesBox && stack.getCount() == 1;
        if (replacesHeldStack) {
            serverPlayer.setItemInHand(hand, reward.copy());
        } else {
            if (consumesBox) {
                stack.shrink(1);
            }
            PlayerRewardDelivery.giveOrDrop(serverPlayer, reward);
        }
        serverPlayer.getInventory().setChanged();
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(serverPlayer, Component.translatable(
                "message.yichederrpg.rift_accessory_box.opened",
                reward.getHoverName()
        ).withStyle(ChatFormatting.GOLD), true);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipConsumer, TooltipFlag flag) {
        List<Component> tooltip = com.yichede.yichederrpg.util.TooltipListAdapter.wrap(tooltipConsumer);
        tooltip.add(Component.translatable("tooltip.yichederrpg.rift_accessory_box.use").withStyle(ChatFormatting.DARK_PURPLE));
        tooltip.add(Component.translatable(boxType.tooltipKey()).withStyle(ChatFormatting.GRAY));
    }

    public static ItemStack createRandomAccessory(BoxType boxType, Random random) {
        List<Supplier<? extends Item>> candidates = accessoryPool(boxType);
        if (candidates.isEmpty()) {
            return ItemStack.EMPTY;
        }
        return new ItemStack(candidates.get(random.nextInt(candidates.size())).get());
    }

    private static List<Supplier<? extends Item>> accessoryPool(BoxType boxType) {
        return switch (boxType) {
            case RING -> ringPool();
            case NECKLACE -> necklacePool();
            case UNIDENTIFIED -> {
                List<Supplier<? extends Item>> all = new ArrayList<>();
                all.addAll(ringPool());
                all.addAll(necklacePool());
                yield all;
            }
        };
    }

    private static List<Supplier<? extends Item>> ringPool() {
        return List.of(
                ModItems.STAR_GUARD_RING,
                ModItems.FLAME_CONQUEROR_RING,
                ModItems.FROSTMOON_ARCANA_RING,
                ModItems.WINDPIERCER_RING,
                ModItems.ABYSS_SIPHON_RING,
                ModItems.WANDERER_LUCK_RING,
                ModItems.ARCANE_CIRCUIT_RING,
                ModItems.WARBREAKER_RING
        );
    }

    private static List<Supplier<? extends Item>> necklacePool() {
        return List.of(
                ModItems.STAR_GUARD_NECKLACE,
                ModItems.FLAME_CONQUEROR_NECKLACE,
                ModItems.FROSTMOON_ARCANA_NECKLACE,
                ModItems.WINDPIERCER_NECKLACE,
                ModItems.ABYSS_SIPHON_NECKLACE,
                ModItems.WANDERER_LUCK_NECKLACE,
                ModItems.STEELHEART_NECKLACE,
                ModItems.TIMESAND_NECKLACE
        );
    }

    public enum BoxType {
        UNIDENTIFIED("tooltip.yichederrpg.rift_accessory_box.unidentified"),
        RING("tooltip.yichederrpg.rift_accessory_box.ring"),
        NECKLACE("tooltip.yichederrpg.rift_accessory_box.necklace");

        private final String tooltipKey;

        BoxType(String tooltipKey) {
            this.tooltipKey = tooltipKey;
        }

        public String tooltipKey() {
            return tooltipKey;
        }
    }
}
