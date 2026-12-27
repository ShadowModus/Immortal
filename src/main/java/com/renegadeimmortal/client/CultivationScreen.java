package com.renegadeimmortal.client;

import com.renegadeimmortal.network.BreakthroughPacket;
import com.renegadeimmortal.network.NetworkHandler;
import com.renegadeimmortal.network.ToggleMeditationPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Cultivation status presented inside the Xianxia inheritance interface. */
public final class CultivationScreen extends Screen {
    private static final int PANEL_WIDTH = 560;
    private static final int PANEL_HEIGHT = 370;

    public CultivationScreen() {
        super(Component.translatable("screen.renegadeimmortal.cultivation"));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, 0xB8071112);
        int w = Math.min(PANEL_WIDTH, width - 16);
        int h = Math.min(PANEL_HEIGHT, height - 16);
        int x = (width - w) / 2;
        int y = (height - h) / 2;

        XianxiaGui.drawWindow(g, x, y, w, h);
        int ribbonW = Math.min(370, w - 80);
        XianxiaGui.drawTitle(g, x + (w - ribbonW) / 2, y + 8, ribbonW, 62);
        g.drawCenteredString(font, title, x + w / 2, y + 25, 0xFFFFE7B5);
        g.drawCenteredString(font, Component.literal("НАСЛЕДИЕ ВНУТРЕННЕГО ПУТИ"),
                x + w / 2, y + 48, 0xFFD8C9A6);

        int top = y + 82;
        int leftX = x + 28;
        int gap = 18;
        int colW = (w - 56 - gap) / 2;
        int rightX = leftX + colW + gap;
        int bodyH = h - 151;

        g.fill(leftX, top, leftX + colW, top + bodyH, 0x9A071313);
        g.fill(rightX, top, rightX + colW, top + bodyH, 0x9A071313);
        g.fill(leftX + 12, top + 32, leftX + colW - 12, top + 33, 0x88C9A96D);
        g.fill(rightX + 12, top + 32, rightX + colW - 12, top + 33, 0x88C9A96D);

        g.drawCenteredString(font, Component.literal("ПУТЬ КУЛЬТИВАЦИИ"),
                leftX + colW / 2, top + 13, 0xFFFFD98A);
        int tx = leftX + 17;
        int ty = top + 48;
        g.drawString(font, Component.literal("Текущая ступень"), tx, ty, 0xFFB7D9C6);
        g.drawString(font, Component.literal(ClientCultivationData.getStage()),
                tx, ty + 17, 0xFFFFE6B0);
        g.drawString(font, Component.literal("Уровень " + ClientCultivationData.getLevel() + " / 15"),
                tx, ty + 43, 0xFFE7D8B8);
        g.drawString(font, Component.literal("Накопленная Ци"), tx, ty + 76, 0xFFB7D9C6);
        g.drawString(font, Component.literal(ClientCultivationData.getQi() + " / " +
                ClientCultivationData.getMaxQi()), tx, ty + 94, 0xFFFFE6B0);
        int qi = (int) Math.min(100L, ClientCultivationData.getQi() * 100L /
                Math.max(1L, ClientCultivationData.getMaxQi()));
        drawBar(g, tx, ty + 115, colW - 34, qi, 0xFF6FBF98);
        g.drawString(font, Component.literal("Подготовка основы"), tx, ty + 145, 0xFFB7D9C6);
        int prep = ClientCultivationData.getPreparation();
        g.drawString(font, Component.literal(prep + " / 100"), tx, ty + 163, 0xFFFFE6B0);
        drawBar(g, tx, ty + 184, colW - 34, prep, 0xFFC9A96D);

        g.drawCenteredString(font, Component.literal("СОСТОЯНИЕ ДУХА"),
                rightX + colW / 2, top + 13, 0xFFFFD98A);
        int rx = rightX + 17;
        int ry = top + 51;
        boolean meditating = ClientCultivationData.isMeditating();
        g.drawString(font, Component.literal("Состояние: " +
                (meditating ? "медитация" : "покой")), rx, ry,
                meditating ? 0xFF8FE0B2 : 0xFFE7D8B8);
        g.drawString(font, Component.literal("Условие прорыва"), rx, ry + 34, 0xFFFFD98A);
        drawWrapped(g, "Полный запас Ци и подготовка основы не менее 25%.",
                rx, ry + 55, colW - 34, 12, 0xFFE7D8B8);
        drawWrapped(g, "Чем глубже подготовка, тем устойчивее духовная основа.",
                rx, ry + 105, colW - 34, 12, 0xFFE7D8B8);
        g.fill(rx, ry + 160, rightX + colW - 17, ry + 161, 0x66C9A96D);
        drawWrapped(g, "Сохраняй спокойствие духа. Не торопи свой путь.",
                rx, ry + 177, colW - 34, 12, 0xFFB7D9C6);

        int buttonY = y + h - 48;
        int buttonGap = 8;
        int buttonW = (w - 56 - buttonGap * 2) / 3;
        drawActionButton(g, x + 28, buttonY, buttonW, 34,
                meditating ? "Завершить медитацию" : "Начать медитацию", mouseX, mouseY, true);
        drawActionButton(g, x + 28 + buttonW + buttonGap, buttonY, buttonW, 34,
                "Совершить прорыв", mouseX, mouseY, ClientCultivationData.canBreakthrough());
        drawActionButton(g, x + 28 + (buttonW + buttonGap) * 2, buttonY, buttonW, 34,
                "Меридианы", mouseX, mouseY, true);
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void drawBar(GuiGraphics g, int x, int y, int w, int value, int color) {
        int amount = w * Math.max(0, Math.min(100, value)) / 100;
        g.fill(x, y, x + w, y + 7, 0xFF07100F);
        g.fill(x, y, x + amount, y + 7, color);
        if (amount > 0) g.fill(x, y, x + amount, y + 2, 0x99E6F4D6);
    }

    private void drawWrapped(GuiGraphics g, String value, int x, int y,
                             int maxWidth, int lineHeight, int color) {
        for (var line : font.split(Component.literal(value), maxWidth)) {
            g.drawString(font, line, x, y, color);
            y += lineHeight;
        }
    }

    private void drawActionButton(GuiGraphics g, int x, int y, int w, int h, String label,
                                  int mouseX, int mouseY, boolean enabled) {
        boolean hovered = enabled && mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
        XianxiaGui.drawButton(g, x, y, w, h, hovered, false);
        if (!enabled) g.fill(x + 4, y + 4, x + w - 4, y + h - 4, 0x77505050);
        g.drawCenteredString(font, Component.literal(label), x + w / 2, y + (h - 8) / 2,
                enabled ? 0xFF34291B : 0xFF8A887F);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        int w = Math.min(PANEL_WIDTH, width - 16);
        int h = Math.min(PANEL_HEIGHT, height - 16);
        int x = (width - w) / 2;
        int y = (height - h) / 2;
        int buttonY = y + h - 48;
        int gap = 8;
        int buttonW = (w - 56 - gap * 2) / 3;
        if (inside(mouseX, mouseY, x + 28, buttonY, buttonW, 34)) {
            NetworkHandler.sendToServer(new ToggleMeditationPacket());
            return true;
        }
        if (inside(mouseX, mouseY, x + 28 + buttonW + gap, buttonY, buttonW, 34)) {
            if (ClientCultivationData.canBreakthrough()) NetworkHandler.sendToServer(new BreakthroughPacket());
            return true;
        }
        if (inside(mouseX, mouseY, x + 28 + (buttonW + gap) * 2, buttonY, buttonW, 34)) {
            minecraft.setScreen(new MeridianScreen());
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
