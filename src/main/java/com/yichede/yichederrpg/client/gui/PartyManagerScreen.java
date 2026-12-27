package com.yichede.yichederrpg.client.gui;

import com.yichede.yichederrpg.network.packet.party.PartyAcceptPacket;
import com.yichede.yichederrpg.network.packet.party.PartyCancelMatchPacket;
import com.yichede.yichederrpg.network.packet.party.PartyCreatePacket;
import com.yichede.yichederrpg.network.packet.party.PartyInvitePacket;
import com.yichede.yichederrpg.network.packet.party.PartyLeavePacket;
import com.yichede.yichederrpg.network.packet.party.PartyMatchPacket;
import com.yichede.yichederrpg.party.client.PartyClientData;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import net.minecraft.client.Minecraft;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public class PartyManagerScreen extends RpgScreenBridge {

    private static final Component TITLE = Component.translatable("screen.yichederrpg.party.title");
    private static final int PANEL = 0xEE1F1A16;
    private static final int PANEL_INNER = 0xF0E4D0AA;
    private static final int TEXT_DARK = 0xFF21170D;
    private static final int TEXT_MUTED = 0xFF5F5142;
    private static final int TEXT_GOLD = 0xFF8A5A10;
    private static final int TEXT_GREEN = 0xFF1E7A3A;

    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;
    private int leftX;
    private int rightX;
    private int listTop;
    private int columnW;

    private Button inviteButton;
    private Button leaveButton;
    private Button cancelButton;
    private UUID selectedPlayer;
    private final List<PlayerButton> playerButtons = new ArrayList<>();
    private final List<InviteButton> inviteButtons = new ArrayList<>();
    private long observedRevision = -1;

    public PartyManagerScreen() {
        super(TITLE);
    }

    public static void open() {
        com.yichede.yichederrpg.client.RpgClientBridge.setScreen(new PartyManagerScreen());
    }

    @Override
    protected void init() {
        computeLayout();
        boolean inParty = PartyClientData.isInParty();
        boolean isMatching = PartyClientData.isMatching();
        observedRevision = PartyClientData.revision();

        int controlsY = panelY + 46;
        this.addRenderableWidget(Button.builder(Component.translatable("screen.yichederrpg.party.create"), b -> sendCreate())
                .bounds(leftX, controlsY, 110, 20)
                .build()).active = !inParty && !isMatching;

        this.addRenderableWidget(Button.builder(Component.translatable("screen.yichederrpg.party.match"), b -> sendMatch())
                .bounds(leftX + 118, controlsY, 110, 20)
                .build()).active = !inParty && !isMatching;

        cancelButton = Button.builder(Component.translatable("screen.yichederrpg.party.cancel_match"), b -> sendCancelMatch())
                .bounds(rightX, controlsY, 110, 20)
                .build();
        cancelButton.active = !inParty && isMatching;
        this.addRenderableWidget(cancelButton);

        leaveButton = Button.builder(Component.translatable("screen.yichederrpg.party.leave"), b -> sendLeave())
                .bounds(rightX + 118, controlsY, 110, 20)
                .build();
        leaveButton.active = inParty;
        this.addRenderableWidget(leaveButton);

        rebuildPlayerButtons();
        rebuildInviteButtons();

        inviteButton = Button.builder(Component.translatable("screen.yichederrpg.party.invite_selected"), b -> {
            if (selectedPlayer != null) {
                sendInvite(selectedPlayer);
            }
        }).bounds(leftX, panelY + panelH - 32, 140, 20).build();
        inviteButton.active = false;
        this.addRenderableWidget(inviteButton);
    }

    @Override
    public void tick() {
        super.tick();
        if (observedRevision != PartyClientData.revision()) {
            clearWidgets();
            playerButtons.clear();
            inviteButtons.clear();
            init();
        }
    }

    private void computeLayout() {
        panelW = Math.min(560, this.width - 40);
        panelH = Math.min(330, this.height - 40);
        panelX = (this.width - panelW) / 2;
        panelY = 24;
        leftX = panelX + 20;
        rightX = panelX + panelW / 2 + 12;
        columnW = panelW / 2 - 32;
        listTop = panelY + 104;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderTransparentBackground(graphics);
        computeLayout();
        drawPanel(graphics, panelX, panelY, panelW, panelH);

        graphics.drawCenteredString(this.font, this.title, this.width / 2, panelY + 12, TEXT_DARK);
        Component status = PartyClientData.isMatching()
                ? Component.translatable("screen.yichederrpg.party.match_waiting", PartyClientData.elapsedSeconds())
                : PartyClientData.isInParty()
                ? Component.translatable("screen.yichederrpg.party.status_in_party")
                : Component.translatable("screen.yichederrpg.party.status_not_in_party");
        graphics.drawCenteredString(this.font, Component.translatable("screen.yichederrpg.party.status", status), this.width / 2, panelY + 28,
                PartyClientData.isInParty() ? TEXT_GREEN : TEXT_MUTED);
        Component cost = PartyClientData.pendingRefund() > 0
                ? Component.translatable("screen.yichederrpg.party.refund_pending", PartyClientData.pendingRefund())
                : Component.translatable("screen.yichederrpg.party.match_cost");
        graphics.drawCenteredString(this.font, cost, this.width / 2, panelY + 73, TEXT_MUTED);

        graphics.drawString(this.font, Component.translatable("screen.yichederrpg.party.online_players"), leftX, listTop - 16, TEXT_GOLD, false);
        graphics.drawString(this.font, Component.translatable("screen.yichederrpg.party.pending_invites"), rightX, listTop - 16, TEXT_GOLD, false);
        if (playerButtons.isEmpty()) {
            graphics.drawString(this.font, Component.translatable("screen.yichederrpg.party.no_players"), leftX + 4, listTop + 4, TEXT_MUTED, false);
        }
        if (inviteButtons.isEmpty()) {
            graphics.drawString(this.font, Component.translatable("screen.yichederrpg.party.no_invites"), rightX + 4, listTop + 4, TEXT_MUTED, false);
        }

        renderWidgets(graphics, mouseX, mouseY, partialTick);
    }

    private void sendCreate() {
        RpgNetworkBridge.sendToServer(new PartyCreatePacket());
        this.onClose();
    }

    private void sendMatch() {
        RpgNetworkBridge.sendToServer(new PartyMatchPacket());
    }

    private void sendCancelMatch() {
        RpgNetworkBridge.sendToServer(new PartyCancelMatchPacket());
        cancelButton.active = false;
    }

    private void sendInvite(UUID target) {
        RpgNetworkBridge.sendToServer(new PartyInvitePacket(target));
        inviteButton.active = false;
        selectedPlayer = null;
    }

    private void sendLeave() {
        RpgNetworkBridge.sendToServer(new PartyLeavePacket());
        this.onClose();
    }

    private void sendAccept(UUID partyId) {
        RpgNetworkBridge.sendToServer(new PartyAcceptPacket(partyId));
        this.onClose();
    }

    private void rebuildPlayerButtons() {
        this.playerButtons.forEach(this::removeWidget);
        this.playerButtons.clear();
        this.selectedPlayer = null;
        if (inviteButton != null) {
            inviteButton.active = false;
        }

        var conn = Minecraft.getInstance().getConnection();
        if (conn == null) {
            return;
        }

        UUID selfId = this.minecraft.player != null ? this.minecraft.player.getUUID() : null;
        List<PlayerInfo> infos = conn.getOnlinePlayers().stream()
                .sorted(Comparator.comparing(info -> info.getProfile().name(), String.CASE_INSENSITIVE_ORDER))
                .toList();

        int y = listTop;
        int bottom = panelY + panelH - 58;
        for (PlayerInfo info : infos) {
            UUID id = info.getProfile().id();
            if (selfId != null && selfId.equals(id)) {
                continue;
            }
            if (y + 20 > bottom) {
                break;
            }
            Component name = info.getTabListDisplayName() != null
                    ? info.getTabListDisplayName()
                    : Component.literal(info.getProfile().name());
            PlayerButton btn = new PlayerButton(leftX, y, columnW, 20, name, id);
            this.playerButtons.add(btn);
            this.addRenderableWidget(btn);
            y += 22;
        }
    }

    private void rebuildInviteButtons() {
        this.inviteButtons.forEach(this::removeWidget);
        this.inviteButtons.clear();

        int y = listTop;
        int bottom = panelY + panelH - 58;
        for (UUID partyId : PartyClientData.getPendingInvites()) {
            if (y + 20 > bottom) {
                break;
            }
            InviteButton btn = new InviteButton(rightX, y, columnW, 20,
                    Component.translatable("screen.yichederrpg.party.invite_label", partyId.toString().substring(0, 8)),
                    partyId);
            this.inviteButtons.add(btn);
            this.addRenderableWidget(btn);
            y += 22;
        }
    }

    protected void renderWidgets(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        super.renderWidgets(graphics, mouseX, mouseY, partialTicks);
    }

    private void drawPanel(GuiGraphics graphics, int x, int y, int w, int h) {
        graphics.fill(x, y, x + w, y + h, PANEL);
        graphics.fill(x + 2, y + 2, x + w - 2, y + h - 2, PANEL_INNER);
        graphics.fill(x + 2, y + 2, x + w - 2, y + 4, 0x80FFFFFF);
        graphics.fill(x + 2, y + h - 4, x + w - 2, y + h - 2, 0x55000000);
    }

    private class PlayerButton extends Button {
        private final UUID playerId;

        PlayerButton(int x, int y, int w, int h, Component label, UUID id) {
            super(x, y, w, h, label, b -> ((PlayerButton) b).handlePress(), DEFAULT_NARRATION);
            this.playerId = id;
        }

        private void handlePress() {
            selectedPlayer = this.playerId;
            inviteButton.active = PartyClientData.isInParty();
            for (PlayerButton btn : playerButtons) {
                String base = stripMarkers(btn.getMessage().getString());
                btn.setMessage(btn == this
                        ? Component.translatable("screen.yichederrpg.party.selected_player", base)
                        : Component.literal(base));
            }
        }

        private String stripMarkers(String text) {
            return text.replace(">> ", "").replace(" <<", "");
        }

        @Override
        protected void extractContents(net.minecraft.client.gui.GuiGraphicsExtractor graphics) {
            this.extractDefaultSprite(graphics);
            this.extractDefaultLabel(graphics.textRendererForWidget(this, net.minecraft.client.gui.GuiGraphicsExtractor.HoveredTextEffects.NONE));
        }
    }

    private class InviteButton extends Button {
        @SuppressWarnings("unused")
        private final UUID partyId;

        InviteButton(int x, int y, int w, int h, Component label, UUID id) {
            super(x, y, w, h, label, b -> sendAccept(id), DEFAULT_NARRATION);
            this.partyId = id;
        }

        @Override
        protected void extractContents(net.minecraft.client.gui.GuiGraphicsExtractor graphics) {
            this.extractDefaultSprite(graphics);
            this.extractDefaultLabel(graphics.textRendererForWidget(this, net.minecraft.client.gui.GuiGraphicsExtractor.HoveredTextEffects.NONE));
        }
    }
}
