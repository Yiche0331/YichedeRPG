package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.skill.LearnedSkill;
import com.yichede.yichederrpg.api.skill.Skill;
import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.skill.SkillEssenceRules;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ForgetLearnedSkillPacket(String skillId) implements CustomPacketPayload {
    public static final Type<ForgetLearnedSkillPacket> TYPE = new Type<>(ModNetworking.id("forget_learned_skill"));

    public static final StreamCodec<ByteBuf, ForgetLearnedSkillPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, ForgetLearnedSkillPacket::skillId,
            ForgetLearnedSkillPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ForgetLearnedSkillPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }

            var skillApi = RPGSystemAPI.getSkillAPI();
            if (skillApi.isEmpty()) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_system_unavailable"), true);
                return;
            }
            if (!skillApi.get().hasLearned(player, packet.skillId())) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_forget_scroll_not_learned"), true);
                return;
            }

            ItemStack costStack = findSkillForgetScroll(player);
            if (!player.getAbilities().instabuild && costStack.isEmpty()) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_forget_scroll_missing"), true);
                return;
            }

            Skill skill = skillApi.get().getSkill(packet.skillId()).orElse(null);
            LearnedSkill learned = RpgPlayerBridge.skills(player).getLearnedSkill(packet.skillId());
            int essenceRefund = SkillEssenceRules.forgetRefund(skill, learned);
            Component skillName = skill == null ? Component.literal(packet.skillId()) : skill.getDisplayName();
            boolean forgot = skillApi.get().forgetSkill(player, packet.skillId());
            if (!forgot) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_forget_scroll_failed"), true);
                return;
            }

            if (!player.getAbilities().instabuild) {
                costStack.shrink(1);
                player.getInventory().setChanged();
            }
            SkillEssenceRules.giveEssence(player, essenceRefund);
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_forget_scroll_used_refund", skillName, essenceRefund), true);
        });
    }

    private static ItemStack findSkillForgetScroll(ServerPlayer player) {
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (stack.is(ModItems.SKILL_FORGET_SCROLL.get())) {
                return stack;
            }
        }
        for (ItemStack stack : java.util.List.of(player.getOffhandItem())) {
            if (stack.is(ModItems.SKILL_FORGET_SCROLL.get())) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }
}
