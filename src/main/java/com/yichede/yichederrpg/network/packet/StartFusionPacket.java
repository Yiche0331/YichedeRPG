package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.equipment.ElytraFusionHelper;
import com.yichede.yichederrpg.menu.RefineMasterMenu;
import com.yichede.yichederrpg.network.ModNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record StartFusionPacket() implements CustomPacketPayload {

    private static final double SUCCESS_CHANCE = 0.80D;
    private static final double FAILURE_DURABILITY_LOSS = 0.20D;

    public static final Type<StartFusionPacket> TYPE = new Type<>(ModNetworking.id("start_fusion"));

    public static final StreamCodec<FriendlyByteBuf, StartFusionPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public StartFusionPacket decode(FriendlyByteBuf buf) {
            return new StartFusionPacket();
        }

        @Override
        public void encode(FriendlyByteBuf buf, StartFusionPacket packet) {
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(StartFusionPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!(player.containerMenu instanceof RefineMasterMenu menu)) {
                return;
            }

            ItemStack armor = menu.getEquipmentStack();
            ItemStack elytra = menu.getFusionElytraStack();
            if (!ElytraFusionHelper.isFusionTarget(armor)) {
                fail(menu, player, "message.yichederrpg.fusion_missing_armor");
                return;
            }
            if (ElytraFusionHelper.isFused(armor)) {
                fail(menu, player, "message.yichederrpg.fusion_already_fused");
                return;
            }
            if (elytra.isEmpty() || !elytra.is(Items.ELYTRA)) {
                fail(menu, player, "message.yichederrpg.fusion_missing_elytra");
                return;
            }

            boolean success = player.getRandom().nextDouble() < SUCCESS_CHANCE;
            menu.consumeFusionElytra();
            if (success) {
                ElytraFusionHelper.markFused(armor);
                menu.setLastResult(RefineMasterMenu.RESULT_SUCCESS, 0);
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("fusion.yichederrpg.success"), true);
            } else {
                damageArmor(armor);
                menu.setLastResult(RefineMasterMenu.RESULT_FAILED, 0);
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("fusion.yichederrpg.fail"), true);
            }
            menu.markEquipmentChanged();
            YiCheDeRPG.LOGGER.info("Player {} fused elytra into armor: {}", player.getName().getString(), success ? "success" : "fail");
        });
    }

    private static void fail(RefineMasterMenu menu, ServerPlayer player, String translationKey) {
        menu.setLastResult(RefineMasterMenu.RESULT_FAILED, 0);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(translationKey), true);
    }

    private static void damageArmor(ItemStack armor) {
        int maxDamage = armor.getMaxDamage();
        if (maxDamage <= 0) {
            return;
        }
        int loss = Math.max(1, (int) Math.ceil(maxDamage * FAILURE_DURABILITY_LOSS));
        armor.setDamageValue(Math.min(maxDamage, armor.getDamageValue() + loss));
    }
}
