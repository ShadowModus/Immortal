package com.renegadeimmortal.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Xianxia-inspired meridian overview. All values are read from the server snapshot. */
public final class MeridianScreen extends Screen {
    private static final int PANEL_WIDTH = 640;
    private static final int PANEL_HEIGHT = 430;
    private static final int ROW_HEIGHT = 25;
    private int selectedChannel;

    public MeridianScreen() {
        super(Component.literal("Внутренние меридианы"));
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.translatable("gui.back"), button -> onClose())
                .bounds(width / 2 - 65, height - 27, 130, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int panelW = Math.min(PANEL_WIDTH, width - 16);
        int panelH = Math.min(PANEL_HEIGHT, height - 40);
        int left = (width - panelW) / 2;
        int top = Math.max(5, (height - panelH) / 2 - 8);
        int right = left + panelW;
        int bottom = top + panelH;

        // Layered jade-and-bronze frame.
        g.fill(left, top, right, bottom, 0xF0181722);
        g.fill(left + 2, top + 2, right - 2, bottom - 2, 0xF0212938);
        g.fill(left + 5, top + 5, right - 5, bottom - 5, 0xE817202E);
        g.fill(left + 8, top + 8, right - 8, top + 9, 0xFFB88B48);
        g.fill(left + 8, bottom - 9, right - 8, bottom - 8, 0xFF80613B);
        g.fill(left + 8, top + 8, left + 9, bottom - 8, 0xFF80613B);
        g.fill(right - 9, top + 8, right - 8, bottom - 8, 0xFF80613B);

        g.drawCenteredString(font, title, left + panelW / 2, top + 14, 0xFFFFD98A);
        g.drawCenteredString(font, Component.literal("ЦИ • ВНУТРЕННИЙ КРУГ • СОСТОЯНИЕ КАНАЛОВ"),
                left + panelW / 2, top + 29, 0xFF9AB7C7);

        int flow = ClientMeridianData.getFlowEfficiency();
        int summaryY = top + 48;
        g.fill(left + 16, summaryY, right - 16, summaryY + 27, 0xFF182331);
        g.fill(left + 16, summaryY, left + 19, summaryY + 27, flowColor(flow));
        g.drawString(font, Component.literal("Циркуляция Ци"), left + 28, summaryY + 9, 0xFFE5D8B8);
        g.drawString(font, Component.literal(flow + "%"), right - 70, summaryY + 9, flowColor(flow));
        g.fill(left + 115, summaryY + 10, right - 84, summaryY + 17, 0xFF343744);
        int barWidth = Math.max(0, right - left - 199);
        g.fill(left + 115, summaryY + 10, left + 115 + barWidth * flow / 100, summaryY + 17, flowColor(flow));

        int contentTop = summaryY + 39;
        int diagramLeft = left + 18;
        int diagramWidth = 188;
        g.fill(diagramLeft, contentTop, diagramLeft + diagramWidth, contentTop + 225, 0x99131B28);
        g.drawCenteredString(font, Component.literal("КАРТА ЦИ"), diagramLeft + diagramWidth / 2,
                contentTop + 8, 0xFFE7C77E);
        drawCultivatorFigure(g, diagramLeft + 15, contentTop + 31);

        int listLeft = left + 220;
        int listRight = right - 17;
        g.drawString(font, Component.literal("ЭНЕРГЕТИЧЕСКИЕ КАНАЛЫ"), listLeft, contentTop + 8, 0xFFE7C77E);
        g.drawString(font, Component.literal("НАЧ."), listRight - 145, contentTop + 8, 0xFF9AB7C7);
        g.drawString(font, Component.literal("СРЕД."), listRight - 96, contentTop + 8, 0xFF9AB7C7);
        g.drawString(font, Component.literal("КОН."), listRight - 47, contentTop + 8, 0xFF9AB7C7);

        for (int channel = 0; channel < 8; channel++) {
            int rowY = contentTop + 25 + channel * ROW_HEIGHT;
            boolean selected = channel == selectedChannel;
            if (selected) {
                g.fill(listLeft - 5, rowY - 2, listRight, rowY + 21, 0xFF354052);
                g.fill(listLeft - 5, rowY - 2, listLeft - 2, rowY + 21, 0xFFE2B96E);
            } else if ((channel & 1) == 0) {
                g.fill(listLeft - 5, rowY - 2, listRight, rowY + 21, 0x442D3949);
            }
            g.drawString(font, Component.literal((channel + 1) + ". " + channelName(channel)),
                    listLeft + 3, rowY + 5, selected ? 0xFFFFE7B0 : 0xFFE0E4E8);
            for (int segment = 0; segment < 3; segment++) {
                int cellX = listRight - 148 + segment * 49;
                int integrity = ClientMeridianData.getIntegrity(channel, segment);
                int blockage = ClientMeridianData.getBlockage(channel, segment);
                int effective = effectiveCondition(integrity, blockage);
                g.fill(cellX, rowY, cellX + 43, rowY + 18, 0xFF101722);
                g.fill(cellX + 1, rowY + 1, cellX + 42, rowY + 17, conditionColor(effective));
                g.fill(cellX + 3, rowY + 3, cellX + 40, rowY + 15, 0xCC17202B);
                g.drawCenteredString(font, Component.literal(effective + "%"), cellX + 21, rowY + 5,
                        conditionTint(effective));
            }
        }

        // Detail cards: separate lines and independent bars prevent the label collision in the old layout.
        int detailTop = contentTop + 232;
        int detailBottom = bottom - 16;
        g.fill(left + 16, detailTop, right - 16, detailBottom, 0xFF172331);
        g.fill(left + 16, detailTop, right - 16, detailTop + 1, 0xFF9C7848);
        g.drawString(font, Component.literal("ВЫБРАННЫЙ КАНАЛ  /  " + channelName(selectedChannel).toUpperCase()),
                left + 27, detailTop + 8, 0xFFFFD98A);

        int cardGap = 9;
        int cardWidth = (panelW - 54 - cardGap * 2) / 3;
        for (int segment = 0; segment < 3; segment++) {
            int cardX = left + 27 + segment * (cardWidth + cardGap);
            int cardY = detailTop + 24;
            int integrity = ClientMeridianData.getIntegrity(selectedChannel, segment);
            int blockage = ClientMeridianData.getBlockage(selectedChannel, segment);
            g.fill(cardX, cardY, cardX + cardWidth, detailBottom - 7, 0xFF263344);
            g.drawString(font, Component.literal(segmentName(segment)), cardX + 8, cardY + 6, 0xFFE8D6AE);
            g.drawString(font, Component.literal("Целостность"), cardX + 8, cardY + 21, 0xFFB9CBD7);
            g.drawString(font, Component.literal(integrity + "%"), cardX + cardWidth - 35, cardY + 21, 0xFF8FE0D0);
            drawBar(g, cardX + 8, cardY + 33, cardWidth - 16, integrity, 0xFF56C5A5);
            g.drawString(font, Component.literal("Закупорка"), cardX + 8, cardY + 44, 0xFFB9CBD7);
            g.drawString(font, Component.literal(blockage + "%"), cardX + cardWidth - 35, cardY + 44,
                    blockageColor(blockage));
            drawBar(g, cardX + 8, cardY + 56, cardWidth - 16, blockage, blockage >= 60
                    ? 0xFFD66C68 : blockage >= 25 ? 0xFFD5A64E : 0xFF5C9B82);
        }

        super.render(g, mouseX, mouseY, partialTick);
    }

