package com.yichede.yichederrpg.warship.client;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.client.RpgClientBridge;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import com.yichede.yichederrpg.warship.SpiritWarshipEntity;
import com.yichede.yichederrpg.warship.WarshipWeaponMountEntity;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.List;

public final class WarshipControlOverlay {
    public static final Identifier LAYER =
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "warship_controls");

    private static final int LINE_HEIGHT = 11;
    private static final int PADDING_X = 7;
    private static final int PADDING_Y = 5;

    private WarshipControlOverlay() {
    }

    public static void render(GuiGraphicsExtractor graphics) {
        render(new GuiGraphics(graphics), graphics.deltaTracker());
    }

    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null
                || RpgClientBridge.hideGui()
                || RpgClientBridge.hasScreen()) {
            return;
        }
        WarshipWeaponMountEntity weaponMount =
                minecraft.player.getVehicle() instanceof WarshipWeaponMountEntity mount ? mount : null;
        SpiritWarshipEntity warship = minecraft.player.getVehicle() instanceof SpiritWarshipEntity ship
                ? ship : weaponMount == null ? null : weaponMount.parentShip();
        if (warship == null) {
            return;
        }

        Component forward = minecraft.options.keyUp.getTranslatedKeyMessage();
        Component backward = minecraft.options.keyDown.getTranslatedKeyMessage();
        Component left = minecraft.options.keyLeft.getTranslatedKeyMessage();
        Component right = minecraft.options.keyRight.getTranslatedKeyMessage();
        Component jump = minecraft.options.keyJump.getTranslatedKeyMessage();
        Component shift = minecraft.options.keyShift.getTranslatedKeyMessage();
        Component sprint = minecraft.options.keySprint.getTranslatedKeyMessage();

        List<Component> lines;
        if (weaponMount != null) {
            lines = List.of(
                    Component.translatable("hud.yichederrpg.warship.gunner.title",
                            Component.translatable("block.yichederrpg.warship_" + weaponMount.type().id())),
                    Component.translatable("hud.yichederrpg.warship.gunner.fire",
                            minecraft.options.keyAttack.getTranslatedKeyMessage()),
                    Component.translatable("hud.yichederrpg.warship.gunner.lock",
                            minecraft.options.keyUse.getTranslatedKeyMessage()),
                    Component.translatable("hud.yichederrpg.warship.gunner.exit", shift),
                    Component.translatable("hud.yichederrpg.warship.gunner.status",
                            weaponMount.cooldown(), weaponMount.targetId() >= 0
                                    ? Component.translatable("hud.yichederrpg.warship.locked")
                                    : Component.translatable("hud.yichederrpg.warship.unlocked")),
                    Component.translatable("hud.yichederrpg.warship.integrity",
                            warship.integrity(), warship.maxIntegrity()),
                    shieldLine(warship)
            );
        } else {
            lines = List.of(
                    Component.translatable("hud.yichederrpg.warship.controls.title"),
                    Component.translatable("hud.yichederrpg.warship.controls.navigation",
                            minecraft.options.keyUse.getTranslatedKeyMessage(),
                            Component.translatable("screen.yichederrpg.warship_core.operation." + warship.operationState())),
                    Component.translatable("hud.yichederrpg.warship.controls.horizontal",
                            forward, backward, left, right),
                    Component.translatable("hud.yichederrpg.warship.controls.vertical", jump, shift),
                    Component.translatable("hud.yichederrpg.warship.controls.boost", sprint, forward),
                    Component.translatable("hud.yichederrpg.warship.railgun.fire",
                            minecraft.options.keyAttack.getTranslatedKeyMessage(), warship.railgunCooldown()),
                    Component.translatable("hud.yichederrpg.warship.integrity",
                            warship.integrity(), warship.maxIntegrity()),
                    shieldLine(warship),
                    Component.translatable("hud.yichederrpg.warship.controls.dismount", jump, shift)
            );
        }

        int contentWidth = 0;
        for (Component line : lines) {
            contentWidth = Math.max(contentWidth, minecraft.font.width(line));
        }
        int boxWidth = contentWidth + PADDING_X * 2;
        int boxHeight = lines.size() * LINE_HEIGHT + PADDING_Y * 2 - 2;
        int x = (graphics.guiWidth() - boxWidth) / 2;
        int y = graphics.guiHeight() - boxHeight - 58;

        graphics.fill(x, y, x + boxWidth, y + boxHeight, 0xB0101820);
        drawOutline(graphics, x, y, boxWidth, boxHeight, 0xCC55DDEE);
        graphics.fill(x + 1, y + 1, x + boxWidth - 1, y + 3, 0xAAE6B85C);

        int textY = y + PADDING_Y;
        for (int i = 0; i < lines.size(); i++) {
            Component line = lines.get(i);
            int color = i == 0 ? 0xFFFFD77A : 0xFFE4F8FF;
            graphics.drawCenteredString(minecraft.font, line, graphics.guiWidth() / 2, textY, color);
            textY += LINE_HEIGHT;
        }
    }

    private static void drawOutline(GuiGraphics graphics, int x, int y, int width, int height, int color) {
        graphics.fill(x, y, x + width, y + 1, color);
        graphics.fill(x, y + height - 1, x + width, y + height, color);
        graphics.fill(x, y, x + 1, y + height, color);
        graphics.fill(x + width - 1, y, x + width, y + height, color);
    }

    private static Component shieldLine(SpiritWarshipEntity warship) {
        Component status;
        if (warship.maxShield() <= 0) {
            status = Component.translatable("hud.yichederrpg.warship.shield.uninstalled");
        } else if (warship.isDisabled()) {
            status = Component.translatable("hud.yichederrpg.warship.shield.offline");
        } else if (warship.shieldRechargeDelay() > 0) {
            status = Component.translatable("hud.yichederrpg.warship.shield.delay",
                    Math.max(1, (warship.shieldRechargeDelay() + 19) / 20));
        } else if (warship.shield() < warship.maxShield()) {
            status = Component.translatable("hud.yichederrpg.warship.shield.recharging");
        } else {
            status = Component.translatable("hud.yichederrpg.warship.shield.stable");
        }
        return Component.translatable("hud.yichederrpg.warship.shield",
                warship.shield(), warship.maxShield(), status);
    }
}
