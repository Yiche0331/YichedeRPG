package com.yichede.yichederrpg.skill.skills;

import net.minecraft.server.level.ServerPlayer;

public final class FlightSkill {
    private FlightSkill() {
    }

    @SuppressWarnings("deprecation")
    public static void enableFlight(ServerPlayer player) {
        if (player.isCreative() || player.isSpectator()) {
            return;
        }
        if (!player.getAbilities().mayfly) {
            player.getAbilities().mayfly = true;
            player.onUpdateAbilities();
        }
    }

    @SuppressWarnings("deprecation")
    public static void disableFlight(ServerPlayer player) {
        if (player.isCreative() || player.isSpectator()) {
            return;
        }
        var abilities = player.getAbilities();
        if (abilities.mayfly) {
            abilities.mayfly = false;
            abilities.flying = false;
            player.onUpdateAbilities();
        }
    }

    @SuppressWarnings("deprecation")
    public static void stopFlying(ServerPlayer player) {
        if (player.isCreative() || player.isSpectator()) {
            return;
        }
        var abilities = player.getAbilities();
        if (abilities.flying) {
            abilities.flying = false;
            player.onUpdateAbilities();
        }
    }
}
