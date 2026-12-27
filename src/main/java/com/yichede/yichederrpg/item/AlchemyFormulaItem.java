package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.alchemy.AlchemyRecipe;
import com.yichede.yichederrpg.alchemy.AlchemyRecipeRegistry;
import com.yichede.yichederrpg.alchemy.AlchemyPillType;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.util.PlayerRewardDelivery;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

@SuppressWarnings({"null", "MissingNullability"})
public class AlchemyFormulaItem extends Item {
    private final AlchemyPillType type;

    public AlchemyFormulaItem(AlchemyPillType type, Properties properties) {
        super(properties);
        this.type = type;
    }

    public AlchemyPillType type() {
        return type;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.literal("丹方：" + type.displayName()).withStyle(type.tier().color());
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            int fragments = fragmentReturnCount(stack);
            ItemStack fragmentStack = new ItemStack(ModItems.ALCHEMY_FORMULA_FRAGMENT.get(), fragments);
            PlayerRewardDelivery.giveOrDrop(player, fragmentStack);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8F, 0.85F);
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("\u5df2\u62c6\u89e3\u4e39\u65b9\uff0c\u7372\u5f97 \u4e39\u65b9\u6b98\u9801 x" + fragments + "\u3002"), true);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.literal("放入丹爐後指定煉製目標。").withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.literal("效果：" + type.shortDescription()).withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.literal("品階：" + type.tier().displayName()).withStyle(type.tier().color()));
        AlchemyRecipeRegistry.get(type).ifPresent(recipe -> {
            tooltip.accept(Component.literal("所需材料：").withStyle(ChatFormatting.GOLD));
            for (AlchemyRecipe.Entry entry : recipe.ingredients()) {
                tooltip.accept(Component.literal(" - ")
                        .withStyle(ChatFormatting.GRAY)
                        .append(new ItemStack(entry.item()).getHoverName())
                        .append(Component.literal(" x" + entry.count()).withStyle(ChatFormatting.GRAY)));
            }
            tooltip.accept(Component.literal("基礎時間：約 " + recipe.baseTicks() / 20 + " 秒")
                    .withStyle(ChatFormatting.DARK_GRAY));
        });
        Optional<AlchemyRecipe> recipe = AlchemyRecipeRegistry.get(type);
        if (recipe.isEmpty()) {
            tooltip.accept(Component.literal("尚未登錄煉製材料。").withStyle(ChatFormatting.RED));
        }
        tooltip.accept(Component.literal("有耐久，破損後不可修復。").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.accept(Component.literal("蹲下右鍵可拆解成丹方殘頁。").withStyle(ChatFormatting.DARK_GRAY));
    }

    private int fragmentReturnCount(ItemStack stack) {
        int base = switch (type.tier()) {
            case LOW -> 2;
            case MID -> 4;
            case HIGH -> 8;
            case LEGENDARY -> 16;
        };
        if (!stack.isDamageableItem() || stack.getMaxDamage() <= 0) {
            return base;
        }
        int remainingUses = Math.max(1, stack.getMaxDamage() - stack.getDamageValue());
        return Math.max(1, (int) Math.ceil(base * remainingUses / (double) stack.getMaxDamage()));
    }
}
