package com.yichede.yichederrpg.network;

import com.yichede.yichederrpg.warship.network.WarshipNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadHandler;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/** Runs after the maintenance fixture bootstraps FML; no connection or global registry is touched. */
public final class NetworkRegistrationTest extends RegisterPayloadHandlersEvent {
    // Registration order with the bounded combat batch. C/S is the destination, the digit is the effective protocol version.
    private static final String[] EXPECTED = """
            yichederrpg
            C7:life_progression S7:request_life_breakthrough C7:sync_attributes C7:sync_resources C7:sync_skills
            C7:sync_skill_runes C7:sync_skill_tree C7:sync_accessories C7:sync_accessory_light
            C7:sync_visible_weapon C7:sync_visible_bow_charge C7:sync_sword_flight C7:sync_element_wing_flight
            C7:sync_weapon_attack_visual C7:sync_player_animation C7:skill_visual_effect C7:combat_visual_batch C7:rpg_effect
            C7:sync_life_skills C7:sync_monster_data C7:open_party_manager C7:sync_party_membership
            C7:sync_party_members C7:sync_quests C7:open_quest_board C7:open_quest_manager_options
            C7:open_supply_manager C7:open_hub_raid_repair_screen C7:open_hub_guard_recruitment_screen
            C7:open_hub_service_unseal_screen C7:open_psynergy_teleport_screen C7:open_dungeon_selector
            C7:sync_dungeon_event_markers C7:sync_chaos_dao_fruit_marker C7:open_skill_book_selection
            C7:open_skill_page_exchange C7:open_class_instructor_options C7:open_skill_forget_selection
            C7:open_class_quest_offer C7:open_spirit_vein_record_book C7:open_adventure_handbook
            C7:open_loot_filter C7:sync_class_quest C7:sync_player_class_aura C7:firearm_recoil
            C7:firearm_reload_progress C7:sync_nest_event C7:sync_hub_raid_event C7:sync_dungeon_timer
            C7:sync_nest_rift_markers S7:request_enter_dungeon S7:allocate_point S7:equip_skill
            S7:cast_active_skill S7:accept_class_quest S7:request_monster_data S7:start_refine
            S7:start_refine_transfer S7:start_spirit_tempering S7:set_spirit_forging_anvil_name S7:start_fusion
            S7:start_dismantle S7:roll_potential S7:inject_alchemy_mana S7:switch_alchemy_storage_ring
            S7:sort_space_ring S7:stack_space_ring S7:loot_chest_action S7:exchange_island_guard_medal
            S7:exchange_world_boss_equipment S7:save_loot_filter S7:exchange_enhancement_ticket
            S7:exchange_supply_ticket S7:submit_mai_lottery S7:claim_mai_lottery S7:open_refine
            S7:open_accessory S7:upgrade_skill S7:equip_skill_rune S7:request_skill_tree
            S7:unlock_skill_tree_node S7:reset_skill_tree S7:select_skill_book S7:exchange_skill_page
            S7:select_class_instructor_action S7:select_quest_manager_action S7:submit_hub_raid_repair
            S7:submit_hub_guard_recruitment S7:submit_hub_service_unseal S7:psynergy_teleport_action
            S7:forget_learned_skill S7:virtual_bow_use S7:virtual_kinetic_weapon_use S7:firearm_aim
            S7:firearm_shoot S7:firearm_reload S7:weapon_attack_visual S7:party_create S7:party_match
            S7:party_cancel_match S7:party_invite S7:party_accept S7:party_leave S7:accept_quest
            S7:complete_quest S7:abandon_quest S7:tutorial_quest_action S7:request_quest_refresh
            yichederrpg_warship
            C2:sync_warship_structure C2:sync_warship_delta S2:request_warship_dismount S2:request_warship_mine
            S2:request_warship_weapon_control S2:request_warship_structure
            """.strip().split("\\s+");

    private record Binding(CustomPacketPayload.Type<?> type, StreamCodec<?, ?> codec) {}

    private final Map<Identifier, Binding> bindings = new HashMap<>();
    private int index;

    public static void run() throws Exception {
        var event = new NetworkRegistrationTest();
        ModNetworking.registerPayloads(event);
        WarshipNetworking.registerPayloads(event);
        if (event.index != EXPECTED.length) {
            throw new AssertionError("Missing payload registration: " + EXPECTED[event.index]);
        }
        event.verifyPacketClasses();
        CombatBatchTest.run();
        System.out.println("PASS: network registration order, protocol, direction and bindings for "
                + (EXPECTED.length - 2) + " payloads.");
    }

    @Override
    public PayloadRegistrar registrar(String version) {
        expect(version);
        return new Recorder(version);
    }

    private void expect(String actual) {
        String expected = index < EXPECTED.length ? EXPECTED[index] : "<end>";
        if (!actual.equals(expected)) {
            throw new AssertionError("Registration " + index + ": expected " + expected + ", got " + actual);
        }
        index++;
    }

    // Discover packets independently of EXPECTED, so a new but unregistered packet also fails the test.
    private void verifyPacketClasses() throws Exception {
        Path root = Path.of("src/main/java");
        try (var sources = Files.walk(root.resolve("com/yichede/yichederrpg"))) {
            for (Path path : sources.filter(p -> p.toString().endsWith("Packet.java")).toList()) {
                String name = root.relativize(path).toString().replace(File.separatorChar, '.');
                Class<?> packet = Class.forName(name.substring(0, name.length() - ".java".length()));
                if (!CustomPacketPayload.class.isAssignableFrom(packet)) {
                    continue;
                }
                var type = (CustomPacketPayload.Type<?>) packet.getField("TYPE").get(null);
                var binding = bindings.remove(type.id());
                if (binding == null || binding.type() != type || binding.codec() != packet.getField("STREAM_CODEC").get(null)) {
                    throw new AssertionError("Missing or mismatched packet binding: " + packet.getName());
                }
            }
        }
        if (!bindings.isEmpty()) {
            throw new AssertionError("Undeclared packet registrations: " + bindings.keySet());
        }
    }

    private final class Recorder extends PayloadRegistrar {
        private final String version;

        Recorder(String version) {
            super(version);
            this.version = version;
        }

        @Override
        public PayloadRegistrar versioned(String version) {
            return new Recorder(version);
        }

        @Override
        public <T extends CustomPacketPayload> PayloadRegistrar playToClient(CustomPacketPayload.Type<T> type,
                StreamCodec<? super RegistryFriendlyByteBuf, T> codec, IPayloadHandler<T> handler) {
            return recordBinding("C", type, codec, handler);
        }

        @Override
        public <T extends CustomPacketPayload> PayloadRegistrar playToServer(CustomPacketPayload.Type<T> type,
                StreamCodec<? super RegistryFriendlyByteBuf, T> codec, IPayloadHandler<T> handler) {
            return recordBinding("S", type, codec, handler);
        }

        private PayloadRegistrar recordBinding(String side, CustomPacketPayload.Type<?> type,
                StreamCodec<?, ?> codec, IPayloadHandler<?> handler) {
            Identifier id = type.id();
            if (!id.getNamespace().equals("yichederrpg") || codec == null || handler == null) {
                throw new AssertionError("Invalid payload registration: " + id);
            }
            if (bindings.putIfAbsent(id, new Binding(type, codec)) != null) {
                throw new AssertionError("Duplicate payload registration: " + id);
            }
            expect(side + version + ":" + id.getPath());
            return this;
        }
    }
}
