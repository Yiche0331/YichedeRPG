package com.yichede.yichederrpg.skill;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.skill.ISkillAPI;
import com.yichede.yichederrpg.core.EventModule;
import com.yichede.yichederrpg.skill.skills.*;

import java.util.Map;

public class SkillModule extends EventModule {

    public static final String MODULE_ID = "skills";

    private SkillAPIImpl api;

    @Override
    public String getModuleId() {
        return MODULE_ID;
    }

    @Override
    public void onLoad() {
        YiCheDeRPG.LOGGER.info("[Skills] Loading skill module");

        api = new SkillAPIImpl();
        registerDefaultSkills();

        registerHandler(new SkillEventHandler(api));
        registerHandler(new ProjectileDamageHandler(api));
        registerHandler(new SpellAnimationScheduler());
        registerHandler(new FrozenMobHandler());
        registerHandler(new BindingTrapEffectHandler());
        registerHandler(new AssassinSkillEffectHandler(api));
        registerHandler(new WarriorSkillEffectHandler());

        YiCheDeRPG.LOGGER.info("[Skills] Registered {} skills", api.getAllSkills().size());
    }

    @Override
    public Map<Class<?>, Object> getAPIInstances() {
        return Map.of(ISkillAPI.class, api);
    }

    @Override
    public String[] getDependencies() {
        return new String[]{"attributes", "resources"};
    }

    private void registerDefaultSkills() {
        api.registerSkill(new LifeStealSkill());
        api.registerSkill(new HealthRegenSkill());
        api.registerSkill(new ThornsSkill());
        api.registerSkill(new HolyCounterSkill());
        api.registerSkill(new HealPassiveSkill());
        api.registerSkill(new ArrowRainSkill());
        api.registerSkill(new BerserkSkill());
        api.registerSkill(new ManaShieldSkill());
        api.registerSkill(new PoisonTouchSkill());
        api.registerSkill(new ComboMasterSkill());
        api.registerSkill(new FrostAuraSkill());
        api.registerSkill(new IndomitableWillSkill());

        api.registerSkill(new BladeStormPassiveSkill());
        api.registerSkill(new DualWieldComboSkill());
        api.registerSkill(new BackstabMasterySkill());
        api.registerSkill(new BleedingCutSkill());
        api.registerSkill(new ExecutionSkill());
        api.registerSkill(new CriticalStrikeSkill());
        api.registerSkill(new TreasureHunterSkill());
        api.registerSkill(new ManaDrainSkill());
        api.registerSkill(new ExperienceMasterSkill());
        api.registerSkill(new ThunderStrikeSkill());
        api.registerSkill(new ArmorBreakSkill());
        api.registerSkill(new EvasionSkill());
        api.registerSkill(new IronWillSkill());
        api.registerSkill(new FlameEnchantSkill());
        api.registerSkill(new BattleFocusSkill());
        api.registerSkill(new BerserkerSoulSkill());
        api.registerSkill(new ShadowStepSkill());
        api.registerSkill(new SmokeBombSkill());
        api.registerSkill(new AssassinsMarkSkill());
        api.registerSkill(new SonicThrowSkill());
        api.registerSkill(new CourageSlashSkill());
        StarburstStreamSkill starburstStreamSkill = new StarburstStreamSkill();
        api.registerSkill(starburstStreamSkill);
        registerHandler(starburstStreamSkill);
        api.registerSkill(new GroundStompSkill());
        api.registerSkill(new StoneThrowSkill());
        api.registerSkill(new MightyStrikeSkill());
        JumpSlashSkill jumpSlashSkill = new JumpSlashSkill();
        api.registerSkill(jumpSlashSkill);
        registerHandler(jumpSlashSkill);
        api.registerSkill(new SunderSlashSkill());
        api.registerSkill(new ChargeSlashSkill());
        api.registerSkill(new GroundCleaveSkill());
        api.registerSkill(new WhirlwindSlashSkill());
        api.registerSkill(new BattleCrySkill());
        api.registerSkill(new IronwallStanceSkill());
        api.registerSkill(new ExecuteSlashSkill());
        SwordFlightSkill swordFlightSkill = new SwordFlightSkill();
        api.registerSkill(swordFlightSkill);
        registerHandler(swordFlightSkill);
        ThirdJobActiveSkill.createAll().forEach(api::registerSkill);
        api.registerSkill(new FireballSkill());
        api.registerSkill(new ManaBoltSkill());
        api.registerSkill(new LightningSpellSkill());
        api.registerSkill(new FreezeSpellSkill());
        TornadoSkill tornadoSkill = new TornadoSkill();
        api.registerSkill(tornadoSkill);
        registerHandler(tornadoSkill);
        api.registerSkill(new EarthSpikeSkill());
        FuriousThunderSkill furiousThunderSkill = new FuriousThunderSkill();
        api.registerSkill(furiousThunderSkill);
        registerHandler(furiousThunderSkill);
        BlizzardSkill blizzardSkill = new BlizzardSkill();
        api.registerSkill(blizzardSkill);
        registerHandler(blizzardSkill);
        api.registerSkill(new MeteorSpellSkill());

        api.registerSkill(new PrecisionShotSkill());
        api.registerSkill(new SteadyAimSkill());
        api.registerSkill(new PiercingShotSkill());
        ChargedShotSkill chargedShotSkill = new ChargedShotSkill();
        api.registerSkill(chargedShotSkill);
        registerHandler(chargedShotSkill);
        api.registerSkill(new TrackingShotSkill());
        api.registerSkill(new BindingTrapSkill());
        api.registerSkill(new RetreatRollSkill());
        api.registerSkill(new ExplosiveImpactSkill());
        api.registerSkill(new MarksmanSkill());
        api.registerSkill(new ElementWingFlightSkill(ElementWingFlightSkill.WingType.WIND));
        api.registerSkill(new ElementWingFlightSkill(ElementWingFlightSkill.WingType.SPIRIT_AURA));
        api.registerSkill(new ElementWingFlightSkill(ElementWingFlightSkill.WingType.SHADOW));
        api.registerSkill(new ElementWingFlightSkill(ElementWingFlightSkill.WingType.THUNDER));
    }
}
