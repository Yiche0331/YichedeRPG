package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.dimension.TeleportManager;
import com.yichede.yichederrpg.fivedomain.FiveDomainBossManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

@SuppressWarnings({"null", "MissingNullability"})
public class TeleportBookItem extends Item {
    
    private static final int COOLDOWN_TICKS = 20; // 1 second
    
    public TeleportBookItem(Properties properties) {
        super(properties);
    }
    
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        
        // 檢查冷卻
        if (player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.FAIL;
        }
        
        if (player instanceof ServerPlayer serverPlayer) {
            if (ModDimensions.isNestSpace(level)) {
                if (FiveDomainBossManager.returnToEntrance(serverPlayer)) {
                    player.getCooldowns().addCooldown(stack, COOLDOWN_TICKS);
                    return InteractionResult.SUCCESS;
                }
                if (FiveDomainBossManager.isInFiveDomainArena(serverPlayer)) {
                    TeleportManager.teleportToRPGHub(serverPlayer);
                    com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, net.minecraft.network.chat.Component.literal("五域返回點遺失，已將你安全傳回 RPG Hub。"), true);
                    player.getCooldowns().addCooldown(stack, COOLDOWN_TICKS);
                    return InteractionResult.SUCCESS;
                }
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, net.minecraft.network.chat.Component.literal("怪物巢穴內無法使用傳送書。"), true);
                return InteractionResult.FAIL;
            }

            // 根據當前維度決定傳送目標
            if (level.dimension() == Level.OVERWORLD || level.dimension() == Level.NETHER || level.dimension() == Level.END) {
                // 從主世界/地獄/末地傳送到 RPG Hub
                TeleportManager.teleportToRPGHub(serverPlayer);
            } else if (level.dimension() == ModDimensions.RPG_HUB_LEVEL) {
                // 從 RPG Hub 返回先前的主世界位置，若無紀錄則回重生點
                if (!TeleportManager.returnToSavedOverworld(serverPlayer)) {
                    TeleportManager.returnToOverworld(serverPlayer, true);
                }
            } else if (level.dimension().equals(ModDimensions.DUNGEON_ANCIENT_CAVE_LEVEL)) {
                TeleportManager.returnDungeonPlayerToLastOverworldPosition(serverPlayer);
            } else if (ModDimensions.isRPGDimension(level) && level.dimension() != ModDimensions.RPG_HUB_LEVEL) {
                // 從任何 RPG 副本返回 RPG Hub
                TeleportManager.teleportToRPGHub(serverPlayer);
            }
            
            // 添加冷卻
            player.getCooldowns().addCooldown(stack, COOLDOWN_TICKS);
        }
        
        return InteractionResult.SUCCESS;
    }
    
}
