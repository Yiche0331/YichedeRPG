package com.yichede.yichederrpg.firearm;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.core.EventModule;
import com.yichede.yichederrpg.firearm.skill.BulletStormSkill;
import com.yichede.yichederrpg.firearm.skill.EchoRicochetSkill;
import com.yichede.yichederrpg.firearm.skill.FormationBreakerGrenadeSkill;
import com.yichede.yichederrpg.firearm.skill.HeartpiercerSnipeSkill;
import com.yichede.yichederrpg.firearm.skill.JudgmentGunArraySkill;
import com.yichede.yichederrpg.firearm.skill.OverchargedShotSkill;
import com.yichede.yichederrpg.firearm.skill.PointBlankBlastSkill;
import com.yichede.yichederrpg.firearm.skill.SpiritRoundSkill;
import com.yichede.yichederrpg.firearm.skill.SpiritBulletSweepSkill;
import com.yichede.yichederrpg.firearm.skill.StarTrailBulletRainSkill;
import com.yichede.yichederrpg.firearm.skill.SteadyGripSkill;

public class FirearmModule extends EventModule {
    public static final String MODULE_ID = "firearms";

    @Override
    public String getModuleId() {
        return MODULE_ID;
    }

    @Override
    public void onLoad() {
        YiCheDeRPG.LOGGER.info("[Firearms] Loading firearm module");
        var api = RPGSystemAPI.getSkillAPI()
                .orElseThrow(() -> new IllegalStateException("firearms 需要 ISkillAPI"));
        api.registerSkill(new SteadyGripSkill());
        api.registerSkill(new SpiritRoundSkill());
        api.registerSkill(new OverchargedShotSkill());
        api.registerSkill(new SpiritBulletSweepSkill());
        api.registerSkill(new StarTrailBulletRainSkill());
        api.registerSkill(new HeartpiercerSnipeSkill());
        api.registerSkill(new FormationBreakerGrenadeSkill());
        api.registerSkill(new EchoRicochetSkill());
        api.registerSkill(new BulletStormSkill());
        api.registerSkill(new JudgmentGunArraySkill());
        api.registerSkill(new PointBlankBlastSkill());
        registerHandler(new FirearmServerState());
        registerHandler(new FirearmMeleeAttackBlocker());
        YiCheDeRPG.LOGGER.info("[Firearms] Firearm module loaded");
    }

    @Override
    public String[] getDependencies() {
        return new String[] {"skills", "equipment"};
    }
}
