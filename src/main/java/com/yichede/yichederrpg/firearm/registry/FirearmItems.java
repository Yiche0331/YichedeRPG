package com.yichede.yichederrpg.firearm.registry;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.firearm.item.FirearmAmmoItem;
import com.yichede.yichederrpg.firearm.item.FirearmItem;
import com.yichede.yichederrpg.item.SkillPageItem;
import com.yichede.yichederrpg.item.SkillPageType;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class FirearmItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(YiCheDeRPG.MOD_ID);

    public static final DeferredItem<SkillPageItem> SPIRIT_GUNNER_SKILL_PAGE = ITEMS.registerItem("spirit_gunner_skill_page",
            props -> new SkillPageItem(SkillPageType.SPIRIT_GUNNER, props.stacksTo(64)));

    public static final DeferredItem<FirearmAmmoItem> SPIRIT_BULLET = ITEMS.registerItem("spirit_bullet",
            props -> new FirearmAmmoItem(0.0F, 1.0F, 0, props.stacksTo(64)));

    public static final DeferredItem<FirearmAmmoItem> HIGH_PURITY_SPIRIT_BULLET = ITEMS.registerItem("high_purity_spirit_bullet",
            props -> new FirearmAmmoItem(2.0F, 1.08F, 1, props.stacksTo(64)));

    public static final DeferredItem<FirearmAmmoItem> EXPLOSIVE_SPIRIT_BULLET = ITEMS.registerItem("explosive_spirit_bullet",
            props -> new FirearmAmmoItem(0.0F, 1.0F, 0, 2.5F, 0.35F, true, props.stacksTo(64)));

    public static final DeferredItem<FirearmItem> SPIRIT_PISTOL = ITEMS.registerItem("spirit_pistol",
            props -> new FirearmItem(8, 7.0F, 4.2F, 3.8F, 0.65F, 9,
                    1.35F, 0.55F, 0.012F, 34, false, 24, 1, 1.0F,
                    0, 0.0F, 0.78F, 1.50F, 0.98F, 0.96F, FirearmSounds.SPIRIT_PISTOL_SHOT,
                    props.stacksTo(1).durability(384)));

    public static final DeferredItem<FirearmItem> SPIRIT_RIFLE = ITEMS.registerItem("spirit_rifle",
            props -> new FirearmItem(20, 6.2F, 5.2F, 2.8F, 0.42F, 4,
                    1.15F, 0.48F, 0.008F, 46, true, 36, 1, 1.0F,
                    0, 0.0F, 0.76F, 1.50F, 0.86F, 1.02F, FirearmSounds.SPIRIT_RIFLE_SHOT,
                    props.stacksTo(1).durability(512)));

    public static final DeferredItem<FirearmItem> SPIRIT_REVOLVER = ITEMS.registerItem("spirit_revolver",
            props -> new FirearmItem(6, 11.0F, 4.6F, 4.2F, 0.75F, 14,
                    2.1F, 0.9F, 0.010F, 38, false, 32, 1, 1.0F,
                    1, 0.0F, 0.78F, 1.60F, 1.05F, 0.78F, FirearmSounds.SPIRIT_REVOLVER_SHOT,
                    props.stacksTo(1).durability(420)));

    public static final DeferredItem<FirearmItem> SPIRIT_SHOTGUN = ITEMS.registerItem("spirit_shotgun",
            props -> new FirearmItem(5, 3.1F, 3.7F, 8.5F, 5.3F, 18,
                    2.8F, 1.4F, 0.018F, 28, false, 42, 7, 1.2F,
                    0, 0.0F, 0.82F, 1.25F, 1.08F, 0.72F, FirearmSounds.SPIRIT_SHOTGUN_SHOT,
                    props.stacksTo(1).durability(480)));

    public static final DeferredItem<FirearmItem> SPIRIT_SMG = ITEMS.registerItem("spirit_smg",
            props -> new FirearmItem(30, 4.4F, 4.8F, 4.4F, 1.05F, 3,
                    0.72F, 0.56F, 0.010F, 34, true, 34, 1, 1.0F,
                    0, 0.0F, 0.80F, 1.40F, 0.78F, 1.22F, FirearmSounds.SPIRIT_SMG_SHOT,
                    props.stacksTo(1).durability(560)));

    public static final DeferredItem<FirearmItem> SPIRIT_SNIPER = ITEMS.registerItem("spirit_sniper",
            props -> new FirearmItem(5, 24.0F, 7.0F, 8.0F, 0.12F, 28,
                    3.6F, 1.0F, 0.004F, 70, false, 48, 1, 1.0F,
                    2, 0.0F, 0.40F, 2.25F, 1.12F, 0.62F, FirearmSounds.SPIRIT_SNIPER_SHOT,
                    props.stacksTo(1).durability(440)));

    public static final DeferredItem<FirearmItem> SPIRIT_GRENADE_LAUNCHER = ITEMS.registerItem("spirit_grenade_launcher",
            props -> new FirearmItem(1, 15.0F, 2.4F, 5.5F, 1.1F, 34,
                    3.2F, 1.6F, 0.055F, 55, false, 54, 1, 1.0F,
                    0, 3.25F, 0.82F, 1.0F, 1.0F, 0.56F, FirearmSounds.SPIRIT_GRENADE_LAUNCHER_SHOT,
                    props.stacksTo(1).durability(360)));

    public static final DeferredItem<FirearmItem> SPIRIT_MACHINE_GUN = ITEMS.registerItem("spirit_machine_gun",
            props -> new FirearmItem(50, 5.4F, 5.0F, 5.0F, 1.15F, 2,
                    1.0F, 0.82F, 0.010F, 42, true, 64, 1, 1.0F,
                    0, 0.0F, 0.82F, 1.35F, 0.9F, 0.88F, FirearmSounds.SPIRIT_MACHINE_GUN_SHOT,
                    props.stacksTo(1).durability(720)));

    public static final DeferredItem<FirearmItem> STARPATH_SPIRIT_GUN = ITEMS.registerItem("starpath_spirit_gun",
            props -> new FirearmItem(24, 8.8F, 5.8F, 2.4F, 0.35F, 3,
                    1.05F, 0.42F, 0.006F, 54, true, 42, 1, 1.0F,
                    1, 0.0F, 0.68F, 1.75F, 0.82F, 1.08F, FirearmSounds.SPIRIT_RIFLE_SHOT,
                    props.stacksTo(1).durability(960).fireResistant()));

    private FirearmItems() {
    }

    public static Item[] creativeItems() {
        return new Item[] {
                SPIRIT_PISTOL.get(),
                SPIRIT_RIFLE.get(),
                SPIRIT_REVOLVER.get(),
                SPIRIT_SHOTGUN.get(),
                SPIRIT_SMG.get(),
                SPIRIT_SNIPER.get(),
                SPIRIT_GRENADE_LAUNCHER.get(),
                SPIRIT_MACHINE_GUN.get(),
                STARPATH_SPIRIT_GUN.get(),
                SPIRIT_BULLET.get(),
                HIGH_PURITY_SPIRIT_BULLET.get(),
                EXPLOSIVE_SPIRIT_BULLET.get(),
                SPIRIT_GUNNER_SKILL_PAGE.get()
        };
    }
}
