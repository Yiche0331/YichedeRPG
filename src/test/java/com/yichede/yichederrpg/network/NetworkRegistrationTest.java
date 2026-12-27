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
    // Pre-split registration order. C/S is the destination, the digit is the effective protocol version.
    private static final String[] EXPECTED = """
            yichederrpg
            C6:life_progression S6:request_life_breakthrough C6:sync_attributes C6:sync_resources C6:sync_skills
            C6:sync_skill_runes C6:sync_skill_tree C6:sync_accessories C6:sync_accessory_light
            C6:sync_visible_weapon C6:sync_visible_bow_charge C6:sync_sword_flight C6:sync_element_wing_flight
            C6:sync_weapon_attack_visual C6:sync_player_animation C6:skill_visual_effect C6:rpg_effect
            C6:sync_life_skills C6:sync_monster_data C6:open_party_manager C6:sync_party_membership
            C6:sync_party_members C6:sync_quests C6:open_quest_board C6:open_quest_manager_options
            C6:open_supply_manager C6:open_hub_raid_repair_screen C6:open_hub_guard_recruitment_screen
            C6:open_hub_service_unseal_screen C6:open_psynergy_teleport_screen C6:open_dungeon_selector
            C6:sync_dungeon_event_markers C6:sync_chaos_dao_fruit_marker C6:open_skill_book_selection
            C6:open_skill_page_exchange C6:open_class_instructor_options C6:open_skill_forget_selection
            C6:open_class_quest_offer C6:open_spirit_vein_record_book C6:open_adventure_handbook
            C6:open_loot_filter C6:sync_class_quest C6:sync_player_class_aura C6:firearm_recoil
            C6:firearm_reload_progress C6:sync_nest_event C6:sync_hub_raid_event C6:sync_dungeon_timer
            C6:sync_nest_rift_markers S6:request_enter_dungeon S6:allocate_point S6:equip_skill
            S6:cast_active_skill S6:accept_class_quest S6:request_monster_data S6:start_refine
            S6:start_refine_transfer S6:start_spirit_tempering S6:set_spirit_forging_anvil_name S6:start_fusion
            S6:start_dismantle S6:roll_potential S6:inject_alchemy_mana S6:switch_alchemy_storage_ring
            S6:sort_space_ring S6:stack_space_ring S6:loot_chest_action S6:exchange_island_guard_medal
            S6:exchange_world_boss_equipment S6:save_loot_filter S6:exchange_enhancement_ticket
            S6:exchange_supply_ticket S6:submit_mai_lottery S6:claim_mai_lottery S6:open_refine
            S6:open_accessory S6:upgrade_skill S6:equip_skill_rune S6:request_skill_tree
            S6:unlock_skill_tree_node S6:reset_skill_tree S6:select_skill_book S6:exchange_skill_page
            S6:select_class_instructor_action S6:select_quest_manager_action S6:submit_hub_raid_repair
            S6:submit_hub_guard_recruitment S6:submit_hub_service_unseal S6:psynergy_teleport_action
            S6:forget_learned_skill S6:virtual_bow_use S6:virtual_kinetic_weapon_use S6:firearm_aim
            S6:firearm_shoot S6:firearm_reload S6:weapon_attack_visual S6:party_create S6:party_match
            S6:party_cancel_match S6:party_invite S6:party_accept S6:party_leave S6:accept_quest
            S6:complete_quest S6:abandon_quest S6:tutorial_quest_action S6:request_quest_refresh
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
