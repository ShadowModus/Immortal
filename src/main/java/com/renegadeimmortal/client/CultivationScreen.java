package com.renegadeimmortal.client;

import com.renegadeimmortal.network.BreakthroughPacket;
import com.renegadeimmortal.network.NetworkHandler;
import com.renegadeimmortal.network.ToggleMeditationPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Cultivation status displayed on an ancient jade inheritance artifact. */
public final class CultivationScreen extends Screen {
    private static final int PANEL_WIDTH = 520;
    private static final int PANEL_HEIGHT = 326;
    private static final ResourceLocation HERITAGE_PANEL = new ResourceLocation("renegadeimmortal", "textures/gui/heritage_panel.png");

    public CultivationScreen() {
        super(Component.translatable("screen.renegadeimmortal.cultivation"));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int w = Math.min(PANEL_WIDTH, width - 16);
        int h = Math.min(PANEL_HEIGHT, height - 16);
        int x = (width - w) / 2;
        int y = (height - h) / 2;

        drawJadeArtifact(g, x, y, w, h);
        g.drawCenteredString(font, title, x + w / 2, y + 15, 0xFFFFD98A);
        g.drawCenteredString(font, Component.literal("НАСЛЕДИЕ ВНУТРЕННЕГО ПУТИ"),
                x + w / 2, y + 30, 0xFFB7D9C6);
        drawSeal(g, x + w / 2, y + 48, 5);

        int left = x + 24;
        int right = x + w - 24;
        int top = y + 63;
        int colGap = 16;
        int colW = (w - 48 - colGap) / 2;
        int leftRight = left + colW;
        int rightLeft = leftRight + colGap;
        drawJadePanel(g, left, top, colW, h - 119);
        drawJadePanel(g, rightLeft, top, colW, h - 119);

        g.drawCenteredString(font, Component.literal("ПУТЬ КУЛЬТИВАЦИИ"),
                left + colW / 2, top + 12, 0xFFFFD98A);
        int tx = left + 17;
        int ty = top + 35;
        g.drawString(font, Component.literal("Текущая ступень"), tx, ty, 0xFFB7D9C6);
        g.drawString(font, Component.literal(ClientCultivationData.getStage()),
                tx, ty + 15, 0xFFFFE6B0);
        g.drawString(font, Component.literal("Уровень " + ClientCultivationData.getLevel() + " / 15"),
                tx, ty + 37, 0xFFE7D8B8);
        drawQiOrb(g, left + colW - 43, ty + 20, 17,
                (int) Math.min(100L, ClientCultivationData.getQi() * 100L /
                        Math.max(1L, ClientCultivationData.getMaxQi())));
        g.drawString(font, Component.literal("Накопленная Ци"), tx, ty + 67, 0xFFB7D9C6);
        g.drawString(font, Component.literal(ClientCultivationData.getQi() + " / " +
                ClientCultivationData.getMaxQi()), tx, ty + 83, 0xFFFFE6B0);
        drawQiBar(g, tx, ty + 101, colW - 34,
                (int) Math.min(100L, ClientCultivationData.getQi() * 100L /
                        Math.max(1L, ClientCultivationData.getMaxQi())));
        g.drawString(font, Component.literal("Подготовка основы"), tx, ty + 124, 0xFFB7D9C6);
        int preparation = ClientCultivationData.getPreparation();
        g.drawString(font, Component.literal(preparation + " / 100"), tx, ty + 140, 0xFFFFE6B0);
        drawPreparationSeal(g, left + colW - 48, ty + 143, preparation);

        g.drawCenteredString(font, Component.literal("СОСТОЯНИЕ ДУХА"),
                rightLeft + colW / 2, top + 12, 0xFFFFD98A);
        int rx = rightLeft + 17;
        int ry = top + 39;
        boolean meditating = ClientCultivationData.isMeditating();
        g.drawString(font, Component.literal("Состояние: " +
                (meditating ? "медитация" : "покой")), rx, ry,
                meditating ? 0xFF8FE0B2 : 0xFFE7D8B8);
        g.drawString(font, Component.literal("Условие прорыва"), rx, ry + 31, 0xFFFFD98A);
        drawWrapped(g, "Необходим полный запас Ци и подготовка основы не менее 25%.",
                rx, ry + 49, colW - 34, 12, 0xFFE7D8B8);
        drawWrapped(g, "Чем глубже подготовка, тем выше вероятность успешного прорыва.",
                rx, ry + 96, colW - 34, 12, 0xFFE7D8B8);
        g.fill(rx, ry + 147, rightLeft + colW - 17, ry + 148, 0x668AC9A7);
        drawWrapped(g, "Сохраняй спокойствие духа. Не торопи свой путь.",
                rx, ry + 162, colW - 34, 12, 0xFFB7D9C6);

        int buttonY = y + h - 43;
        int gap = 8;
        int buttonW = (w - 48 - gap * 2) / 3;
        drawJadeButton(g, x + 24, buttonY, buttonW, 27,
                meditating ? "Завершить медитацию" : "Начать медитацию", mouseX, mouseY, true);
        drawJadeButton(g, x + 24 + buttonW + gap, buttonY, buttonW, 27,
                "Совершить прорыв", mouseX, mouseY, ClientCultivationData.canBreakthrough());
        drawJadeButton(g, x + 24 + (buttonW + gap) * 2, buttonY, buttonW, 27,
                "Меридианы", mouseX, mouseY, true);
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void drawJadeArtifact(GuiGraphics g, int x, int y, int w, int h) {
        // Painted mountain-and-jade artwork replaces the old stack of flat colored rectangles.
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(w / 64.0F, h / 40.0F, 1.0F);
        g.blit(HERITAGE_PANEL, 0, 0, 0, 0, 64, 40, 64, 40);
        g.pose().popPose();
    }

    private void drawJadePanel(GuiGraphics g, int x, int y, int w, int h) {
        // Soft ink wash only; the illustrated texture remains visible underneath.
        g.fill(x, y, x + w, y + h, 0x8A071412);
    }

    private void drawSeal(GuiGraphics g, int cx, int cy, int r) {
        g.fill(cx - r - 2, cy - r - 2, cx + r + 2, cy + r + 2, 0xFFD8B36B);
        g.fill(cx - r, cy - r, cx + r, cy + r, 0xFF17433D);
        g.fill(cx - 1, cy - r + 2, cx + 2, cy + r - 2, 0xFFFFD98A);
        g.fill(cx - r + 2, cy - 1, cx + r - 2, cy + 2, 0xFFFFD98A);
    }

    private void drawQiOrb(GuiGraphics g, int cx, int cy, int r, int qi) {
        g.fill(cx - r - 3, cy - r - 3, cx + r + 3, cy + r + 3, 0xFFD8B36B);
        g.fill(cx - r, cy - r, cx + r, cy + r, 0xFF071A1D);
        g.fill(cx - r + 3, cy - r + 3, cx + r - 3, cy + r - 3, 0xFF286B5A);
        int inner = Math.max(2, (r - 5) * Math.max(0, Math.min(100, qi)) / 100);
        g.fill(cx - inner, cy - inner, cx + inner, cy + inner, 0xFF9BE5B8);
        g.fill(cx - 2, cy - r + 4, cx + 2, cy + r - 4, 0xAAE8FFD8);
    }

    private void drawPreparationSeal(GuiGraphics g, int cx, int cy, int value) {
        drawSeal(g, cx, cy, 13);
        int marks = Math.max(0, Math.min(8, value / 13));
        for (int i = 0; i < marks; i++) {
            double angle = Math.PI * 2 * i / 8.0;
            int px = cx + (int) (Math.cos(angle) * 19);
            int py = cy + (int) (Math.sin(angle) * 19);
            g.fill(px - 2, py - 2, px + 2, py + 2, 0xFFFFD98A);
        }
    }

    private void drawQiBar(GuiGraphics g, int x, int y, int w, int value) {
        int amount = w * Math.max(0, Math.min(100, value)) / 100;
        g.fill(x, y, x + w, y + 7, 0xFF06191B);
        g.fill(x, y, x + amount, y + 7, 0xFF3F9B78);
        g.fill(x, y, x + amount, y + 2, 0xFFB0F0C5);
        g.fill(x, y + 6, x + w, y + 7, 0xFFB98D48);
    }

    private void drawWrapped(GuiGraphics g, String value, int x, int y, int maxWidth, int lineHeight, int color) {
        for (var line : font.split(Component.literal(value), maxWidth)) {
            g.drawString(font, line, x, y, color);
            y += lineHeight;
        }
    }

    private void drawJadeButton(GuiGraphics g, int x, int y, int w, int h, String label,
                                int mouseX, int mouseY, boolean enabled) {
        boolean hovered = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
        int shade = enabled ? (hovered ? 0xAA9A713F : 0x883B3223) : 0x88303030;
        g.fill(x, y, x + w, y + h, shade);
        g.drawCenteredString(font, Component.literal(label), x + w / 2, y + (h - 8) / 2,
                enabled ? 0xFFFFE6B0 : 0xFF8C9586);
        if (hovered && enabled) g.fill(x + 8, y + h - 2, x + w - 8, y + h - 1, 0xFFFFD98A);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        int w = Math.min(PANEL_WIDTH, width - 16);
        int h = Math.min(PANEL_HEIGHT, height - 16);
        int x = (width - w) / 2;
        int y = (height - h) / 2;
        int buttonY = y + h - 43;
        int gap = 8;
        int buttonW = (w - 48 - gap * 2) / 3;
        if (inside(mouseX, mouseY, x + 24, buttonY, buttonW, 27)) {
            NetworkHandler.sendToServer(new ToggleMeditationPacket());
            return true;
        }
        if (inside(mouseX, mouseY, x + 24 + buttonW + gap, buttonY, buttonW, 27)) {
            if (ClientCultivationData.canBreakthrough()) NetworkHandler.sendToServer(new BreakthroughPacket());
            return true;
        }
        if (inside(mouseX, mouseY, x + 24 + (buttonW + gap) * 2, buttonY, buttonW, 27)) {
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
