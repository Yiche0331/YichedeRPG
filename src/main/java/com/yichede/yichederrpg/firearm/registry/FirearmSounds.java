package com.yichede.yichederrpg.firearm.registry;

import com.yichede.yichederrpg.YiCheDeRPG;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class FirearmSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(Registries.SOUND_EVENT, YiCheDeRPG.MOD_ID);

    public static final Supplier<SoundEvent> SPIRIT_PISTOL_SHOT = register("firearm.spirit_pistol_shot");
    public static final Supplier<SoundEvent> SPIRIT_RIFLE_SHOT = register("firearm.spirit_rifle_shot");
    public static final Supplier<SoundEvent> SPIRIT_REVOLVER_SHOT = register("firearm.spirit_revolver_shot");
    public static final Supplier<SoundEvent> SPIRIT_SHOTGUN_SHOT = register("firearm.spirit_shotgun_shot");
    public static final Supplier<SoundEvent> SPIRIT_SMG_SHOT = register("firearm.spirit_smg_shot");
    public static final Supplier<SoundEvent> SPIRIT_SNIPER_SHOT = register("firearm.spirit_sniper_shot");
    public static final Supplier<SoundEvent> SPIRIT_GRENADE_LAUNCHER_SHOT = register("firearm.spirit_grenade_launcher_shot");
    public static final Supplier<SoundEvent> SPIRIT_MACHINE_GUN_SHOT = register("firearm.spirit_machine_gun_shot");

    private FirearmSounds() {
    }

    private static Supplier<SoundEvent> register(String name) {
        Identifier id = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, name);
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(id));
    }
}
