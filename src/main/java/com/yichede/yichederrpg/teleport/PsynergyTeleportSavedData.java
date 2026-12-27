package com.yichede.yichederrpg.teleport;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgSavedDataBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public class PsynergyTeleportSavedData extends SavedData {
    private static final String DATA_NAME = YiCheDeRPG.MOD_ID + "_psynergy_teleport";

    public static final SavedDataType<PsynergyTeleportSavedData> TYPE =
            RpgSavedDataBridge.type(DATA_NAME, PsynergyTeleportSavedData::new,
                    PsynergyTeleportSavedData::load, PsynergyTeleportSavedData::save);

    private final Map<String, Node> nodes = new LinkedHashMap<>();
    private final Set<String> generatedAnchors = new LinkedHashSet<>();

    public static PsynergyTeleportSavedData get(MinecraftServer server) {
        return RpgSavedDataBridge.overworld(server, TYPE);
    }

    public static PsynergyTeleportSavedData load(CompoundTag tag, HolderLookup.Provider provider) {
        PsynergyTeleportSavedData data = new PsynergyTeleportSavedData();
        ListTag nodeList = tag.getListOrEmpty("Nodes");
        for (int i = 0; i < nodeList.size(); i++) {
            CompoundTag nodeTag = nodeList.getCompoundOrEmpty(i);
            Node node = Node.load(nodeTag);
            if (node != null) {
                data.nodes.put(node.key(), node);
            }
        }
        ListTag anchors = tag.getListOrEmpty("GeneratedAnchors");
        for (int i = 0; i < anchors.size(); i++) {
            String anchor = anchors.getCompoundOrEmpty(i).getStringOr("Key", "");
            if (!anchor.isBlank()) {
                data.generatedAnchors.add(anchor);
            }
        }
        return data;
    }

    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag nodeList = new ListTag();
        for (Node node : nodes.values()) {
            nodeList.add(node.save());
        }
        tag.put("Nodes", nodeList);

        ListTag anchors = new ListTag();
        for (String anchor : generatedAnchors) {
            CompoundTag entry = new CompoundTag();
            entry.putString("Key", anchor);
            anchors.add(entry);
        }
        tag.put("GeneratedAnchors", anchors);
        return tag;
    }

    public Collection<Node> nodes() {
        return nodes.values();
    }

    public Node get(String key) {
        return nodes.get(key);
    }

    public void put(Node node) {
        nodes.put(node.key(), node);
        setDirty();
    }

    public void remove(String key) {
        if (nodes.remove(key) != null) {
            setDirty();
        }
    }

    public boolean hasGeneratedAnchor(String key) {
        return generatedAnchors.contains(key);
    }

    public void markGeneratedAnchor(String key) {
        if (generatedAnchors.add(key)) {
            setDirty();
        }
    }

    public record Node(String dimensionId, BlockPos pos, Direction facing, String name, boolean natural) {
        public String key() {
            return key(dimensionId, pos);
        }

        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putString("Dimension", dimensionId);
            tag.putInt("X", pos.getX());
            tag.putInt("Y", pos.getY());
            tag.putInt("Z", pos.getZ());
            tag.putString("Facing", facing.getName());
            tag.putString("Name", name);
            tag.putBoolean("Natural", natural);
            return tag;
        }

        public static Node load(CompoundTag tag) {
            String dimension = tag.getStringOr("Dimension", "");
            Identifier id = Identifier.tryParse(dimension);
            if (id == null) {
                return null;
            }
            BlockPos pos = new BlockPos(
                    tag.getIntOr("X", 0),
                    tag.getIntOr("Y", 64),
                    tag.getIntOr("Z", 0));
            Direction facing = Direction.byName(tag.getStringOr("Facing", "north"));
            if (facing == null || facing.getAxis().isVertical()) {
                facing = Direction.NORTH;
            }
            String name = tag.getStringOr("Name", "");
            if (name.isBlank()) {
                name = defaultName(pos);
            }
            return new Node(dimension, pos, facing, name, tag.getBooleanOr("Natural", false));
        }

        public static String key(String dimensionId, BlockPos pos) {
            return dimensionId + "|" + pos.getX() + "|" + pos.getY() + "|" + pos.getZ();
        }

        public static String defaultName(BlockPos pos) {
            return "\u9748\u80fd\u50b3\u9001\u9663 " + pos.getX() + "," + pos.getZ();
        }
    }
}
