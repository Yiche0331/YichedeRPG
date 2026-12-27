package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.dimension.HubAnimalDockingManager;
import com.yichede.yichederrpg.dimension.HubIslandGenerator;
import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.dungeon.DungeonManager;
import com.yichede.yichederrpg.dungeon.DungeonSavedData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.fish.WaterAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

@SuppressWarnings({"null", "MissingNullability"})
public class AnimalTransportPassItem extends Item {
    public AnimalTransportPassItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (player.level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer serverPlayer) || !(player.level() instanceof ServerLevel sourceLevel)) {
            return InteractionResult.PASS;
        }
        Optional<DungeonSavedData.InstanceInfo> dungeonInstance = Optional.empty();
        if (sourceLevel.dimension() != Level.OVERWORLD) {
            if (!ModDimensions.isDungeon(sourceLevel)) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(serverPlayer, Component.translatable("message.yichederrpg.animal_transport_pass.overworld_only"), true);
                return InteractionResult.CONSUME;
            }
            dungeonInstance = DungeonManager.findInstanceAt(sourceLevel, target.blockPosition());
            if (dungeonInstance.isEmpty()) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(serverPlayer, Component.translatable("message.yichederrpg.animal_transport_pass.no_dungeon_instance"), true);
                return InteractionResult.CONSUME;
            }
            if (dungeonInstance.get().animalTransportUsed()) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(serverPlayer, Component.translatable("message.yichederrpg.animal_transport_pass.dungeon_already_used"), true);
                return InteractionResult.CONSUME;
            }
        }
        if (!isEligibleTarget(target)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(serverPlayer, Component.translatable("message.yichederrpg.animal_transport_pass.invalid_target"), true);
            return InteractionResult.CONSUME;
        }
        if (HubAnimalDockingManager.isTransporting(target)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(serverPlayer, Component.translatable("message.yichederrpg.animal_transport_pass.already_transporting"), true);
            return InteractionResult.CONSUME;
        }

        MinecraftServer server = sourceLevel.getServer();
        ServerLevel hubLevel = server.getLevel(ModDimensions.RPG_HUB_LEVEL);
        if (hubLevel == null) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(serverPlayer, Component.translatable("message.yichederrpg.animal_transport_pass.no_hub"), true);
            return InteractionResult.CONSUME;
        }

        if (!HubIslandGenerator.ensureIslandExists(hubLevel)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(serverPlayer,
                    Component.translatable(
                            "message.yichederrpg.hub_initializing",
                            HubIslandGenerator.generationProgressPercent(server)),
                    true);
            return InteractionResult.CONSUME;
        }
        Optional<net.minecraft.core.BlockPos> anchor = HubAnimalDockingManager.selectRandomAnchor(hubLevel, hubLevel.getRandom());
        if (anchor.isEmpty()) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(serverPlayer, Component.translatable("message.yichederrpg.animal_transport_pass.no_anchor"), true);
            return InteractionResult.CONSUME;
        }

        if (!serverPlayer.getAbilities().instabuild) {
            stack.shrink(1);
        }
        dungeonInstance.ifPresent(info -> DungeonSavedData.get(sourceLevel).markAnimalTransportUsed(info.uuid()));
        HubAnimalDockingManager.beginTransport(serverPlayer, target, anchor.get());
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(serverPlayer, Component.translatable("message.yichederrpg.animal_transport_pass.started", target.getDisplayName()), true);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.yichederrpg.animal_transport_pass.line1").withStyle(ChatFormatting.AQUA));
        tooltip.accept(Component.translatable("tooltip.yichederrpg.animal_transport_pass.line2").withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.yichederrpg.animal_transport_pass.line3").withStyle(ChatFormatting.DARK_GRAY));
    }

    private static boolean isEligibleTarget(LivingEntity target) {
        if (!(target instanceof Mob)) {
            return false;
        }
        if (target instanceof Player
                || target instanceof ArmorStand
                || target instanceof Enemy
                || target instanceof AbstractVillager
                || target instanceof AbstractGolem) {
            return false;
        }
        if (target.getPersistentData().contains("yichederrpg:npc_type")) {
            return false;
        }
        if (RPGSystemAPI.getMonsterAPI().map(api -> api.isRPGMonster(target) || api.isBoss(target)).orElse(false)) {
            return false;
        }
        return target instanceof Animal || target instanceof WaterAnimal || target instanceof AmbientCreature;
    }
}
