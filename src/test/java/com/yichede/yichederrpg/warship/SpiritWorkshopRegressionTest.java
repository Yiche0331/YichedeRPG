package com.yichede.yichederrpg.warship;

import com.yichede.yichederrpg.menu.SpiritWorkshopAccess;
import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.network.packet.StartSpiritTemperingPacket;
import com.yichede.yichederrpg.network.packet.SetSpiritForgingAnvilNamePacket;
import com.yichede.yichederrpg.registry.ModBlocks;
import com.yichede.yichederrpg.registry.ModItems;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;

/** Native codec/registration checks, plus explicit source contracts. No game/world started. */
public final class SpiritWorkshopRegressionTest {
    public static void run() {
        var blocks = ModBlocks.BLOCKS.getEntries();
        var items = ModItems.ITEMS.getEntries();
        MaintenanceRegressionTest.require(blocks.stream().noneMatch(b -> b.getId().getPath().equals("spirit_tempering_table")), "old block unregistered");
        MaintenanceRegressionTest.require(items.stream().noneMatch(b -> b.getId().getPath().equals("spirit_tempering_table")), "old item unregistered");
        MaintenanceRegressionTest.require(blocks.stream().anyMatch(b -> b.getId().getPath().equals("spirit_forging_anvil")), "merged workstation retained");
        MaintenanceRegressionTest.require(!SpiritWorkshopAccess.isValid(null, null), "unbound server page rejected");
        MaintenanceRegressionTest.require(SpiritWorkshopAccess.FORGING != SpiritWorkshopAccess.TEMPERING, "distinct native button IDs");
        MaintenanceRegressionTest.require(Integer.parseInt(ModNetworking.PROTOCOL_VERSION) >= 2, "reject incompatible old packet format");
        for (int id : new int[]{0, 1, 127, 128, 32767}) {
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            try {
                var temper = new StartSpiritTemperingPacket(id);
                StartSpiritTemperingPacket.STREAM_CODEC.encode(buf, temper);
                MaintenanceRegressionTest.require(StartSpiritTemperingPacket.STREAM_CODEC.decode(buf).equals(temper) && !buf.isReadable(), "tempering session codec " + id);
                buf.clear();
                var rename = new SetSpiritForgingAnvilNamePacket(id, "靈鍛砧測試");
                SetSpiritForgingAnvilNamePacket.STREAM_CODEC.encode(buf, rename);
                MaintenanceRegressionTest.require(SetSpiritForgingAnvilNamePacket.STREAM_CODEC.decode(buf).equals(rename) && !buf.isReadable(), "rename session codec " + id);
            } finally {
                buf.release();
            }
        }
    }
}
