package com.yichede.yichederrpg.command;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.yichede.yichederrpg.warship.MaintenanceRegressionTest;
import net.minecraft.commands.Commands;
import net.minecraft.commands.ParseContext;
import net.minecraft.commands.arguments.ValidationWrapper;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.flag.FeatureFlags;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.List;

/** Build the real parse and suggestion trees. A raw Brigadier dispatcher missed the startup failure. */
public final class RPGCommandsTest {
    private static final String ID = "3c1324bb-45a8-4fd7-a669-7681be893539";
    private static final String RUNE = "yichederrpg:fireball_split_flame";

    public static void main(String[] args) throws Exception {
        MaintenanceRegressionTest.bootstrapRegistries();
        var commands = new Commands(dispatcher -> RPGCommands.onRegisterCommands(
                new RegisterCommandsEvent(dispatcher, Commands.CommandSelection.DEDICATED, null)));
        var features = FeatureFlags.DEFAULT_FLAGS;
        var admin = new ParseContext.Simple(PermissionSet.ALL_PERMISSIONS, null, features, ValidationWrapper.Provider.IMMEDIATE);
        var normal = new ParseContext.Simple(PermissionSet.NO_PERMISSIONS, null, features, ValidationWrapper.Provider.IMMEDIATE);

        var shared = List.of("stats", "syncpoints", "quest", "spiritvein", "dungeon loot", "dungeon leave",
                "dungeon cancel", "dungeon accept " + ID, "dungeon decline " + ID, "party accept " + ID, "party decline " + ID);
        var restricted = List.of(
                "dungeon status", "dungeon status end", "dungeon status end 2", "dungeon boundarydebug on", "dungeon boundarydebug off",
                "perf", "perf start", "perf stop", "perf reset",
                "player heal", "player heal Alex", "player refresh", "player refresh Alex", "player growth Alex",
                "player grantstarter Alex", "player grantstarter Alex firearm", "player checkskills Alex", "player resetskilltree Alex",
                "gmtest enable", "gmtest disable Alex", "gmtest unlockall Alex", "gmtest status", "gmtest debug",
                "gmtest effect slash_light", "gmtest tribulation success", "gmtest tribulation fail",
                "spiritpool status", "spiritpool upgrade", "spiritpool setlevel 1", "spiritpool setlevel 5", "spiritvein scan", "spiritvein list",
                "skillrune list", "skillrune audit", "skillrune unlock Alex " + RUNE, "skillrune unlock Alex " + RUNE + " 10",
                "worldevent ancientcave", "worldevent worldboss", "worldevent nest", "worldevent nest Alex",
                "hub refreshnpcs", "hub refreshherbs", "hubraid start", "hubraid cancelpending", "hubraid skipwarning",
                "hubraid spawnboss", "hubraid success", "hubraid fail", "hubraid status", "hubraid clearpenalty", "hubraid clearcooldown");
        var invalid = List.of("stats", "rpg heal", "rpg refresh", "rpg debug", "rpg class set Alex warrior",
                "rpg class setstage Alex 2", "rpg class starterequipment Alex", "rpg worldboss summon", "rpg ancientcave",
                "rpg nest summon Alex", "rpg effecttest slash_light", "rpg spiritvein nearest", "rpg alchemy tribulation",
                "rpg gmtest tribulation", "rpg player growth", "rpg dungeon status end 0", "rpg dungeon status end -1",
                "rpg spiritpool setlevel 0", "rpg spiritpool setlevel 6", "rpg skillrune unlock Alex " + RUNE + " 0",
                "rpg skillrune unlock Alex " + RUNE + " 11", "rpg party accept invalid", "rpg dungeon decline invalid");
        for (String path : shared) {
            expect(commands, normal, "rpg " + path, true);
            expect(commands, admin, "rpg " + path, true);
        }
        for (String path : restricted) {
            expect(commands, admin, "rpg " + path, true);
            expect(commands, normal, "rpg " + path, false);
        }
        for (String input : invalid) expect(commands, admin, input, false);
        System.out.printf("PASS: RPG command trees, %d shared, %d restricted and %d invalid inputs%n",
                shared.size(), restricted.size(), invalid.size());
    }

    private static void expect(Commands commands, ParseContext context, String input, boolean allowed) {
        try {
            commands.parseBox().parse(input, context).unpack();
        } catch (CommandSyntaxException invalid) {
            if (allowed) throw new AssertionError("Rejected valid command: " + input, invalid);
            return;
        }
        if (!allowed) throw new AssertionError("Accepted unauthorized or invalid command: " + input);
    }
}
