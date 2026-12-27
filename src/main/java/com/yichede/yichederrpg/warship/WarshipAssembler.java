package com.yichede.yichederrpg.warship;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.warship.network.SyncWarshipStructurePacket;

import java.util.ArrayList;
import java.util.List;

public final class WarshipAssembler {
    private WarshipAssembler() {
    }

    public static boolean assemble(ServerLevel level, ServerPlayer owner, WarshipScanResult scan) {
        WarshipScanResult revalidated = WarshipScanner.scan(level, scan.origin());
        if (!revalidated.valid() || revalidated.fingerprint() != scan.fingerprint()) {
            owner.sendSystemMessage(Component.translatable("message.yichederrpg.warship.changed_during_confirm"));
            return false;
        }

        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        int maxZ = Integer.MIN_VALUE;
        BlockPos helmWorld = null;
        for (CapturedShipBlock block : revalidated.blocks()) {
            BlockPos pos = block.worldPos();
            minX = Math.min(minX, pos.getX());
            minY = Math.min(minY, pos.getY());
            minZ = Math.min(minZ, pos.getZ());
            maxX = Math.max(maxX, pos.getX());
            maxY = Math.max(maxY, pos.getY());
            maxZ = Math.max(maxZ, pos.getZ());
            if (helmWorld == null && block.state().is(WarshipContent.HELM.get())) {
                helmWorld = pos;
            }
        }
        if (revalidated.blocks().isEmpty()) {
            return false;
        }
        if (helmWorld == null) helmWorld = revalidated.origin();

        BlockPos minimum = new BlockPos(minX, minY, minZ);
        int width = maxX - minX + 1;
        int height = maxY - minY + 1;
        int depth = maxZ - minZ + 1;
        List<ShipBlockData> structure = new ArrayList<>(revalidated.blocks().size());
        for (CapturedShipBlock block : revalidated.blocks()) {
            structure.add(new ShipBlockData(block.worldPos().subtract(minimum), block.state(),
                    block.blockEntityTag() == null ? null : block.blockEntityTag().copy()));
        }

        SpiritWarshipEntity entity = new SpiritWarshipEntity(WarshipContent.WARSHIP_ENTITY.get(), level);
        entity.installStructure(structure, owner.getUUID(), helmWorld.subtract(minimum),
                width, height, depth, revalidated.mass(), revalidated.thrust(), 0);
        entity.setPos(minX + width / 2.0D, minY, minZ + depth / 2.0D);
        WarshipShadowSpace.Allocation shadowCopy;
        try {
            shadowCopy = WarshipShadowSpace.create(level.getServer(), entity.getUUID(), structure, width, depth);
        } catch (RuntimeException failure) {
            com.yichede.yichederrpg.YiCheDeRPG.LOGGER.error("Warship staging failed before source removal", failure);
            owner.sendSystemMessage(Component.literal("戰艦備份建立失敗，原船體未搬移；請管理員查看伺服器記錄。"));
            return false;
        }
        if (shadowCopy == null) {
            owner.sendSystemMessage(Component.literal("戰艦備份空間無法使用，原船體未搬移；請稍後重試。"));
            return false;
        }
        BlockPos shadowAnchor = shadowCopy.anchor();
        ServerLevel shadowLevel = shadowCopy.level();
        MutationJournal<CapturedShipBlock> journal = new MutationJournal<>();
        try {
            entity.setShadowAnchor(shadowAnchor);
            if (!level.addFreshEntity(entity)) throw new IllegalStateException("Warship spawn rejected");
            for (CapturedShipBlock block : revalidated.blocks()) {
                BlockEntity current = level.getBlockEntity(block.worldPos());
                var currentTag = current == null ? null : current.saveWithFullMetadata(level.registryAccess());
                if (!level.getBlockState(block.worldPos()).equals(block.state())
                        || !java.util.Objects.equals(currentTag, block.blockEntityTag()))
                    throw new IllegalStateException("Warship changed during assembly");
                journal.mutate(block, before -> {
                    level.removeBlockEntity(before.worldPos());
                    // Defer neighbour updates until the complete transfer is committed.
                    if (!level.setBlock(before.worldPos(), Blocks.AIR.defaultBlockState(), WarshipShadowSpace.TRANSFER_FLAGS))
                        throw new IllegalStateException("Unable to clear warship block");
                });
            }
        } catch (RuntimeException failure) {
            entity.discard();
            try { journal.rollback(block -> restore(level, block)); }
            catch (RuntimeException rollbackFailure) {
                failure.addSuppressed(rollbackFailure);
                com.yichede.yichederrpg.YiCheDeRPG.LOGGER.error(
                        "Warship rollback incomplete; shadow recovery copy retained at {}", shadowAnchor, failure);
                owner.sendSystemMessage(Component.literal("戰艦回復未完成，已保留備份；請管理員查看伺服器記錄。"));
                return false;
            }
            try { shadowCopy.rollback(); }
            catch (RuntimeException rollbackFailure) { failure.addSuppressed(rollbackFailure); }
            com.yichede.yichederrpg.YiCheDeRPG.LOGGER.warn("Warship assembly cancelled and source restored", failure);
            owner.sendSystemMessage(Component.literal("戰艦組裝失敗，原船體已回復；詳細原因已記錄。"));
            return false;
        }
        journal.commit();
        shadowCopy.commit();
        WarshipShadowTickets.get(level.getServer()).claim(entity.getUUID(), shadowAnchor, shadowCopy.acquiredChunks());
        // Failures after commit must not duplicate already-transferred inventories.
        boolean initialized = postCommit("fuel network", () -> {
            entity.relinkFuelNetwork();
            for (ShipBlockData block : structure) {
                if (block.state().getBlock() instanceof WarshipEngineBlock)
                    entity.absorbEngineFuel(shadowLevel, block.localPos());
            }
        });
        // A failing third-party callback must not prevent the other blocks from being finalized.
        for (CapturedShipBlock block : revalidated.blocks()) {
            initialized &= postCommit("source neighbors " + block.worldPos(), () -> {
                block.state().affectNeighborsAfterRemoval(level, block.worldPos(), false);
                level.markAndNotifyBlock(block.worldPos(), null, block.state(), Blocks.AIR.defaultBlockState(),
                        Block.UPDATE_ALL, Block.UPDATE_LIMIT);
            });
        }
        for (ShipBlockData block : structure) {
            BlockPos target = shadowAnchor.offset(block.localPos());
            initialized &= postCommit("shadow initialization " + target, () -> {
                if (!shadowLevel.getBlockState(target).equals(block.state())) return;
                block.state().onPlace(shadowLevel, target, Blocks.AIR.defaultBlockState(), false);
                shadowLevel.markAndNotifyBlock(target, null, Blocks.AIR.defaultBlockState(), block.state(),
                        Block.UPDATE_ALL, Block.UPDATE_LIMIT);
            });
        }
        initialized &= postCommit("weapon mounts", entity::relinkWeaponMounts);
        initialized &= postCommit("shield network", entity::relinkShieldNetwork);
        if (!initialized) owner.sendSystemMessage(Component.literal("戰艦已搬移，但部分方塊初始化失敗；請查看伺服器記錄。"));

        entity.parkAfterAssembly();
        RpgNetworkBridge.sendToTrackingAndSelf(entity, SyncWarshipStructurePacket.from(entity));
        if (shadowLevel != null) {
            WarshipCompatibilityReport.inspect(shadowLevel, shadowAnchor, structure).sendTo(owner);
        }
        owner.sendSystemMessage(Component.translatable("message.yichederrpg.warship.launched",
                revalidated.mass(), revalidated.thrust(), revalidated.fuelTicks() / 20));
        return true;
    }

    private static void restore(ServerLevel level, CapturedShipBlock block) {
        if (!level.getBlockState(block.worldPos()).equals(block.state())
                && !level.setBlock(block.worldPos(), block.state(), WarshipShadowSpace.TRANSFER_FLAGS))
            throw new IllegalStateException("Cannot restore block " + block.worldPos());
        level.removeBlockEntity(block.worldPos());
        if (block.blockEntityTag() != null) {
            BlockEntity restored = BlockEntity.loadStatic(block.worldPos(), block.state(),
                    block.blockEntityTag().copy(), level.registryAccess());
            if (restored == null) throw new IllegalStateException("Cannot restore block entity " + block.worldPos());
            level.setBlockEntity(restored);
        }
    }

    private static boolean postCommit(String stage, Runnable operation) {
        try { operation.run(); return true; }
        catch (RuntimeException failure) {
            com.yichede.yichederrpg.YiCheDeRPG.LOGGER.warn("Warship committed; initialization failed at " + stage, failure);
            return false;
        }
    }
}
