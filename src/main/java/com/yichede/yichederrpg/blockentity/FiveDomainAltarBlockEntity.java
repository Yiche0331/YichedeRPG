package com.yichede.yichederrpg.blockentity;

import com.yichede.yichederrpg.fivedomain.FiveDomainBossManager;
import com.yichede.yichederrpg.fivedomain.FiveDomainCoreType;
import com.yichede.yichederrpg.registry.ModBlockEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public class FiveDomainAltarBlockEntity extends BlockEntity {
    private static final String CORE_TAG = "InsertedCore";
    private static final String LEGACY_CORES_TAG = "InsertedCores";

    @Nullable
    private FiveDomainCoreType insertedCore;

    public FiveDomainAltarBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.FIVE_DOMAIN_ALTAR.get(), pos, blockState);
    }

    public boolean handleCoreUse(Player player, ItemStack held) {
        FiveDomainCoreType type = FiveDomainCoreType.fromStack(held);
        if (type == null) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("請手持草原、雪地、沙漠、地獄或終界核心嵌入祭壇。")
                    .withStyle(ChatFormatting.GRAY), true);
            return true;
        }
        if (insertedCore != null) {
            return takeInsertedCore(player);
        }

        insertedCore = type;
        if (!player.getAbilities().instabuild) {
            held.shrink(1);
        }
        setChangedAndUpdate();

        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            FiveDomainBossManager.onAltarCoreChanged(serverLevel, worldPosition, serverPlayer);
        } else {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("已嵌入：" + type.displayName())
                    .withStyle(ChatFormatting.GREEN), false);
        }
        return true;
    }

    public boolean handleEmptyUse(Player player) {
        if (insertedCore != null) {
            return takeInsertedCore(player);
        }
        if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
            return true;
        }
        FiveDomainBossManager.describeOrRefreshRitual(serverPlayer, serverLevel, worldPosition);
        return true;
    }

    public boolean isComplete() {
        return insertedCore != null;
    }

    @Nullable
    public FiveDomainCoreType getInsertedCore() {
        return insertedCore;
    }

    public String insertedCoreName() {
        return insertedCore == null ? "無" : insertedCore.displayName();
    }

    public List<ItemStack> storedCoreStacks() {
        List<ItemStack> stacks = new ArrayList<>();
        if (insertedCore != null) {
            stacks.add(insertedCore.stack());
        }
        return stacks;
    }

    public void clearInsertedCore() {
        insertedCore = null;
        setChangedAndUpdate();
    }

    private boolean takeInsertedCore(Player player) {
        FiveDomainCoreType removed = insertedCore;
        if (removed == null) {
            return true;
        }
        if (level instanceof ServerLevel serverLevel && FiveDomainBossManager.hasActiveTrial(serverLevel, worldPosition)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player,
                    Component.literal("五域試煉進行中，祭壇核心正在維持通道。").withStyle(ChatFormatting.GRAY),
                    true);
            return true;
        }
        insertedCore = null;
        setChangedAndUpdate();

        ItemStack stack = removed.stack();
        if (!player.addItem(stack)) {
            player.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
        }
        player.getInventory().setChanged();

        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            FiveDomainBossManager.onAltarCoreRemoved(serverLevel, worldPosition, serverPlayer, removed);
        } else {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("已取出：" + removed.displayName())
                    .withStyle(ChatFormatting.YELLOW), true);
        }
        return true;
    }

    private void setChangedAndUpdate() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        if (insertedCore != null) {
            tag.putString(CORE_TAG, insertedCore.id());
        }
        return tag;
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        insertedCore = FiveDomainCoreType.byId(input.getStringOr(CORE_TAG, ""));
        if (insertedCore == null) {
            input.child(LEGACY_CORES_TAG).ifPresent(legacyCores -> {
                for (FiveDomainCoreType type : FiveDomainCoreType.values()) {
                    if (legacyCores.getBooleanOr(type.id(), false)) {
                        insertedCore = type;
                        break;
                    }
                }
            });
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (insertedCore != null) {
            output.putString(CORE_TAG, insertedCore.id());
        }
    }
}