    private void drawCultivatorFigure(GuiGraphics g, int x, int y) {
        // Original stylized cultivator silhouette with layered luminous meridian paths.
        int shadow = 0xFF111A27;
        int body = 0xFF69798B;
        int edge = 0xFFB2A17D;
        // Halo and head.
        g.fill(x + 62, y + 3, x + 118, y + 59, 0x334BC8B3);
        g.fill(x + 78, y + 10, x + 102, y + 42, edge);
        g.fill(x + 81, y + 13, x + 99, y + 39, body);
        // Shoulders, torso, arms and legs.
        g.fill(x + 48, y + 48, x + 132, y + 76, edge);
        g.fill(x + 51, y + 51, x + 129, y + 73, body);
        g.fill(x + 58, y + 69, x + 122, y + 157, shadow);
        g.fill(x + 62, y + 72, x + 118, y + 153, body);
        g.fill(x + 27, y + 57, x + 57, y + 75, edge);
        g.fill(x + 123, y + 57, x + 153, y + 75, edge);
        g.fill(x + 31, y + 70, x + 49, y + 166, body);
        g.fill(x + 131, y + 70, x + 149, y + 166, body);
        g.fill(x + 64, y + 150, x + 86, y + 220, edge);
        g.fill(x + 94, y + 150, x + 116, y + 220, edge);
        g.fill(x + 67, y + 153, x + 83, y + 216, body);
        g.fill(x + 97, y + 153, x + 113, y + 216, body);

        // Soft outer glow, then crisp meridian lines.
        route(g, x + 90, y + 41, x + 90, y + 205, 0x5548E6C1, 9);
        route(g, x + 90, y + 41, x + 90, y + 205, 0xFF66E5C2, 3);
        route(g, x + 73, y + 58, x + 73, y + 143, 0xFF77CDE2, 2);
        route(g, x + 107, y + 58, x + 107, y + 143, 0xFF77CDE2, 2);
        route(g, x + 57, y + 91, x + 123, y + 91, routeColor(1), 3);
        route(g, x + 53, y + 108, x + 127, y + 108, routeColor(2), 3);
        route(g, x + 59, y + 128, x + 121, y + 128, routeColor(3), 3);
        route(g, x + 65, y + 143, x + 115, y + 143, routeColor(4), 3);
        route(g, x + 90, y + 159, x + 38, y + 164, routeColor(5), 2);
        route(g, x + 90, y + 159, x + 142, y + 164, routeColor(5), 2);
        g.fill(x + 84, y + 137, x + 96, y + 149, 0xFFFFD77A);
        g.fill(x + 86, y + 139, x + 94, y + 147, 0xFFFFF0B0);
        g.drawCenteredString(font, Component.literal("ДАНЬТЯНЬ"), x + 90, y + 224, 0xFFE5C47D);
    }

