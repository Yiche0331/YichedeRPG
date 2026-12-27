package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.resource.IResourceAPI;
import com.yichede.yichederrpg.network.packet.SyncResourcesPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;

import java.util.List;

@SuppressWarnings({"null", "MissingNullability"})
public class ResourcePotionItem extends Item {
    private final ResourceType type;
    private final double restoreRatio;
    private final double minimumRestore;

    public ResourcePotionItem(ResourceType type, double restoreRatio, double minimumRestore, Properties properties) {
        super(properties);
        this.type = type;
        this.restoreRatio = restoreRatio;
        this.minimumRestore = minimumRestore;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide() && entity instanceof Player player) {
            boolean restored = RPGSystemAPI.getResourceAPI()
                    .map(api -> {
                        restore(api, player);
                        syncResources(api, player);
                        return true;
                    })
                    .orElse(false);

            if (restored && !player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return stack;
    }

    private void restore(IResourceAPI api, Player player) {
        switch (type) {
            case HEALTH -> api.heal(player, amount(api.getMaxHealth(player)));
            case MANA -> api.restoreMana(player, amount(api.getMaxMana(player)));
            case STAMINA -> api.restoreStamina(player, amount(api.getMaxStamina(player)));
        }
    }

    private double amount(double maxValue) {
        return Math.max(minimumRestore, maxValue * restoreRatio);
    }

    private void syncResources(IResourceAPI api, Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.connection.send(new ClientboundCustomPayloadPacket(
                    new SyncResourcesPacket(
                            api.getCurrentMana(player),
                            api.getMaxMana(player),
                            api.getCurrentStamina(player),
                            api.getMaxStamina(player)
                    )
            ));
        }
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 32;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.DRINK;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipConsumer, TooltipFlag tooltipFlag) {
        List<Component> tooltip = com.yichede.yichederrpg.util.TooltipListAdapter.wrap(tooltipConsumer);
        tooltip.add(Component.translatable(type.tooltipKey()).withStyle(type.color));
        tooltip.add(Component.translatable("tooltip.yichederrpg.consumed_on_use").withStyle(ChatFormatting.GRAY));
    }

    public enum ResourceType {
        HEALTH("health", ChatFormatting.RED),
        MANA("mana", ChatFormatting.BLUE),
        STAMINA("stamina", ChatFormatting.YELLOW);

        private final String key;
        private final ChatFormatting color;

        ResourceType(String key, ChatFormatting color) {
            this.key = key;
            this.color = color;
        }

        public String tooltipKey() {
            return "tooltip.yichederrpg.resource_potion." + key;
        }
    }
}
