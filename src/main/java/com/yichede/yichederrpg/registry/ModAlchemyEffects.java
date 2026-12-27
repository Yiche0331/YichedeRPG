package com.yichede.yichederrpg.registry;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.alchemy.AlchemyPillType;
import com.yichede.yichederrpg.alchemy.AlchemyStatusMobEffect;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModAlchemyEffects {
    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, YiCheDeRPG.MOD_ID);

    public static final DeferredHolder<MobEffect, MobEffect> REJUVENATION_PILL =
            register(AlchemyPillType.REJUVENATION, 0xD95F5F);
    public static final DeferredHolder<MobEffect, MobEffect> MANA_RETURN_PILL =
            register(AlchemyPillType.MANA_RETURN, 0x4EA5FF);
    public static final DeferredHolder<MobEffect, MobEffect> VIGOR_RETURN_PILL =
            register(AlchemyPillType.VIGOR_RETURN, 0xF0B64D);
    public static final DeferredHolder<MobEffect, MobEffect> CLEANSING_PILL =
            register(AlchemyPillType.CLEANSING, 0xB8F7E6);
    public static final DeferredHolder<MobEffect, MobEffect> SPIRIT_GATHERING_PILL =
            register(AlchemyPillType.SPIRIT_GATHERING, 0x64E8B6);
    public static final DeferredHolder<MobEffect, MobEffect> MIND_FOCUS_PILL =
            register(AlchemyPillType.MIND_FOCUS, 0x9C7BFF);
    public static final DeferredHolder<MobEffect, MobEffect> BODY_TEMPERING_PILL =
            register(AlchemyPillType.BODY_TEMPERING, 0xD18A53);
    public static final DeferredHolder<MobEffect, MobEffect> GALE_PILL =
            register(AlchemyPillType.GALE, 0x8DE8D8);
    public static final DeferredHolder<MobEffect, MobEffect> FIRE_WARD_PILL =
            register(AlchemyPillType.FIRE_WARD, 0xFF7A3D);
    public static final DeferredHolder<MobEffect, MobEffect> WATER_WARD_PILL =
            register(AlchemyPillType.WATER_WARD, 0x4DB8FF);
    public static final DeferredHolder<MobEffect, MobEffect> BARRIER_BREAKING_PILL =
            register(AlchemyPillType.BARRIER_BREAKING, 0xDCC66A);
    public static final DeferredHolder<MobEffect, MobEffect> MERIDIAN_GUARD_PILL =
            register(AlchemyPillType.MERIDIAN_GUARD, 0xA7F0C1);
    public static final DeferredHolder<MobEffect, MobEffect> MYSTIC_ORIGIN_PILL =
            register(AlchemyPillType.MYSTIC_ORIGIN, 0xD27CFF);
    public static final DeferredHolder<MobEffect, MobEffect> NINE_TURN_REVIVAL_PILL =
            register(AlchemyPillType.NINE_TURN_REVIVAL, 0xFFD36A);

    private ModAlchemyEffects() {
    }

    public static Holder<MobEffect> effectFor(AlchemyPillType type) {
        return switch (type) {
            case REJUVENATION -> REJUVENATION_PILL;
            case MANA_RETURN -> MANA_RETURN_PILL;
            case VIGOR_RETURN -> VIGOR_RETURN_PILL;
            case CLEANSING -> CLEANSING_PILL;
            case SPIRIT_GATHERING -> SPIRIT_GATHERING_PILL;
            case MIND_FOCUS -> MIND_FOCUS_PILL;
            case BODY_TEMPERING -> BODY_TEMPERING_PILL;
            case GALE -> GALE_PILL;
            case FIRE_WARD -> FIRE_WARD_PILL;
            case WATER_WARD -> WATER_WARD_PILL;
            case BARRIER_BREAKING -> BARRIER_BREAKING_PILL;
            case MERIDIAN_GUARD -> MERIDIAN_GUARD_PILL;
            case MYSTIC_ORIGIN -> MYSTIC_ORIGIN_PILL;
            case NINE_TURN_REVIVAL -> NINE_TURN_REVIVAL_PILL;
        };
    }

    private static DeferredHolder<MobEffect, MobEffect> register(AlchemyPillType type, int color) {
        return MOB_EFFECTS.register(type.id(), () -> new AlchemyStatusMobEffect(color));
    }
}
