package com.renegadeimmortal.client;

import com.renegadeimmortal.network.BreakthroughPacket;
import com.renegadeimmortal.network.NetworkHandler;
import com.renegadeimmortal.network.ToggleMeditationPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Main cultivation screen: a readable, illustrated page in an ancient cultivation manual. */
public final class CultivationScreen extends Screen {
    private static final int BOOK_WIDTH = 520;
    private static final int BOOK_HEIGHT = 340;
    private int bookLeft;
    private int bookTop;

    public CultivationScreen() {
        super(Component.translatable("screen.renegadeimmortal.cultivation"));
    }

    private static Component readable(String value) {
        return Component.literal(value).withStyle(style -> style.withFont(new ResourceLocation("minecraft", "uniform")));
    }

    @Override
    protected void init() {
        bookLeft = (width - Math.min(BOOK_WIDTH, width - 12)) / 2;
        bookTop = (height - Math.min(BOOK_HEIGHT, height - 12)) / 2;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int w = Math.min(BOOK_WIDTH, width - 12);
        int h = Math.min(BOOK_HEIGHT, height - 12);
        int x = (width - w) / 2;
        int y = (height - h) / 2;
        bookLeft = x;
        bookTop = y;

        drawBook(g, x, y, w, h);
        g.drawCenteredString(font, title.copy().withStyle(s -> s.withFont(new ResourceLocation("minecraft", "uniform"))),
                x + w / 2, y + 15, 0xFF49301E);
        g.drawCenteredString(font, readable("ТРАКТАТ О ПУТИ БЕССМЕРТНОГО"),
                x + w / 2, y + 31, 0xFF765333);
        g.fill(x + 28, y + 47, x + w - 28, y + 48, 0xFFB18A52);
        g.fill(x + w / 2 - 3, y + 44, x + w / 2 + 3, y + 51, 0xFF8A6238);

        int pageTop = y + 58;
        int pageBottom = y + h - 54;
        int pageHeight = pageBottom - pageTop;
        int leftX = x + 24;
        int gap = 18;
        int pageWidth = (w - 48 - gap) / 2;
        int rightX = leftX + pageWidth + gap;
        drawPage(g, leftX, pageTop, pageWidth, pageHeight);
        drawPage(g, rightX, pageTop, pageWidth, pageHeight);

        g.drawCenteredString(font, readable("ОСНОВА КУЛЬТИВАЦИИ"),
                leftX + pageWidth / 2, pageTop + 12, 0xFF79512C);
        int tx = leftX + 18;
        int ty = pageTop + 38;
        g.drawString(font, readable("Текущая ступень"), tx, ty, 0xFF765333);
        g.drawString(font, readable(ClientCultivationData.getStage()), tx, ty + 16, 0xFF35271C);
        g.drawString(font, readable("Уровень: " + ClientCultivationData.getLevel() + " / 15"),
                tx, ty + 39, 0xFF59432D);
        g.drawString(font, readable("Накопленная Ци"), tx, ty + 67, 0xFF765333);
        g.drawString(font, readable(ClientCultivationData.getQi() + " / " + ClientCultivationData.getMaxQi()),
                tx, ty + 84, 0xFF35271C);
        long maxQi = Math.max(1L, ClientCultivationData.getMaxQi());
        drawInkBar(g, tx, ty + 104, pageWidth - 36,
                (int) Math.min(100L, ClientCultivationData.getQi() * 100L / maxQi));
        g.drawString(font, readable("Подготовка основы"), tx, ty + 126, 0xFF765333);
        g.drawString(font, readable(ClientCultivationData.getPreparation() + " / 100"),
                tx, ty + 143, 0xFF35271C);
        g.drawString(font, readable("Состояние меридианов"), tx, ty + 169, 0xFF765333);
        g.drawString(font, readable("Подробности — на соседней странице"),
                tx, ty + 186, 0xFF59432D);

        g.drawCenteredString(font, readable("ВНУТРЕННЯЯ ПРАКТИКА"),
                rightX + pageWidth / 2, pageTop + 12, 0xFF79512C);
        int rx = rightX + 18;
        int ry = pageTop + 40;
        boolean meditating = ClientCultivationData.isMeditating();
        g.drawString(font, readable("Сейчас: " + (meditating ? "медитация" : "покой")),
                rx, ry, meditating ? 0xFF55764A : 0xFF65472D);
        g.drawString(font, readable("Для прорыва необходимы:"), rx, ry + 30, 0xFF765333);
        drawWrapped(g, "полный запас Ци и подготовка основы",
                rx, ry + 48, pageWidth - 36, 12, 0xFF493522);
        drawWrapped(g, "не менее 25%. Чем выше подготовка,",
                rx, ry + 64, pageWidth - 36, 12, 0xFF493522);
        drawWrapped(g, "тем надёжнее попытка прорыва.",
                rx, ry + 80, pageWidth - 36, 12, 0xFF493522);
        g.fill(rx, ry + 111, rightX + pageWidth - 18, ry + 112, 0x668D6A43);
        drawWrapped(g, "Путь культиватора требует терпения.",
                rx, ry + 126, pageWidth - 36, 12, 0xFF80603B);

        int buttonY = y + h - 44;
        int buttonGap = 8;
        int buttonW = (w - 48 - buttonGap * 2) / 3;
        drawManualButton(g, x + 24, buttonY, buttonW, 28,
                meditating ? "Завершить медитацию" : "Начать медитацию",
                mouseX, mouseY, true);
        drawManualButton(g, x + 24 + buttonW + buttonGap, buttonY, buttonW, 28,
                "Совершить прорыв", mouseX, mouseY, ClientCultivationData.canBreakthrough());
        drawManualButton(g, x + 24 + (buttonW + buttonGap) * 2, buttonY, buttonW, 28,
                "Меридианы", mouseX, mouseY, true);
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void drawWrapped(GuiGraphics g, String value, int x, int y, int maxWidth, int lineHeight, int color) {
        for (var line : font.split(readable(value), maxWidth)) {
            g.drawString(font, line, x, y, color);
            y += lineHeight;
        }
    }

    private void drawBook(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y + 5, x + w, y + h, 0xFF24170F);
        g.fill(x + 3, y + 2, x + w - 3, y + h - 2, 0xFF704B2B);
        g.fill(x + 7, y + 5, x + w - 7, y + h - 5, 0xFFC19A60);
        g.fill(x + 11, y + 9, x + w - 11, y + h - 9, 0xFF4A2E1C);
        g.fill(x + 15, y + 12, x + w - 15, y + h - 13, 0xFFE0C99A);
        g.fill(x + w / 2 - 3, y + 12, x + w / 2 + 3, y + h - 13, 0xFF987044);
        for (int i = 0; i < 7; i++) {
            int by = y + 14 + i * Math.max(1, (h - 35) / 7);
            g.fill(x + 2, by, x + 9, by + 3, 0xFFB88B4F);
            g.fill(x + w - 9, by, x + w - 2, by + 3, 0xFFB88B4F);
        }
    }

