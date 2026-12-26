package com.renegadeimmortal.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class MeridianScreen extends Screen {
    private static final int PANEL_WIDTH = 560;
    private int selectedChannel;

    public MeridianScreen() {
        super(Component.literal("Меридианы культиватора"));
    }

    @Override
    protected void init() {
        int left = Math.max(8, (width - PANEL_WIDTH) / 2);
        addRenderableWidget(Button.builder(Component.translatable("gui.back"), button -> onClose())
                .bounds(width / 2 - 70, height - 34, 140, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int left = Math.max(8, (width - PANEL_WIDTH) / 2);
        int top = 14;
        int right = Math.min(width - 8, left + PANEL_WIDTH);
        int panelWidth = right - left;

        graphics.fill(left, top, right, height - 42, 0xE8201B25);
        graphics.fill(left + 2, top + 2, right - 2, height - 44, 0xE810111A);
        graphics.drawCenteredString(font, title, left + panelWidth / 2, top + 12, 0xFFE6C77A);
        graphics.drawCenteredString(font,
                Component.literal("Эффективность циркуляции Ци: " + ClientMeridianData.getFlowEfficiency() + "%"),
                left + panelWidth / 2, top + 34, flowColor(ClientMeridianData.getFlowEfficiency()));

        drawBodyDiagram(graphics, left + 14, top + 70);

        int listLeft = left + 190;
        graphics.drawString(font, Component.literal("КАНАЛЫ"), listLeft, top + 58, 0xFFE6C77A);
        graphics.drawString(font, Component.literal("Участки: начальный / средний / конечный"),
                listLeft + 100, top + 58, 0xFFAAA5B0);

        for (int channel = 0; channel < 8; channel++) {
            int rowTop = top + 78 + channel * 28;
            boolean selected = channel == selectedChannel;
            if (selected) {
                graphics.fill(listLeft - 5, rowTop - 3, right - 12, rowTop + 23, 0xFF373142);
                graphics.fill(listLeft - 5, rowTop - 3, listLeft - 2, rowTop + 23, 0xFFE6C77A);
            }
            graphics.drawString(font, Component.literal((channel + 1) + ". " + channelName(channel)),
                    listLeft, rowTop + 4, selected ? 0xFFFFE6A6 : 0xFFE0DDE5);
            for (int segment = 0; segment < 3; segment++) {
                int cellLeft = right - 112 + segment * 34;
                int integrity = ClientMeridianData.getIntegrity(channel, segment);
                int blockage = ClientMeridianData.getBlockage(channel, segment);
                graphics.fill(cellLeft, rowTop, cellLeft + 27, rowTop + 18, conditionColor(integrity, blockage));
                graphics.fill(cellLeft + 2, rowTop + 2, cellLeft + 25, rowTop + 16, 0xAA101018);
                graphics.drawCenteredString(font, Component.literal(Integer.toString(integrity)),
                        cellLeft + 13, rowTop + 5, 0xFFFFFFFF);
            }
        }

        int detailTop = top + 315;
        graphics.fill(left + 12, detailTop, right - 12, detailTop + 55, 0xFF211F2B);
        graphics.drawString(font, Component.literal("Выбранный канал: " + channelName(selectedChannel)),
                left + 22, detailTop + 7, 0xFFFFE6A6);
        for (int segment = 0; segment < 3; segment++) {
            int x = left + 22 + segment * 174;
            graphics.drawString(font, Component.literal(segmentName(segment)), x, detailTop + 25, 0xFFBDB8C5);
            graphics.drawString(font, Component.literal("Целостность: "
                    + ClientMeridianData.getIntegrity(selectedChannel, segment) + "%"), x, detailTop + 39, 0xFF9ED7EF);
            graphics.drawString(font, Component.literal("Закупорка: "
                    + ClientMeridianData.getBlockage(selectedChannel, segment) + "%"),
                    x + 85, detailTop + 39, blockageColor(ClientMeridianData.getBlockage(selectedChannel, segment)));
        }

        graphics.drawString(font, Component.literal("Цвет участка учитывает и повреждение, и закупорку."),
                left + 18, height - 55, 0xFFAAA5B0);
        graphics.drawString(font, Component.literal("Нажмите на строку канала, чтобы выбрать его."),
                left + 18, height - 43, 0xFFAAA5B0);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void drawBodyDiagram(GuiGraphics graphics, int x, int y) {
        graphics.drawCenteredString(font, Component.literal("СХЕМА МЕРИДИАНОВ"), x + 75, y - 10, 0xFFE6C77A);
        int body = 0xFF514B5B;
        // A restrained human silhouette built from simple shapes, with energy routes overlaid.
        graphics.fill(x + 62, y + 2, x + 88, y + 28, body);
        graphics.fill(x + 53, y + 32, x + 97, y + 105, body);
        graphics.fill(x + 23, y + 38, x + 51, y + 49, body);
        graphics.fill(x + 99, y + 38, x + 127, y + 49, body);
        graphics.fill(x + 26, y + 49, x + 38, y + 116, body);
        graphics.fill(x + 112, y + 49, x + 124, y + 116, body);
        graphics.fill(x + 57, y + 107, x + 75, y + 183, body);
        graphics.fill(x + 77, y + 107, x + 95, y + 183, body);

        // Central, governing and dantian routes.
        drawRoute(graphics, x + 74, y + 29, x + 74, y + 170, routeColor(0));
        drawRoute(graphics, x + 67, y + 34, x + 67, y + 98, routeColor(7));
        drawRoute(graphics, x + 81, y + 55, x + 81, y + 111, routeColor(6));
        // Heart, lung, liver and kidney branches.
        drawRoute(graphics, x + 54, y + 59, x + 94, y + 59, routeColor(1));
        drawRoute(graphics, x + 49, y + 69, x + 99, y + 69, routeColor(2));
        drawRoute(graphics, x + 54, y + 83, x + 94, y + 83, routeColor(3));
        drawRoute(graphics, x + 54, y + 94, x + 94, y + 94, routeColor(4));
        drawRoute(graphics, x + 74, y + 112, x + 31, y + 111, routeColor(5));
        drawRoute(graphics, x + 74, y + 112, x + 118, y + 111, routeColor(5));
        graphics.drawCenteredString(font, Component.literal("Ци"), x + 75, y + 193, 0xFF8FD8F0);
    }

    private void drawRoute(GuiGraphics graphics, int x1, int y1, int x2, int y2, int color) {
        if (x1 == x2) {
            graphics.fill(x1 - 2, Math.min(y1, y2), x1 + 3, Math.max(y1, y2) + 1, color);
        } else if (y1 == y2) {
            graphics.fill(Math.min(x1, x2), y1 - 2, Math.max(x1, x2) + 1, y1 + 3, color);
        } else {
            int midX = (x1 + x2) / 2;
            graphics.fill(Math.min(x1, midX), y1 - 2, Math.max(x1, midX) + 1, y1 + 3, color);
            graphics.fill(midX - 2, Math.min(y1, y2), midX + 3, Math.max(y1, y2) + 1, color);
        }
    }

    private int routeColor(int channel) {
        int total = 0;
        for (int segment = 0; segment < 3; segment++) {
            total += effectiveCondition(ClientMeridianData.getIntegrity(channel, segment),
                    ClientMeridianData.getBlockage(channel, segment));
        }
        return conditionTint(total / 3);
    }

    private static int effectiveCondition(int integrity, int blockage) {
        return integrity * (100 - blockage) / 100;
    }

    private static int conditionColor(int integrity, int blockage) {
        int value = effectiveCondition(integrity, blockage);
        if (value >= 75) return 0xFF398A65;
        if (value >= 45) return 0xFFB1843B;
        return 0xFF9A4148;
    }

    private static int conditionTint(int value) {
        if (value >= 75) return 0xFF65D6A0;
        if (value >= 45) return 0xFFE8B95F;
        return 0xFFFF727A;
    }

    private static int flowColor(int value) {
        return conditionTint(value);
    }

    private static int blockageColor(int value) {
        return value >= 60 ? 0xFFFF7777 : value >= 25 ? 0xFFE8B95F : 0xFF8ED6A9;
    }

    private static String channelName(int index) {
        return switch (index) {
            case 0 -> "Центральный";
            case 1 -> "Сердечный";
            case 2 -> "Лёгочный";
            case 3 -> "Печёночный";
            case 4 -> "Почечный";
            case 5 -> "Конечностей";
            case 6 -> "Даньтянь";
            default -> "Управляющий";
        };
    }

    private static String segmentName(int index) {
        return switch (index) {
            case 0 -> "Начальный";
            case 1 -> "Средний";
            default -> "Конечный";
        };
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int left = Math.max(8, (width - PANEL_WIDTH) / 2);
        int top = 14;
        int listLeft = left + 190;
        for (int channel = 0; channel < 8; channel++) {
            int rowTop = top + 78 + channel * 28;
            if (mouseX >= listLeft - 5 && mouseX <= left + PANEL_WIDTH - 10
                    && mouseY >= rowTop - 3 && mouseY <= rowTop + 23) {
                selectedChannel = channel;
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
