package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.registry.SkillBookVariants;
import com.yichede.yichederrpg.util.PlayerRewardDelivery;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SelectSkillBookPacket(String skillId) implements CustomPacketPayload {
    public static final Type<SelectSkillBookPacket> TYPE = new Type<>(ModNetworking.id("select_skill_book"));

    public static final StreamCodec<ByteBuf, SelectSkillBookPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, SelectSkillBookPacket::skillId,
            SelectSkillBookPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SelectSkillBookPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            SkillBookVariants.SkillBookEntry entry = SkillBookVariants.find(packet.skillId());
            if (entry == null) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_book_pack_invalid"), true);
                return;
            }
            if (!consumeSelectBook(player)) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_book_pack_missing"), true);
                return;
            }

            ItemStack reward = SkillBookVariants.createSkillBook(entry);
            PlayerRewardDelivery.giveOrDrop(player, reward);
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_book_pack_gained", reward.getHoverName()), true);
        });
    }

    private static boolean consumeSelectBook(ServerPlayer player) {
        if (player.getAbilities().instabuild) {
            return true;
        }
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (stack.is(ModItems.SELECT_SKILL_BOOK.get())) {
                stack.shrink(1);
                return true;
            }
        }
        for (ItemStack stack : java.util.List.of(player.getOffhandItem())) {
            if (stack.is(ModItems.SELECT_SKILL_BOOK.get())) {
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }
}