    private void drawPage(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, 0xFFB58B54);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, 0xFFEAD9B5);
        g.fill(x + 7, y + 7, x + w - 7, y + 8, 0x55A47B49);
        g.fill(x + 7, y + h - 8, x + w - 7, y + h - 7, 0x55A47B49);
    }

    private void drawInkBar(GuiGraphics g, int x, int y, int w, int value) {
        int clamped = Math.max(0, Math.min(100, value));
        g.fill(x, y, x + w, y + 8, 0xFF6D563B);
        g.fill(x + 1, y + 1, x + 1 + (w - 2) * clamped / 100, y + 7, 0xFF6C8A56);
        g.fill(x + 1, y + 1, x + 1 + (w - 2) * clamped / 100, y + 3, 0xFFB6C58A);
    }

    private void drawManualButton(GuiGraphics g, int x, int y, int w, int h,
                                  String label, int mouseX, int mouseY, boolean enabled) {
        boolean hovered = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
        int edge = enabled ? (hovered ? 0xFF6E4A27 : 0xFF947044) : 0xFF9A8B70;
        int paper = enabled ? (hovered ? 0xFFD4B77F : 0xFFE2CEA2) : 0xFFC6B99B;
        g.fill(x, y, x + w, y + h, edge);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, paper);
        g.drawCenteredString(font, readable(label), x + w / 2, y + (h - 8) / 2,
                enabled ? 0xFF49311F : 0xFF81745F);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        int w = Math.min(BOOK_WIDTH, width - 12);
        int h = Math.min(BOOK_HEIGHT, height - 12);
        int x = (width - w) / 2;
        int y = (height - h) / 2;
        int buttonY = y + h - 44;
        int buttonGap = 8;
        int buttonW = (w - 48 - buttonGap * 2) / 3;
        if (inside(mouseX, mouseY, x + 24, buttonY, buttonW, 28)) {
            NetworkHandler.sendToServer(new ToggleMeditationPacket());
            return true;
        }
        if (inside(mouseX, mouseY, x + 24 + buttonW + buttonGap, buttonY, buttonW, 28)) {
            if (ClientCultivationData.canBreakthrough()) {
                NetworkHandler.sendToServer(new BreakthroughPacket());
            }
            return true;
        }
        if (inside(mouseX, mouseY, x + 24 + (buttonW + buttonGap) * 2, buttonY, buttonW, 28)) {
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
