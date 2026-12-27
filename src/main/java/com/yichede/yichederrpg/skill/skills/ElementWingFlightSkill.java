package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.ISkillAPI;
import com.yichede.yichederrpg.network.packet.SyncElementWingFlightPacket;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.skill.PassiveSkill;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.SpellArea;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ElementWingFlightSkill extends PassiveSkill {
    private static final int MAX_LEVEL = 5;
    private static final int[] MP_COST_PER_SECOND = {20, 15, 10, 8, 5};
    private static final String SWORD_FLIGHT_SKILL_ID = YiCheDeRPG.MOD_ID + ":sword_flight";
    private static final Map<UUID, WingState> ACTIVE = new ConcurrentHashMap<>();

    private final WingType wingType;

    public ElementWingFlightSkill(WingType wingType) {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, wingType.skillPath),
                Component.translatable(wingType.translationKey()),
                Rarity.LEGENDARY,
                MAX_LEVEL,
                PassiveTriggerType.CONTINUOUS
        );
        this.wingType = wingType;
    }

    @Override
    public int getManaCost(int level) {
        int idx = Math.max(0, Math.min(level - 1, MP_COST_PER_SECOND.length - 1));
        return MP_COST_PER_SECOND[idx];
    }

    @Override
    public int getCooldown(int level) {
        return 20;
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable(
                "skill_desc.yichederrpg.element_wings",
                Component.translatable(this.wingType.translationKey()),
                getManaCost(level),
                getManaCost(1),
                getManaCost(MAX_LEVEL)
        );
    }

    @Override
    public boolean canCast(Player player, int level) {
        return player.getAbilities().flying && !player.onGround() && !player.isPassenger();
    }

    @Override
    public void onPassiveTick(Player player, int level) {
        if (!(player instanceof ServerPlayer serverPlayer) || !(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!serverPlayer.getAbilities().flying || serverPlayer.onGround()) {
            stop(serverPlayer);
            return;
        }
        startOrRefresh(serverPlayer, serverLevel, this.wingType, level);
        applyRuneVariant(serverPlayer, serverLevel, this.wingType, level);
    }

    public static Optional<String> firstEquippedWingSkill(ISkillAPI api, Player player, List<String> equippedSkills) {
        for (String skillId : equippedSkills) {
            WingType type = WingType.fromSkillId(skillId);
            if (type != null && api.getSkillLevel(player, skillId) > 0) {
                return Optional.of(skillId);
            }
        }
        return Optional.empty();
    }

    public static boolean isWingSkill(String skillId) {
        return WingType.fromSkillId(skillId) != null;
    }

    public static boolean isExclusiveFlightSkill(String skillId) {
        return SWORD_FLIGHT_SKILL_ID.equals(skillId)
                || isWingSkill(skillId);
    }

    public static void ensureActive(ServerPlayer player, String skillId, int level) {
        WingType type = WingType.fromSkillId(skillId);
        if (type == null || !(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!player.getAbilities().flying || player.onGround()) {
            stop(player);
            return;
        }
        startOrRefresh(player, serverLevel, type, level);
    }

    private static void startOrRefresh(ServerPlayer player, ServerLevel level, WingType type, int levelValue) {
        WingState previous = ACTIVE.put(player.getUUID(), new WingState(type, clampedLevel(levelValue)));
        boolean changed = previous == null || previous.type() != type;
        FlightSkill.enableFlight(player);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.fallDistance = 0.0F;

        if (!changed) {
            return;
        }
        SyncElementWingFlightPacket.syncTrackingAndSelf(player);
        if (type != WingType.THUNDER) {
            SkillVisualEffects.play(level, type.castEffectType(), player.position().add(0.0D, 1.0D, 0.0D), 2.2D, 1.0F, 0);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 0.70F, type.flapPitch);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.46F, type.enchantPitch);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(type.startMessageKey()), true);
    }

    private static void applyRuneVariant(ServerPlayer player, ServerLevel level, WingType type, int levelValue) {
        int runeLevel = SkillRuneHooks.variantLevel(player, type.skillId());
        if (runeLevel <= 0) {
            return;
        }
        int duration = 34 + runeLevel * 4;
        switch (type) {
            case WIND -> {
                RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.SPEED, duration, 1, false, true, true));
                SkillVisualEffects.play(level, SkillVisualEffects.FLIGHT_FLOW,
                        player.position().add(0.0D, 0.35D, 0.0D), 1.0D + runeLevel * 0.12D, 0.75F, 0);
            }
            case SPIRIT_AURA -> {
                RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.REGENERATION, duration, 0, false, true, true));
                SkillVisualEffects.play(level, SkillVisualEffects.GENERIC_HEAL,
                        player.position().add(0.0D, 0.75D, 0.0D), 0.9D, 0.72F, 0);
            }
            case SHADOW -> {
                RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.INVISIBILITY, duration, 0, false, false, true));
                SkillVisualEffects.play(level, SkillVisualEffects.SHADOW_STEP,
                        player.position().add(0.0D, 0.65D, 0.0D), 0.9D, 0.72F, 0);
            }
            case THUNDER -> {
                for (LivingEntity target : SpellArea.livingTargets(level, player, player.position(),
                        2.2D + runeLevel * 0.25D, 2.4D, 5 + runeLevel)) {
                    RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.SLOWNESS,
                            duration, 0, false, true, true), player);
                    SkillVisualEffects.playLine(level, SkillVisualEffects.LIGHTNING_ARC,
                            player.getEyePosition(), target.getEyePosition(), 0.75D);
                }
            }
        }
    }

    public static boolean isActive(Player player) {
        return player != null && ACTIVE.containsKey(player.getUUID());
    }

    public static String activeWingId(Player player) {
        if (player == null) {
            return "";
        }
        WingState state = ACTIVE.get(player.getUUID());
        return state == null ? "" : state.type().id;
    }

    public static void stop(ServerPlayer player) {
        if (ACTIVE.remove(player.getUUID()) != null) {
            SyncElementWingFlightPacket.stopTrackingAndSelf(player);
        }
    }

    public static void syncTo(ServerPlayer viewer, ServerPlayer target) {
        SyncElementWingFlightPacket.syncTo(viewer, target);
    }

    public static void syncTrackingAndSelf(ServerPlayer player) {
        SyncElementWingFlightPacket.syncTrackingAndSelf(player);
    }

    public static void clearFor(ServerPlayer viewer, UUID targetId) {
        SyncElementWingFlightPacket.clearFor(viewer, targetId);
    }

    public static void clear(ServerPlayer player) {
        ACTIVE.remove(player.getUUID());
    }

    private static int clampedLevel(int level) {
        return Math.max(1, Math.min(MAX_LEVEL, level));
    }

    private record WingState(WingType type, int level) {
    }

    public enum WingType {
        WIND("wind", "wind_wings", SkillVisualEffects.ELEMENT_WINGS_WIND_CAST, 1.42F, 1.58F),
        SPIRIT_AURA("spirit_aura", "spirit_aura_wings", SkillVisualEffects.ELEMENT_WINGS_SPIRIT_CAST, 1.18F, 1.72F),
        SHADOW("shadow", "shadow_wings", SkillVisualEffects.ELEMENT_WINGS_SHADOW_CAST, 0.82F, 0.86F),
        THUNDER("thunder", "thunder_wings", SkillVisualEffects.ELEMENT_WINGS_THUNDER_CAST, 1.64F, 1.92F);

        private final String id;
        private final String skillPath;
        private final int castEffectType;
        private final float flapPitch;
        private final float enchantPitch;

        WingType(String id, String skillPath, int castEffectType, float flapPitch, float enchantPitch) {
            this.id = id;
            this.skillPath = skillPath;
            this.castEffectType = castEffectType;
            this.flapPitch = flapPitch;
            this.enchantPitch = enchantPitch;
        }

        public String id() {
            return id;
        }

        public String skillId() {
            return YiCheDeRPG.MOD_ID + ":" + skillPath;
        }

        public String translationKey() {
            return "skill.yichederrpg." + skillPath;
        }

        public String startMessageKey() {
            return "message.yichederrpg." + skillPath + ".start";
        }

        public int castEffectType() {
            return castEffectType;
        }

        public static WingType fromSkillId(String skillId) {
            if (skillId == null || skillId.isBlank()) {
                return null;
            }
            for (WingType type : values()) {
                if (type.skillId().equals(skillId)) {
                    return type;
                }
            }
            return null;
        }

        public static WingType fromId(String id) {
            if (id == null || id.isBlank()) {
                return null;
            }
            String normalized = id.toLowerCase(Locale.ROOT);
            for (WingType type : values()) {
                if (type.id.equals(normalized)) {
                    return type;
                }
            }
            return null;
        }
    }
}
