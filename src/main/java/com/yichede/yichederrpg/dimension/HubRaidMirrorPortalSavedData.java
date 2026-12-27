package com.yichede.yichederrpg.dimension;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgSavedDataBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

public final class HubRaidMirrorPortalSavedData extends SavedData {
    private static final String DATA_NAME = YiCheDeRPG.MOD_ID + "_hub_raid_mirror_portal";

    public static final SavedDataType<HubRaidMirrorPortalSavedData> TYPE =
            RpgSavedDataBridge.type(DATA_NAME, HubRaidMirrorPortalSavedData::new,
                    HubRaidMirrorPortalSavedData::load, HubRaidMirrorPortalSavedData::save);

    private BlockPos center = HubIslandGenerator.getRaidMirrorPortalCenterPos();
    private Direction.Axis widthAxis = Direction.Axis.X;

    public static HubRaidMirrorPortalSavedData get(MinecraftServer server) {
        return RpgSavedDataBridge.overworld(server, TYPE);
    }

    public static HubRaidMirrorPortalSavedData load(CompoundTag tag, HolderLookup.Provider provider) {
        HubRaidMirrorPortalSavedData data = new HubRaidMirrorPortalSavedData();
        if (tag.getBooleanOr("HasPortal", false)) {
            data.center = new BlockPos(
                    tag.getIntOr("CenterX", data.center.getX()),
                    tag.getIntOr("CenterY", data.center.getY()),
                    tag.getIntOr("CenterZ", data.center.getZ())
            );
            data.widthAxis = "z".equals(tag.getStringOr("WidthAxis", "x"))
                    ? Direction.Axis.Z
                    : Direction.Axis.X;
        }
        return data;
    }

    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        tag.putBoolean("HasPortal", true);
        tag.putInt("CenterX", center.getX());
        tag.putInt("CenterY", center.getY());
        tag.putInt("CenterZ", center.getZ());
        tag.putString("WidthAxis", widthAxis == Direction.Axis.Z ? "z" : "x");
        return tag;
    }

    public BlockPos center() {
        return center;
    }

    public Direction.Axis widthAxis() {
        return widthAxis;
    }

    public boolean setPortal(BlockPos center, Direction.Axis widthAxis) {
        Direction.Axis normalizedAxis = widthAxis == Direction.Axis.Z ? Direction.Axis.Z : Direction.Axis.X;
        BlockPos normalizedCenter = center.immutable();
        if (this.center.equals(normalizedCenter) && this.widthAxis == normalizedAxis) {
            return false;
        }
        this.center = normalizedCenter;
        this.widthAxis = normalizedAxis;
        setDirty();
        return true;
    }
}
