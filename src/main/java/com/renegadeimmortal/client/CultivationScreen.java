package com.renegadeimmortal.client;

import com.renegadeimmortal.network.BreakthroughPacket;
import com.renegadeimmortal.network.NetworkHandler;
import com.renegadeimmortal.network.ToggleMeditationPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Main cultivation interface styled as an opened, timeworn bamboo-bound manual. */
public final class CultivationScreen extends Screen {
    private static final int BOOK_WIDTH = 430;
    private static final int BOOK_HEIGHT = 310;
    private int bookLeft;
    private int bookTop;

    public CultivationScreen() {
        super(Component.translatable("screen.renegadeimmortal.cultivation"));
    }

    @Override
    protected void init() {
        bookLeft = (width - BOOK_WIDTH) / 2;
        bookTop = (height - BOOK_HEIGHT) / 2 - 5;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        bookLeft = (width - BOOK_WIDTH) / 2;
        bookTop = (height - BOOK_HEIGHT) / 2 - 5;
        int x = bookLeft;
        int y = bookTop;

        drawBook(g, x, y, BOOK_WIDTH, BOOK_HEIGHT);
        g.drawCenteredString(font, title, x + BOOK_WIDTH / 2, y + 17, 0xFF5A351C);
        g.drawCenteredString(font, Component.literal("ТРАКТАТ О ПУТИ БЕССМЕРТНОГО"),
                x + BOOK_WIDTH / 2, y + 32, 0xFF80603B);

        int pageY = y + 57;
        drawPage(g, x + 24, pageY, 180, 183);
        drawPage(g, x + 220, pageY, 186, 183);

        g.drawCenteredString(font, Component.literal("ОСНОВА КУЛЬТИВАЦИИ"),
                x + 114, pageY + 10, 0xFF79512C);
        g.drawString(font, Component.literal("Текущая ступень"), x + 38, pageY + 34, 0xFF65472D);
        g.drawString(font, Component.literal(ClientCultivationData.getStage()),
                x + 38, pageY + 49, 0xFF38271C);
        g.drawString(font, Component.literal("Уровень: " + ClientCultivationData.getLevel() + " / 15"),
                x + 38, pageY + 69, 0xFF65472D);
        g.drawString(font, Component.literal("Накопленная Ци"), x + 38, pageY + 94, 0xFF65472D);
        g.drawString(font, Component.literal(ClientCultivationData.getQi() + " / " + ClientCultivationData.getMaxQi()),
                x + 38, pageY + 110, 0xFF38271C);
        drawInkBar(g, x + 38, pageY + 129, 145,
                (int) Math.min(100L, ClientCultivationData.getQi() * 100L / ClientCultivationData.getMaxQi()));
        g.drawString(font, Component.literal("Подготовка основы"), x + 38, pageY + 145, 0xFF65472D);
        g.drawString(font, Component.literal(ClientCultivationData.getPreparation() + " / 100"),
                x + 38, pageY + 160, 0xFF38271C);

        g.drawCenteredString(font, Component.literal("ВНУТРЕННЯЯ ПРАКТИКА"),
                x + 313, pageY + 10, 0xFF79512C);
        g.drawString(font, Component.literal("Состояние: " + (ClientCultivationData.isMeditating()
                ? "медитация" : "покой")), x + 235, pageY + 38,
                ClientCultivationData.isMeditating() ? 0xFF47744B : 0xFF65472D);
        g.drawString(font, Component.literal("Прорыв требует полного запаса Ци"),
                x + 235, pageY + 62, 0xFF65472D);
        g.drawString(font, Component.literal("и подготовки основы не менее 25%."),
                x + 235, pageY + 75, 0xFF65472D);
        g.drawString(font, Component.literal("Путь не терпит поспешности."),
                x + 235, pageY + 103, 0xFF80603B);

        drawManualButton(g, x + 38, y + 250, 170, 25,
                ClientCultivationData.isMeditating() ? "Завершить медитацию" : "Начать медитацию",
                mouseX, mouseY, true);
        drawManualButton(g, x + 222, y + 250, 170, 25, "Совершить прорыв",
                mouseX, mouseY, ClientCultivationData.canBreakthrough());
        drawManualButton(g, x + 38, y + 280, 170, 20, "Осмотреть меридианы",
                mouseX, mouseY, true);
        drawManualButton(g, x + 222, y + 280, 170, 20, "Закрыть трактат",
                mouseX, mouseY, true);
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void drawBook(GuiGraphics g, int x, int y, int w, int h) {
        // Worn wooden cover, bamboo spine and aged paper leaves.
        g.fill(x, y + 5, x + w, y + h, 0xFF24170F);
        g.fill(x + 3, y + 2, x + w - 3, y + h - 2, 0xFF704B2B);
        g.fill(x + 7, y + 5, x + w - 7, y + h - 5, 0xFFC19A60);
        g.fill(x + 11, y + 9, x + w - 11, y + h - 9, 0xFF4A2E1C);
        g.fill(x + 15, y + 12, x + w - 15, y + h - 13, 0xFFE0C99A);
        g.fill(x + w / 2 - 4, y + 12, x + w / 2 + 4, y + h - 13, 0xFF987044);
        g.fill(x + w / 2 - 1, y + 12, x + w / 2 + 1, y + h - 13, 0xFFD8B77D);
        for (int i = 0; i < 7; i++) {
            int by = y + 14 + i * 43;
            g.fill(x + 2, by, x + 9, by + 3, 0xFFB88B4F);
            g.fill(x + w - 9, by, x + w - 2, by + 3, 0xFFB88B4F);
        }
        // Subtle bamboo grain and page ruling.
        for (int i = 0; i < 5; i++) {
            int yy = y + 43 + i * 48;
            g.fill(x + 19, yy, x + w / 2 - 9, yy + 1, 0x337A5735);
            g.fill(x + w / 2 + 9, yy, x + w - 19, yy + 1, 0x337A5735);
        }
        g.fill(x + 20, y + 48, x + w - 20, y + 49, 0xFFB58D57);
    }

    private void drawPage(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, 0xFFB58B54);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, 0xFFEAD9B5);
        g.fill(x + 5, y + 5, x + w - 5, y + 6, 0x55A47B49);
        g.fill(x + 5, y + h - 6, x + w - 5, y + h - 5, 0x55A47B49);
    }

    private void drawInkBar(GuiGraphics g, int x, int y, int w, int value) {
        g.fill(x, y, x + w, y + 7, 0xFF6D563B);
        g.fill(x + 1, y + 1, x + 1 + (w - 2) * value / 100, y + 6, 0xFF6C8A56);
        g.fill(x + 1, y + 1, x + 1 + (w - 2) * value / 100, y + 2, 0xFFB6C58A);
    }

    private void drawManualButton(GuiGraphics g, int x, int y, int w, int h,
                                  String label, int mouseX, int mouseY, boolean enabled) {
        boolean hovered = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
        int edge = enabled ? (hovered ? 0xFF6E4A27 : 0xFF947044) : 0xFF9A8B70;
        int paper = enabled ? (hovered ? 0xFFD4B77F : 0xFFE2CEA2) : 0xFFC6B99B;
        g.fill(x, y, x + w, y + h, edge);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, paper);
        g.fill(x + 5, y + 3, x + w - 5, y + 4, 0x55FFFFFF);
        g.drawCenteredString(font, Component.literal(label), x + w / 2, y + (h - 8) / 2,
                enabled ? 0xFF49311F : 0xFF81745F);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        int x = bookLeft;
        int y = bookTop;
        if (inside(mouseX, mouseY, x + 38, y + 250, 170, 25)) {
            NetworkHandler.sendToServer(new ToggleMeditationPacket());
            return true;
        }
        if (inside(mouseX, mouseY, x + 222, y + 250, 170, 25)) {
            if (ClientCultivationData.canBreakthrough()) {
                NetworkHandler.sendToServer(new BreakthroughPacket());
            }
            return true;
        }
        if (inside(mouseX, mouseY, x + 38, y + 280, 170, 20)) {
            minecraft.setScreen(new MeridianScreen());
            return true;
        }
        if (inside(mouseX, mouseY, x + 222, y + 280, 170, 20)) {
            onClose();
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
