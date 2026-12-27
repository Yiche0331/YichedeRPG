package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.alchemy.AlchemyEffectManager;
import com.yichede.yichederrpg.alchemy.AlchemyPillCategory;
import com.yichede.yichederrpg.alchemy.AlchemyPillTier;
import com.yichede.yichederrpg.alchemy.AlchemyPillType;
import com.yichede.yichederrpg.alchemy.AlchemyQuality;
import com.yichede.yichederrpg.quest.SpiritVeinMainQuestManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

@SuppressWarnings({"null", "MissingNullability"})
public class AlchemyPillItem extends Item {
    private final AlchemyPillType type;

    public AlchemyPillItem(AlchemyPillType type, Properties properties) {
        super(properties);
        this.type = type;
    }

    public AlchemyPillType type() {
        return type;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.empty()
                .append(qualityName(stack))
                .append(" ")
                .append(Component.translatable(pillNameKey()))
                .withStyle(AlchemyQuality.color(stack));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            if (AlchemyEffectManager.isOnCooldown(player, type)) {
                long seconds = (AlchemyEffectManager.cooldownRemaining(player, type) + 19L) / 20L;
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(
                                "message.yichederrpg.alchemy_pill.cooldown",
                                Component.translatable(pillNameKey()),
                                seconds
                        )
                        .withStyle(ChatFormatting.RED), true);
                return InteractionResult.FAIL;
            }
        }
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide() && entity instanceof Player player) {
            AlchemyEffectManager.applyPill(player, type, AlchemyQuality.multiplier(stack));
            if (player instanceof ServerPlayer serverPlayer) {
                SpiritVeinMainQuestManager.recordAlchemyPillUsed(serverPlayer);
            }
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            if (type.cooldownTicks() > 0) {
                player.getCooldowns().addCooldown(stack, type.cooldownTicks());
            }
        }
        return stack;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 32;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.EAT;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        double multiplier = AlchemyQuality.multiplier(stack);
        tooltip.accept(Component.translatable(summaryKey()).withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable(
                "tooltip.yichederrpg.alchemy_pill.quality",
                qualityName(stack),
                formatDecimal(multiplier)
        ).withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable(
                "tooltip.yichederrpg.alchemy_pill.tier",
                tierName(type.tier())
        ).withStyle(type.tier().color()));
        tooltip.accept(Component.translatable(
                "tooltip.yichederrpg.alchemy_pill.category",
                categoryName(type.category())
        ).withStyle(ChatFormatting.DARK_AQUA));
        if (type.hasDuration()) {
            tooltip.accept(Component.translatable(
                    "tooltip.yichederrpg.alchemy_pill.duration",
                    formatDuration(type.durationTicks(multiplier))
            ).withStyle(ChatFormatting.BLUE));
        } else {
            tooltip.accept(Component.translatable("tooltip.yichederrpg.alchemy_pill.instant").withStyle(ChatFormatting.BLUE));
        }
        if (type.cooldownTicks() > 0) {
            tooltip.accept(Component.translatable(
                    "tooltip.yichederrpg.alchemy_pill.cooldown",
                    formatDuration(type.cooldownTicks())
            ).withStyle(ChatFormatting.RED));
        } else {
            tooltip.accept(Component.translatable("tooltip.yichederrpg.alchemy_pill.no_cooldown").withStyle(ChatFormatting.GREEN));
        }

        tooltip.accept(Component.translatable("tooltip.yichederrpg.alchemy_pill.effect_header").withStyle(ChatFormatting.GOLD));
        addDetailedEffectLines(tooltip, multiplier);
        if (type.hasDuration()) {
            tooltip.accept(Component.translatable("tooltip.yichederrpg.alchemy_pill.same_pill_rule")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    private void addDetailedEffectLines(Consumer<Component> tooltip, double multiplier) {
        switch (type) {
            case REJUVENATION -> addLine(tooltip, "tooltip.yichederrpg.alchemy_pill.detail.rejuvenation_pill",
                    percent(25.0D * multiplier), formatDecimal(30.0D * multiplier));
            case MANA_RETURN -> addLine(tooltip, "tooltip.yichederrpg.alchemy_pill.detail.mana_return_pill",
                    percent(30.0D * multiplier), formatDecimal(30.0D * multiplier));
            case VIGOR_RETURN -> addLine(tooltip, "tooltip.yichederrpg.alchemy_pill.detail.vigor_return_pill",
                    percent(30.0D * multiplier), formatDecimal(30.0D * multiplier));
            case CLEANSING -> {
                addLine(tooltip, "tooltip.yichederrpg.alchemy_pill.detail.cleansing_pill.1");
                addLine(tooltip, "tooltip.yichederrpg.alchemy_pill.detail.cleansing_pill.2");
            }
            case SPIRIT_GATHERING -> addLine(tooltip, "tooltip.yichederrpg.alchemy_pill.detail.spirit_gathering_pill",
                    percent(20.0D * multiplier));
            case MIND_FOCUS -> addLine(tooltip, "tooltip.yichederrpg.alchemy_pill.detail.mind_focus_pill",
                    percent(20.0D * multiplier));
            case BODY_TEMPERING -> addLine(tooltip, "tooltip.yichederrpg.alchemy_pill.detail.body_tempering_pill",
                    percent(10.0D * multiplier));
            case GALE -> addLine(tooltip, "tooltip.yichederrpg.alchemy_pill.detail.gale_pill",
                    formatDecimal(10.0D * multiplier), formatDecimal(8.0D * multiplier));
            case FIRE_WARD -> addLine(tooltip, "tooltip.yichederrpg.alchemy_pill.detail.fire_ward_pill");
            case WATER_WARD -> addLine(tooltip, "tooltip.yichederrpg.alchemy_pill.detail.water_ward_pill");
            case BARRIER_BREAKING -> addLine(tooltip, "tooltip.yichederrpg.alchemy_pill.detail.barrier_breaking_pill",
                    formatDecimal(8.0D * multiplier));
            case MERIDIAN_GUARD -> addLine(tooltip, "tooltip.yichederrpg.alchemy_pill.detail.meridian_guard_pill",
                    percent(Math.min(60.0D, 12.0D * multiplier)));
            case MYSTIC_ORIGIN -> addLine(tooltip, "tooltip.yichederrpg.alchemy_pill.detail.mystic_origin_pill",
                    percent(5.0D * multiplier));
            case NINE_TURN_REVIVAL -> addLine(tooltip, "tooltip.yichederrpg.alchemy_pill.detail.nine_turn_revival_pill",
                    percent(25.0D * multiplier));
        }
    }

    private void addLine(Consumer<Component> tooltip, String key, Object... args) {
        tooltip.accept(Component.translatable(key, args).withStyle(ChatFormatting.GRAY));
    }

    private String pillNameKey() {
        return "effect.yichederrpg." + type.id();
    }

    private String summaryKey() {
        return "tooltip.yichederrpg.alchemy_pill.summary." + type.id();
    }

    private static Component qualityName(ItemStack stack) {
        int pattern = AlchemyQuality.pattern(stack);
        if (pattern > 0) {
            return Component.translatable("alchemy.yichederrpg.quality.pattern", pattern);
        }
        return switch (AlchemyQuality.quality(stack)) {
            case AlchemyQuality.GOOD -> Component.translatable("alchemy.yichederrpg.quality.good");
            case AlchemyQuality.SUPERIOR -> Component.translatable("alchemy.yichederrpg.quality.superior");
            case AlchemyQuality.PEERLESS -> Component.translatable("alchemy.yichederrpg.quality.peerless");
            default -> Component.translatable("alchemy.yichederrpg.quality.mortal");
        };
    }

    private static Component tierName(AlchemyPillTier tier) {
        return switch (tier) {
            case LOW -> Component.translatable("alchemy.yichederrpg.tier.low");
            case MID -> Component.translatable("alchemy.yichederrpg.tier.mid");
            case HIGH -> Component.translatable("alchemy.yichederrpg.tier.high");
            case LEGENDARY -> Component.translatable("alchemy.yichederrpg.tier.legendary");
        };
    }

    private static Component categoryName(AlchemyPillCategory category) {
        return switch (category) {
            case RECOVERY -> Component.translatable("alchemy.yichederrpg.category.recovery");
            case CLEANSE -> Component.translatable("alchemy.yichederrpg.category.cleanse");
            case EXPERIENCE -> Component.translatable("alchemy.yichederrpg.category.experience");
            case BUFF -> Component.translatable("alchemy.yichederrpg.category.buff");
            case SURVIVAL -> Component.translatable("alchemy.yichederrpg.category.survival");
            case LIFE_SAVING -> Component.translatable("alchemy.yichederrpg.category.life_saving");
        };
    }

    private static Component formatDuration(int ticks) {
        int seconds = Math.max(1, (ticks + 19) / 20);
        int minutes = seconds / 60;
        int remainSeconds = seconds % 60;
        if (minutes > 0) {
            return Component.translatable("tooltip.yichederrpg.alchemy_pill.time.minutes_seconds", minutes, remainSeconds);
        }
        return Component.translatable("tooltip.yichederrpg.alchemy_pill.time.seconds", seconds);
    }

    private static String percent(double value) {
        return formatDecimal(value);
    }

    private static String formatDecimal(double value) {
        String text = String.format(Locale.ROOT, "%.2f", value);
        while (text.contains(".") && text.endsWith("0")) {
            text = text.substring(0, text.length() - 1);
        }
        if (text.endsWith(".")) {
            text = text.substring(0, text.length() - 1);
        }
        return text;
    }
}
