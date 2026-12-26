package com.renegadeimmortal.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Donghua-inspired inner-body screen: dark jade, warm gold, and luminous Qi.
 * The displayed meridian values remain a read-only server snapshot.
 */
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

        drawJadeFrame(g, left, top, right, bottom);
        drawHeader(g, left, top, panelW);

        int flow = ClientMeridianData.getFlowEfficiency();
        int summaryY = top + 48;
        drawFlowPanel(g, left + 16, summaryY, right - 16, flow);

        int contentTop = summaryY + 39;
        int diagramLeft = left + 18;
        int diagramWidth = 188;
        drawMapPanel(g, diagramLeft, contentTop, diagramWidth);
        drawCultivatorFigure(g, diagramLeft + 15, contentTop + 31);

        int listLeft = left + 220;
        int listRight = right - 17;
        drawChannelHeader(g, listLeft, listRight, contentTop);
        drawChannelRows(g, listLeft, listRight, contentTop);

        int detailTop = contentTop + 232;
        int detailBottom = bottom - 16;
        drawDetailPanel(g, left, right, detailTop, detailBottom, panelW);

        super.render(g, mouseX, mouseY, partialTick);
    }

    private void drawJadeFrame(GuiGraphics g, int left, int top, int right, int bottom) {
        // Deep ink backdrop with layered jade surfaces and a restrained gold inlay.
        g.fill(left, top, right, bottom, 0xF9091118);
        g.fill(left + 2, top + 2, right - 2, bottom - 2, 0xF92B2119);
        g.fill(left + 5, top + 5, right - 5, bottom - 5, 0xF20B2928);
        g.fill(left + 8, top + 8, right - 8, bottom - 8, 0xE8173033);
        g.fill(left + 10, top + 10, right - 10, top + 11, 0xFFD8B36B);
        g.fill(left + 10, bottom - 11, right - 10, bottom - 10, 0xFF927044);
        g.fill(left + 10, top + 10, left + 11, bottom - 10, 0xFF927044);
        g.fill(right - 11, top + 10, right - 10, bottom - 10, 0xFF927044);

        // Corner seals: stepped lines evoke carved bronze fittings.
        int gold = 0xFFD9B66F;
        int paleGold = 0xFF80613D;
        for (int i = 0; i < 4; i++) {
            int inset = 15 + i * 4;
            int len = 17 - i * 2;
            g.fill(left + inset, top + 13 + i * 3, left + inset + len, top + 14 + i * 3, gold);
            g.fill(left + inset, bottom - 14 - i * 3, left + inset + len, bottom - 13 - i * 3, paleGold);
            g.fill(right - inset - len, top + 13 + i * 3, right - inset, top + 14 + i * 3, gold);
            g.fill(right - inset - len, bottom - 14 - i * 3, right - inset, bottom - 13 - i * 3, paleGold);
        }
        // Fine inner keyline.
        g.fill(left + 14, top + 39, right - 14, top + 40, 0x665FD0B5);
        g.fill(left + 14, bottom - 35, right - 14, bottom - 34, 0x665FD0B5);
    }

    private void drawHeader(GuiGraphics g, int left, int top, int panelW) {
        g.drawCenteredString(font, title, left + panelW / 2, top + 14, 0xFFFFD98A);
        g.drawCenteredString(font, Component.literal("ВНУТРЕННЕЕ СОЗЕРЦАНИЕ  •  ДВИЖЕНИЕ ДУХОВНОЙ ЦИ"),
                left + panelW / 2, top + 29, 0xFFB2D8CA);
        // Small central seal below the title.
        int cx = left + panelW / 2;
        g.fill(cx - 31, top + 42, cx - 9, top + 43, 0xFFB58B4E);
        g.fill(cx + 9, top + 42, cx + 31, top + 43, 0xFFB58B4E);
        g.fill(cx - 4, top + 40, cx + 4, top + 45, 0xFFFFD98A);
    }

    private void drawFlowPanel(GuiGraphics g, int left, int top, int right, int flow) {
        g.fill(left, top, right, top + 27, 0xC90A1A20);
        g.fill(left + 1, top + 1, right - 1, top + 26, 0xAA17413B);
        g.fill(left, top, left + 3, top + 27, flowColor(flow));
        g.drawString(font, Component.literal("Циркуляция Ци"), left + 12, top + 9, 0xFFEAD8B5);
        g.drawString(font, Component.literal(flow + "%"), right - 39, top + 9, flowColor(flow));
        int barLeft = left + 112;
        int barRight = right - 53;
        g.fill(barLeft, top + 10, barRight, top + 17, 0xFF071417);
        g.fill(barLeft, top + 10, barLeft + (barRight - barLeft) * flow / 100, top + 17,
                flowColor(flow));
        g.fill(barLeft, top + 10, barLeft + (barRight - barLeft) * flow / 100, top + 11, 0x99E8FFE9);
    }

    private void drawMapPanel(GuiGraphics g, int x, int y, int w) {
        g.fill(x, y, x + w, y + 225, 0x9B071A20);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, 0xFFB58B4E);
        g.drawCenteredString(font, Component.literal("КАРТА ДУХОВНОГО ТЕЛА"), x + w / 2, y + 8, 0xFFFFD98A);
        g.fill(x + 12, y + 25, x + w - 12, y + 213, 0x331A7770);
        // Faint vertical light behind the figure.
        g.fill(x + w / 2 - 1, y + 31, x + w / 2 + 1, y + 207, 0x335CE0C1);
    }

    private void drawChannelHeader(GuiGraphics g, int listLeft, int listRight, int contentTop) {
        g.drawString(font, Component.literal("ЭНЕРГЕТИЧЕСКИЕ КАНАЛЫ"), listLeft, contentTop + 8, 0xFFFFD98A);
        g.drawString(font, Component.literal("НАЧ."), listRight - 145, contentTop + 8, 0xFFB2D8CA);
        g.drawString(font, Component.literal("СРЕД."), listRight - 96, contentTop + 8, 0xFFB2D8CA);
        g.drawString(font, Component.literal("КОН."), listRight - 47, contentTop + 8, 0xFFB2D8CA);
    }

    private void drawChannelRows(GuiGraphics g, int listLeft, int listRight, int contentTop) {
        for (int channel = 0; channel < 8; channel++) {
            int rowY = contentTop + 25 + channel * ROW_HEIGHT;
            boolean selected = channel == selectedChannel;
            if (selected) {
                g.fill(listLeft - 5, rowY - 2, listRight, rowY + 21, 0xCC28564E);
                g.fill(listLeft - 5, rowY - 2, listLeft - 2, rowY + 21, 0xFFFFD276);
                g.fill(listLeft - 1, rowY - 2, listRight, rowY - 1, 0x668DE0C1);
            } else {
                g.fill(listLeft - 5, rowY - 2, listRight, rowY + 21,
                        (channel & 1) == 0 ? 0x552D635B : 0x33101F25);
            }
            g.drawString(font, Component.literal((channel + 1) + ". " + channelName(channel)),
                    listLeft + 3, rowY + 5, selected ? 0xFFFFE7B0 : 0xFFE0E9E4);
            for (int segment = 0; segment < 3; segment++) {
                int cellX = listRight - 148 + segment * 49;
                int integrity = ClientMeridianData.getIntegrity(channel, segment);
                int blockage = ClientMeridianData.getBlockage(channel, segment);
                int effective = effectiveCondition(integrity, blockage);
                g.fill(cellX - 1, rowY - 1, cellX + 44, rowY + 19, 0xFF071518);
                g.fill(cellX, rowY, cellX + 43, rowY + 18, conditionColor(effective));
                g.fill(cellX + 2, rowY + 2, cellX + 41, rowY + 16, 0xE90B2426);
                g.drawCenteredString(font, Component.literal(effective + "%"), cellX + 21, rowY + 5,
                        conditionTint(effective));
            }
        }
    }

    private void drawDetailPanel(GuiGraphics g, int left, int right, int detailTop, int detailBottom, int panelW) {
        g.fill(left + 16, detailTop, right - 16, detailBottom, 0xD5091D22);
        g.fill(left + 16, detailTop, right - 16, detailTop + 1, 0xFFD0A35D);
        g.drawString(font, Component.literal("ВЫБРАННЫЙ КАНАЛ  /  " + channelName(selectedChannel).toUpperCase()),
                left + 27, detailTop + 8, 0xFFFFD98A);

        int cardGap = 9;
        int cardWidth = (panelW - 54 - cardGap * 2) / 3;
        for (int segment = 0; segment < 3; segment++) {
            int cardX = left + 27 + segment * (cardWidth + cardGap);
            int cardY = detailTop + 24;
            int integrity = ClientMeridianData.getIntegrity(selectedChannel, segment);
            int blockage = ClientMeridianData.getBlockage(selectedChannel, segment);
            g.fill(cardX, cardY, cardX + cardWidth, detailBottom - 7, 0xCC17413C);
            g.fill(cardX, cardY, cardX + cardWidth, cardY + 1, 0xFF8F7048);
            g.drawString(font, Component.literal(segmentName(segment)), cardX + 8, cardY + 6, 0xFFFFDFA1);
            g.drawString(font, Component.literal("Целостность"), cardX + 8, cardY + 21, 0xFFC5DCD3);
            g.drawString(font, Component.literal(integrity + "%"), cardX + cardWidth - 35, cardY + 21,
                    conditionTint(integrity));
            drawBar(g, cardX + 8, cardY + 33, cardWidth - 16, integrity, 0xFF62D6AD);
            g.drawString(font, Component.literal("Закупорка"), cardX + 8, cardY + 44, 0xFFC5DCD3);
            g.drawString(font, Component.literal(blockage + "%"), cardX + cardWidth - 35, cardY + 44,
                    blockageColor(blockage));
            drawBar(g, cardX + 8, cardY + 56, cardWidth - 16, blockage, blockage >= 60
                    ? 0xFFE06C68 : blockage >= 25 ? 0xFFD4A34F : 0xFF5C9B82);
        }
    }

    private void drawCultivatorFigure(GuiGraphics g, int x, int y) {
        int shadow = 0xFF102329;
        int body = 0xFF688A86;
        int edge = 0xFFC7A76A;
        // A quiet halo and a warm outline make the silhouette read as a spiritual projection.
        g.fill(x + 55, y + 1, x + 125, y + 62, 0x224CE7C1);
        g.fill(x + 61, y + 5, x + 119, y + 59, 0x1838B99D);
        g.fill(x + 78, y + 10, x + 102, y + 42, edge);
        g.fill(x + 81, y + 13, x + 99, y + 39, body);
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

        // Main meridian, paired side channels, and cross-connections.
        route(g, x + 90, y + 41, x + 90, y + 205, 0x5548E6C1, 9);
        route(g, x + 90, y + 41, x + 90, y + 205, 0xFF79E8C5, 3);
        route(g, x + 73, y + 58, x + 73, y + 143, 0xFF79CFE0, 2);
        route(g, x + 107, y + 58, x + 107, y + 143, 0xFF79CFE0, 2);
        route(g, x + 57, y + 91, x + 123, y + 91, routeColor(1), 3);
        route(g, x + 53, y + 108, x + 127, y + 108, routeColor(2), 3);
        route(g, x + 59, y + 128, x + 121, y + 128, routeColor(3), 3);
        route(g, x + 65, y + 143, x + 115, y + 143, routeColor(4), 3);
        route(g, x + 90, y + 159, x + 38, y + 164, routeColor(5), 2);
        route(g, x + 90, y + 159, x + 142, y + 164, routeColor(5), 2);
        g.fill(x + 82, y + 135, x + 98, y + 151, 0xFFFFD276);
        g.fill(x + 86, y + 139, x + 94, y + 147, 0xFFFFF0BD);
        g.drawCenteredString(font, Component.literal("ДАНЬТЯНЬ"), x + 90, y + 224, 0xFFFFD98A);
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

    private void drawBar(GuiGraphics g, int x, int y, int barWidth, int value, int color) {
        g.fill(x, y, x + barWidth, y + 4, 0xFF071619);
        int filled = barWidth * Math.max(0, Math.min(100, value)) / 100;
        g.fill(x, y, x + filled, y + 4, color);
        if (filled > 0) g.fill(x, y, x + filled, y + 1, 0x99E9FFF2);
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
        return value >= 75 ? 0xFF8AE0B8 : value >= 45 ? 0xFFE6BD70 : 0xFFFF9290;
    }

    private static int flowColor(int value) {
        return conditionTint(value);
    }

    private static int blockageColor(int value) {
        return value >= 60 ? 0xFFFF9290 : value >= 25 ? 0xFFE6BD70 : 0xFF8AE0B8;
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
