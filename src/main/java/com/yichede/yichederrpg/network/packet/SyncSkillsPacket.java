package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.skill.LearnedSkill;
import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.skill.SkillContainer;
import com.yichede.yichederrpg.skill.client.SkillClientData;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public record SyncSkillsPacket(
        Map<String, Integer> learnedSkills,
        Map<String, Integer> usageCounts,
        Map<String, Integer> booksUsed,
        List<String> equippedActive,
        List<String> equippedPassive,
        Map<String, Long> cooldowns,
        boolean gmTestMode
) implements CustomPacketPayload {

    public static final Type<SyncSkillsPacket> TYPE = new Type<>(ModNetworking.id("sync_skills"));

    public static final StreamCodec<ByteBuf, SyncSkillsPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.INT),
            SyncSkillsPacket::learnedSkills,
            ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.INT),
            SyncSkillsPacket::usageCounts,
            ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.INT),
            SyncSkillsPacket::booksUsed,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()),
            SyncSkillsPacket::equippedActive,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()),
            SyncSkillsPacket::equippedPassive,
            ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_LONG),
            SyncSkillsPacket::cooldowns,
            ByteBufCodecs.BOOL,
            SyncSkillsPacket::gmTestMode,
            SyncSkillsPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SyncSkillsPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            SkillClientData.update(
                    packet.learnedSkills,
                    packet.usageCounts,
                    packet.booksUsed,
                    packet.equippedActive,
                    packet.equippedPassive,
                    packet.cooldowns,
                    packet.gmTestMode
            );
            YiCheDeRPG.LOGGER.debug("Synced skill data: {} learned skills", packet.learnedSkills.size());
        });
    }

    public static void sync(ServerPlayer player) {
        SkillContainer container = RpgPlayerBridge.skills(player);

        Map<String, Integer> learned = container.getAllLearnedSkills().stream()
                .collect(Collectors.toMap(LearnedSkill::skillId, LearnedSkill::level));
        Map<String, Integer> usage = container.getAllLearnedSkills().stream()
                .collect(Collectors.toMap(LearnedSkill::skillId, LearnedSkill::usageCount));
        Map<String, Integer> books = container.getAllLearnedSkills().stream()
                .collect(Collectors.toMap(LearnedSkill::skillId, LearnedSkill::booksUsed));

        List<String> active = List.copyOf(container.getEquippedActiveSkills());
        List<String> passive = List.copyOf(container.getEquippedPassiveSkills());
        Map<String, Long> cds = new HashMap<>(container.getAllCooldowns());

        RpgNetworkBridge.sendToPlayer(player, new SyncSkillsPacket(learned, usage, books, active, passive, cds,
                container.isGmTestMode()));
        SyncSkillRunesPacket.sync(player);
    }
}
