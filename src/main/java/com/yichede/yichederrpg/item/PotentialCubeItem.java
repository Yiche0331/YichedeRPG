package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.equipment.potential.PotentialCubeType;
import com.yichede.yichederrpg.menu.PotentialCubeMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public class PotentialCubeItem extends Item {
    private final PotentialCubeType type;

    public PotentialCubeItem(PotentialCubeType type, Properties properties) {
        super(properties);
        this.type = type;
    }

    public PotentialCubeType type() {
        return type;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(new SimpleMenuProvider(
                    (id, inventory, p) -> new PotentialCubeMenu(id, inventory),
                    Component.translatable("container.yichederrpg.potential_cube")
            ));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipConsumer, TooltipFlag flag) {
        List<Component> tooltip = com.yichede.yichederrpg.util.TooltipListAdapter.wrap(tooltipConsumer);
        tooltip.add(Component.translatable("tooltip.yichederrpg.potential_cube.use").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(
                "tooltip.yichederrpg.potential_cube.max_tier",
                Component.translatable("potential_tier.yichederrpg." + switch (type.maxTier()) {
                    case 1 -> "rare";
                    case 2 -> "epic";
                    case 3 -> "legendary";
                    default -> "common";
                })
        ).withStyle(type.color()));
    }
}
