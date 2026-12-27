package com.yichede.yichederrpg.dungeon.client;

import com.yichede.yichederrpg.dungeon.*;
import com.yichede.yichederrpg.client.gui.RpgScreenBridge;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import com.yichede.yichederrpg.network.packet.dungeon.RequestEnterDungeonPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import java.util.Arrays;

/** One readable detail card, paginated by theme. */
public class DungeonSelectorScreen extends RpgScreenBridge {
    private static final DungeonManager.DungeonType[] TYPES = Arrays.stream(DungeonManager.DungeonType.values())
            .filter(t -> t != DungeonManager.DungeonType.ANCIENT_CAVE).toArray(DungeonManager.DungeonType[]::new);
    private int selected, challenge, difficulty;
    private int x, y, w, h;
    public DungeonSelectorScreen() { super(Component.literal("副本遠征")); }
    @Override protected void init() {
        w = Math.min(360, width - 12); h = Math.min(236, height - 12); x = (width - w) / 2; y = (height - h) / 2;
        button("◀", x + 8, y + 25, 28, () -> { selected = (selected + TYPES.length - 1) % TYPES.length; rebuildWidgets(); });
        button("▶", x + w - 36, y + 25, 28, () -> { selected = (selected + 1) % TYPES.length; rebuildWidgets(); });
        button(DungeonDifficulty.values()[difficulty].getDisplayName(), x + 8, y + 52, 80, () -> { difficulty = (difficulty + 1) % 3; rebuildWidgets(); });
        button("－", x + 96, y + 52, 26, () -> { challenge = Math.max(type().minLevel, shownLevel() - 25); rebuildWidgets(); });
        button("＋", x + w - 34, y + 52, 26, () -> { challenge = Math.min(500, shownLevel() + 25); rebuildWidgets(); });
        button(challenge == 0 ? "等級：自動" : "Lv." + challenge, x + 126, y + 52, Math.max(40, w - 164), () -> { challenge = 0; rebuildWidgets(); });
        button("全隊檢查並確認", x + 8, y + h - 28, w / 2 - 12, () -> {
            RpgNetworkBridge.sendToServer(new RequestEnterDungeonPacket(type().id, challenge, DungeonDifficulty.values()[difficulty].getId()));
            onClose();
        });
        button("關閉", x + w / 2 + 4, y + h - 28, w / 2 - 12, this::onClose);
    }
    private DungeonManager.DungeonType type() { return TYPES[selected]; }
    private int shownLevel() { return challenge == 0 ? Math.max(type().minLevel, minecraft.player == null ? 1 : minecraft.player.experienceLevel) : challenge; }
    private void button(String text, int x, int y, int width, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(text), b -> action.run()).bounds(x, y, width, 20).build());
    }
    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderTransparentBackground(graphics);
        graphics.fill(x, y, x + w, y + h, 0xEF101E28);
        graphics.drawCenteredString(font, title, width / 2, y + 9, 0xFFEACB85);
        graphics.drawCenteredString(font, Component.translatable("dungeon.yichederrpg." + type().id), width / 2, y + 31, 0xFFBFEFFF);
        String play = switch (type()) {
            case PLAINS, DESERT, ICE -> "探索事件 → 區域守衛 → 撤離";
            case NETHER -> "危險據點事件 → 首領 → 撤離";
            case END -> "摧毀水晶 → 終界龍 → 撤離";
            case END_OUTER -> "探索不同區域 → 回收資源 → 撤離";
            case RIFT -> "清除威脅與裂隙事件 → 守護者";
            case HERB_REALM -> "守護者 → 限時採集 → 撤離";
            default -> "洞府事件";
        };
        String[] lines = { play, "門票：每人 1 個 " + type().ticketItem.getName(new net.minecraft.world.item.ItemStack(type().ticketItem)).getString(),
                "缺票／離線：列出成員，整隊取消，不扣票。", "等級 " + type().minLevel + " 起；挑戰等級須全員達標。",
                "自動採全隊最高等；可選低等帶朋友。", "限時 30 分鐘；獎勵依挑戰等級與難度。",
                difficulty == 0 ? "普通：可重試；死亡掉落遵循世界設定。" : "遭遇重試 " + DungeonRules.retries(difficulty) + " 次；新增首領預警機制。",
                "斷線預設保留 180 秒；/rpg dungeon leave 撤離。" };
        int lineY = y + 80;
        for (String line : lines) {
            for (var wrapped : font.split(Component.literal(line), w - 18)) {
                if (lineY + 9 > y + h - 33) break;
                graphics.drawString(font, wrapped, x + 9, lineY, 0xFFE4E9EC, false); lineY += 12;
            }
        }
        super.renderWidgets(graphics, mouseX, mouseY, partialTick);
    }
    @Override public boolean isPauseScreen() { return false; }
}
