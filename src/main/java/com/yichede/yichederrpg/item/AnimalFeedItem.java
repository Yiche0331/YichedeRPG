package com.yichede.yichederrpg.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.List;
import java.util.function.Consumer;

@SuppressWarnings({"null", "MissingNullability"})
public class AnimalFeedItem extends Item {
    private static final int BABY_GROWTH_SECONDS = 60;

    public AnimalFeedItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof AgeableMob ageable)) {
            return InteractionResult.PASS;
        }
        if (player.level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        boolean used = false;
        if (ageable.isBaby()) {
            ageable.ageUp(BABY_GROWTH_SECONDS, true);
            used = true;
        } else if (target instanceof Animal animal && animal.canFallInLove()) {
            animal.setInLove(player);
            used = true;
        }

        if (!used) {
            return InteractionResult.PASS;
        }

        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        if (target.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                    ParticleTypes.HAPPY_VILLAGER,
                    target.getX(),
                    target.getY() + target.getBbHeight() * 0.6,
                    target.getZ(),
                    8,
                    0.25,
                    0.25,
                    0.25,
                    0.02
            );
            serverLevel.playSound(null, target.blockPosition(), SoundEvents.GENERIC_EAT.value(), SoundSource.NEUTRAL, 0.8F, 1.1F);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.yichederrpg.animal_feed.line1").withStyle(ChatFormatting.GREEN));
        tooltip.accept(Component.translatable("tooltip.yichederrpg.animal_feed.line2").withStyle(ChatFormatting.GRAY));
    }
}