    private void route(GuiGraphics g, int x1, int y1, int x2, int y2, int color, int thickness) {
        if (x1 == x2) {
            g.fill(x1 - thickness / 2, Math.min(y1, y2), x1 + (thickness + 1) / 2,
                    Math.max(y1, y2) + 1, color);
        } else if (y1 == y2) {
            g.fill(Math.min(x1, x2), y1 - thickness / 2, Math.max(x1, x2) + 1,
                    y1 + (thickness + 1) / 2, color);
        } else {
            int midX = (x1 + x2) / 2;
            route(g, x1, y1, midX, y1, color, thickness);
            route(g, midX, y1, midX, y2, color, thickness);
            route(g, midX, y2, x2, y2, color, thickness);
        }
    }

    private void drawBar(GuiGraphics g, int x, int y, int width, int value, int color) {
        g.fill(x, y, x + width, y + 4, 0xFF101722);
        g.fill(x, y, x + width * Math.max(0, Math.min(100, value)) / 100, y + 4, color);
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

    private static int conditionColor(int value) {
        return value >= 75 ? 0xFF397E69 : value >= 45 ? 0xFF92713D : 0xFF874A50;
    }

    private static int conditionTint(int value) {
        return value >= 75 ? 0xFF77D9AE : value >= 45 ? 0xFFE6B965 : 0xFFFF8585;
    }

    private static int flowColor(int value) {
        return conditionTint(value);
    }

    private static int blockageColor(int value) {
        return value >= 60 ? 0xFFFF8585 : value >= 25 ? 0xFFE6B965 : 0xFF82CBA7;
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
            case 0 -> "Начальный участок";
            case 1 -> "Средний участок";
            default -> "Конечный участок";
        };
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int panelW = Math.min(PANEL_WIDTH, width - 16);
        int left = (width - panelW) / 2;
        int top = Math.max(5, (height - Math.min(PANEL_HEIGHT, height - 40)) / 2 - 8);
        int contentTop = top + 48 + 39;
        int listLeft = left + 220;
        int listRight = left + panelW - 17;
        for (int channel = 0; channel < 8; channel++) {
            int rowY = contentTop + 25 + channel * ROW_HEIGHT;
            if (mouseX >= listLeft - 5 && mouseX <= listRight
                    && mouseY >= rowY - 2 && mouseY <= rowY + 21) {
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
