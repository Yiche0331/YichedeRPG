package com.yichede.yichederrpg.network;

import com.yichede.yichederrpg.warship.network.WarshipNetworking;
import com.yichede.yichederrpg.network.packet.SyncHubPortalPacket;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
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
            C8:life_progression S8:request_life_breakthrough C8:sync_attributes C8:sync_resources C8:sync_skills
            C8:sync_skill_runes C8:sync_skill_tree C8:sync_accessories C8:sync_accessory_light
            C8:sync_visible_weapon C8:sync_visible_bow_charge C8:sync_sword_flight C8:sync_element_wing_flight
            C8:sync_weapon_attack_visual C8:sync_player_animation C8:skill_visual_effect C8:combat_visual_batch C8:rpg_effect
            C8:sync_life_skills C8:sync_monster_data C8:open_party_manager C8:sync_party_membership
            C8:sync_party_members C8:sync_quests C8:open_quest_board C8:open_quest_manager_options
            C8:sync_hub_portal C8:open_supply_manager C8:open_hub_raid_repair_screen C8:open_hub_guard_recruitment_screen
            C8:open_hub_service_unseal_screen C8:open_psynergy_teleport_screen C8:open_dungeon_selector
            C8:sync_dungeon_event_markers C8:sync_chaos_dao_fruit_marker C8:open_skill_book_selection
            C8:open_skill_page_exchange C8:open_class_instructor_options C8:open_skill_forget_selection
            C8:open_class_quest_offer C8:open_spirit_vein_record_book C8:open_adventure_handbook
            C8:open_loot_filter C8:sync_class_quest C8:sync_player_class_aura C8:firearm_recoil
            C8:firearm_reload_progress C8:sync_nest_event C8:sync_hub_raid_event C8:sync_dungeon_timer
            C8:sync_nest_rift_markers S8:request_enter_dungeon S8:allocate_point S8:equip_skill
            S8:cast_active_skill S8:accept_class_quest S8:request_monster_data S8:start_refine
            S8:start_refine_transfer S8:start_spirit_tempering S8:set_spirit_forging_anvil_name S8:start_fusion
            S8:start_dismantle S8:roll_potential S8:inject_alchemy_mana S8:switch_alchemy_storage_ring
            S8:sort_space_ring S8:stack_space_ring S8:loot_chest_action S8:exchange_island_guard_medal
            S8:exchange_world_boss_equipment S8:save_loot_filter S8:exchange_enhancement_ticket
            S8:exchange_supply_ticket S8:submit_mai_lottery S8:claim_mai_lottery S8:open_refine
            S8:open_accessory S8:upgrade_skill S8:equip_skill_rune S8:request_skill_tree
            S8:unlock_skill_tree_node S8:reset_skill_tree S8:select_skill_book S8:exchange_skill_page
            S8:select_class_instructor_action S8:select_quest_manager_action S8:submit_hub_raid_repair
            S8:submit_hub_guard_recruitment S8:submit_hub_service_unseal S8:psynergy_teleport_action
            S8:forget_learned_skill S8:virtual_bow_use S8:virtual_kinetic_weapon_use S8:firearm_aim
            S8:firearm_shoot S8:firearm_reload S8:weapon_attack_visual S8:party_create S8:party_match
            S8:party_cancel_match S8:party_invite S8:party_accept S8:party_leave S8:accept_quest
            S8:complete_quest S8:abandon_quest S8:tutorial_quest_action S8:request_quest_refresh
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
        verifyPortalState();
        CombatBatchTest.run();
        System.out.println("PASS: network registration order, protocol, direction and bindings for "
                + (EXPECTED.length - 2) + " payloads.");
    }

    private static void verifyPortalState() {
        var buffer = Unpooled.buffer();
        try {
            for (int i = 0; i < 16; i++) {
                var pos = new BlockPos.MutableBlockPos(-123456, -33, 87654);
                var packet = new SyncHubPortalPacket(pos, (i & 1) != 0, (i & 2) != 0,
                        (i & 4) != 0, (i & 8) != 0);
                pos.set(0, 0, 0);
                SyncHubPortalPacket.STREAM_CODEC.encode(buffer, packet);
                if (buffer.readableBytes() != 9) throw new AssertionError("portal payload length");
                var decoded = SyncHubPortalPacket.STREAM_CODEC.decode(buffer);
                if (!packet.equals(decoded) || buffer.isReadable() || decoded.center().getX() != -123456
                        || decoded.seed(80) != packet.seed(87) || decoded.seed(80) == packet.seed(88)) {
                    throw new AssertionError("portal state/seed round-trip " + i);
                }
            }
        } finally {
            buffer.release();
        }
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
