package com.yichede.yichederrpg.item;

import java.util.List;
import java.util.Locale;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

@SuppressWarnings({"null", "MissingNullability"})
public class MetalArrowItem extends ArrowItem {
    public static final String ARROW_ATTACK_BONUS_TAG = "yichederrpg:metal_arrow_attack_bonus";

    private final double attackBonus;

    public MetalArrowItem(double attackBonus, Properties properties) {
        super(properties);
        this.attackBonus = attackBonus;
    }

    public double getAttackBonus() {
        return attackBonus;
    }

    @Override
    public AbstractArrow createArrow(Level level, ItemStack ammo, LivingEntity shooter, ItemStack weapon) {
        Arrow arrow = new Arrow(level, shooter, ammo.copyWithCount(1), weapon.copy());
        applyAttackBonus(arrow);
        return arrow;
    }

    @Override
    public Projectile asProjectile(Level level, Position pos, ItemStack stack, Direction direction) {
        Arrow arrow = new Arrow(level, pos.x(), pos.y(), pos.z(), stack.copyWithCount(1), ItemStack.EMPTY);
        arrow.pickup = AbstractArrow.Pickup.ALLOWED;
        applyAttackBonus(arrow);
        return arrow;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipConsumer, TooltipFlag tooltipFlag) {
        List<Component> tooltip = com.yichede.yichederrpg.util.TooltipListAdapter.wrap(tooltipConsumer);
        tooltip.add(Component.translatable("tooltip.yichederrpg.metal_arrow.attack", formatBonus()).withStyle(ChatFormatting.RED));
        tooltip.add(Component.translatable("tooltip.yichederrpg.metal_arrow.bow_only").withStyle(ChatFormatting.GRAY));
    }

    private void applyAttackBonus(AbstractArrow arrow) {
        if (attackBonus > 0.0) {
            arrow.getPersistentData().putDouble(ARROW_ATTACK_BONUS_TAG, attackBonus);
        }
    }

    private String formatBonus() {
        if (attackBonus == Math.rint(attackBonus)) {
            return Integer.toString((int) attackBonus);
        }
        return String.format(Locale.ROOT, "%.1f", attackBonus);
    }
}
