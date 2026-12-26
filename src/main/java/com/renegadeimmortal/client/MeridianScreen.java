package com.renegadeimmortal.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Meridian inspection presented as an illustrated page from an ancient bamboo-bound manual. */
public final class MeridianScreen extends Screen {
    private static final int BOOK_WIDTH = 640;
    private static final int BOOK_HEIGHT = 430;
    private static final int ROW_HEIGHT = 25;
    private int selectedChannel;

    private static Component readable(String value) {
        return Component.literal(value).withStyle(style -> style.withFont(new ResourceLocation("minecraft", "uniform")));
    }

    public MeridianScreen() {
        super(Component.literal("Внутренние меридианы"));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int panelW = Math.min(BOOK_WIDTH, width - 16);
        int panelH = Math.min(BOOK_HEIGHT, height - 12);
        int left = (width - panelW) / 2;
        int top = Math.max(4, (height - panelH) / 2);
        int right = left + panelW;
        int bottom = top + panelH;

        drawBambooBook(g, left, top, right, bottom);
        drawHeader(g, left, top, panelW);

        int flow = ClientMeridianData.getFlowEfficiency();
        int summaryY = top + 49;
        drawFlow(g, left + 22, summaryY, right - 22, flow);

        int contentTop = summaryY + 39;
        int diagramLeft = left + 24;
        int diagramWidth = 188;
        drawIllustrationPage(g, diagramLeft, contentTop, diagramWidth);
        drawCultivatorFigure(g, diagramLeft + 15, contentTop + 29);

        int listLeft = left + 228;
        int listRight = right - 24;
        drawChannelHeader(g, listLeft, listRight, contentTop);
        drawChannelRows(g, listLeft, listRight, contentTop);

        int detailTop = contentTop + 220;
        drawDetailPage(g, left, right, detailTop, bottom - 34, panelW);

        drawBackButton(g, left + panelW / 2 - 55, bottom - 29, 110, 20, mouseX, mouseY);
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void drawBambooBook(GuiGraphics g, int left, int top, int right, int bottom) {
        // Outer wooden cover, bamboo slats, binding cords and warm handmade paper.
        g.fill(left, top + 4, right, bottom, 0xFF21150D);
        g.fill(left + 3, top + 1, right - 3, bottom - 2, 0xFF79512D);
        g.fill(left + 7, top + 5, right - 7, bottom - 6, 0xFF3B2517);
        g.fill(left + 11, top + 9, right - 11, bottom - 10, 0xFFC19A61);
        g.fill(left + 15, top + 13, right - 15, bottom - 14, 0xFFE5D2A9);
        g.fill(left + 15, top + 13, right - 15, top + 16, 0xFFB88A50);
        g.fill(left + 15, bottom - 17, right - 15, bottom - 14, 0xFFB88A50);

        // Bamboo joints along the outer edges.
        for (int i = 0; i < 9; i++) {
            int yy = top + 20 + i * Math.max(1, (bottom - top - 48) / 9);
            g.fill(left + 2, yy, left + 10, yy + 3, 0xFFD0A66A);
            g.fill(right - 10, yy, right - 2, yy + 3, 0xFFD0A66A);
        }
        // Paper grain and faint ruled lines, deliberately low contrast.
        for (int i = 0; i < 11; i++) {
            int yy = top + 56 + i * 31;
            if (yy < bottom - 18) {
                g.fill(left + 20, yy, right - 20, yy + 1, 0x228A6840);
            }
        }
        // Binding seam and fine ink border.
        g.fill(left + 15, top + 42, right - 15, top + 43, 0xFF9D7446);
        g.fill(left + 16, top + 44, right - 16, top + 45, 0x66FFF1D1);
    }

    private void drawHeader(GuiGraphics g, int left, int top, int panelW) {
        g.drawCenteredString(font, title.copy().withStyle(s -> s.withFont(new ResourceLocation("minecraft", "uniform"))), left + panelW / 2, top + 15, 0xFF58351E);
        g.drawCenteredString(font, Component.literal("ИЛЛЮСТРИРОВАННЫЙ ТРАКТАТ О ВНУТРЕННЕЙ ЦИ"),
                left + panelW / 2, top + 30, 0xFF87633C);
        int cx = left + panelW / 2;
        g.fill(cx - 46, top + 43, cx - 8, top + 44, 0xFFB18A52);
        g.fill(cx + 8, top + 43, cx + 46, top + 44, 0xFFB18A52);
        g.fill(cx - 3, top + 40, cx + 3, top + 47, 0xFF8A6238);
    }

    private void drawFlow(GuiGraphics g, int left, int top, int right, int flow) {
        g.fill(left, top, right, top + 27, 0xFFB9935D);
        g.fill(left + 2, top + 2, right - 2, top + 25, 0xFFE7D5B0);
        g.drawString(font, Component.literal("Циркуляция Ци"), left + 11, top + 9, 0xFF65462A);
        g.drawString(font, Component.literal(flow + "%"), right - 39, top + 9, inkGreen(flow));
        int barLeft = left + 112;
        int barRight = right - 54;
        g.fill(barLeft, top + 10, barRight, top + 17, 0xFF9A8059);
        g.fill(barLeft + 1, top + 11, barLeft + 1 + (barRight - barLeft - 2) * flow / 100,
                top + 16, flow >= 45 ? 0xFF6D8B54 : 0xFFA45A43);
    }

    private void drawIllustrationPage(GuiGraphics g, int x, int y, int w) {
        g.fill(x, y, x + w, y + 225, 0xFFB78D56);
        g.fill(x + 2, y + 2, x + w - 2, y + 223, 0xFFDCC69A);
        g.fill(x + 6, y + 6, x + w - 6, y + 219, 0xFFE9DAB9);
        g.drawCenteredString(font, Component.literal("КАРТА ДУХОВНОГО ТЕЛА"),
                x + w / 2, y + 8, 0xFF79532E);
        g.fill(x + 10, y + 24, x + w - 10, y + 25, 0x66966F43);
        g.fill(x + w / 2 - 1, y + 31, x + w / 2 + 1, y + 207, 0x338C7851);
    }

    private void drawChannelHeader(GuiGraphics g, int listLeft, int listRight, int contentTop) {
        g.drawString(font, Component.literal("ЭНЕРГЕТИЧЕСКИЕ КАНАЛЫ"),
                listLeft, contentTop + 8, 0xFF79532E);
        g.drawString(font, Component.literal("НАЧ."), listRight - 145, contentTop + 8, 0xFF79532E);
        g.drawString(font, Component.literal("СРЕД."), listRight - 96, contentTop + 8, 0xFF79532E);
        g.drawString(font, Component.literal("КОН."), listRight - 47, contentTop + 8, 0xFF79532E);
    }

    private void drawChannelRows(GuiGraphics g, int listLeft, int listRight, int contentTop) {
        for (int channel = 0; channel < 8; channel++) {
            int rowY = contentTop + 25 + channel * ROW_HEIGHT;
            boolean selected = channel == selectedChannel;
            int rowPaper = selected ? 0xFFE2C995 : ((channel & 1) == 0 ? 0x88C9AD79 : 0x55B99561);
            g.fill(listLeft - 4, rowY - 2, listRight, rowY + 21, rowPaper);
            if (selected) {
                g.fill(listLeft - 4, rowY - 2, listLeft - 1, rowY + 21, 0xFF9A6B35);
                g.fill(listLeft, rowY - 2, listRight, rowY - 1, 0x66966D3F);
            }
            g.drawString(font, Component.literal((channel + 1) + ". " + channelName(channel)),
                    listLeft + 3, rowY + 5, 0xFF49321F);
            for (int segment = 0; segment < 3; segment++) {
                int cellX = listRight - 148 + segment * 49;
                int integrity = ClientMeridianData.getIntegrity(channel, segment);
                int blockage = ClientMeridianData.getBlockage(channel, segment);
                int effective = effectiveCondition(integrity, blockage);
                g.fill(cellX - 1, rowY - 1, cellX + 44, rowY + 19, 0xFF9D784A);
                g.fill(cellX + 1, rowY + 1, cellX + 42, rowY + 17, 0xFFEDE0C2);
                g.drawCenteredString(font, Component.literal(effective + "%"), cellX + 21, rowY + 5,
                        inkGreen(effective));
            }
        }
    }

    private void drawDetailPage(GuiGraphics g, int left, int right, int detailTop, int detailBottom, int panelW) {
        g.fill(left + 19, detailTop, right - 19, detailBottom, 0xFFB78D56);
        g.fill(left + 21, detailTop + 2, right - 21, detailBottom - 2, 0xFFE7D5B0);
        g.fill(left + 25, detailTop + 5, right - 25, detailTop + 6, 0x77946D42);
        g.drawString(font, Component.literal("ВЫБРАННЫЙ КАНАЛ  /  " + channelName(selectedChannel).toUpperCase()),
                left + 30, detailTop + 8, 0xFF79532E);

        int cardGap = 9;
        int cardWidth = (panelW - 66 - cardGap * 2) / 3;
        for (int segment = 0; segment < 3; segment++) {
            int cardX = left + 30 + segment * (cardWidth + cardGap);
            int cardY = detailTop + 24;
            int integrity = ClientMeridianData.getIntegrity(selectedChannel, segment);
            int blockage = ClientMeridianData.getBlockage(selectedChannel, segment);
            g.fill(cardX, cardY, cardX + cardWidth, detailBottom - 8, 0xFFCEB88A);
            g.fill(cardX, cardY, cardX + cardWidth, cardY + 1, 0xFF9B7040);
            g.drawString(font, Component.literal(segmentName(segment)), cardX + 8, cardY + 6, 0xFF68472A);
            g.drawString(font, Component.literal("Целостность"), cardX + 8, cardY + 21, 0xFF654C34);
            g.drawString(font, Component.literal(integrity + "%"), cardX + cardWidth - 35, cardY + 21,
                    inkGreen(integrity));
            drawInkBar(g, cardX + 8, cardY + 33, cardWidth - 16, integrity, 0xFF718C50);
            g.drawString(font, Component.literal("Закупорка"), cardX + 8, cardY + 44, 0xFF654C34);
            g.drawString(font, Component.literal(blockage + "%"), cardX + cardWidth - 35, cardY + 44,
                    blockageInk(blockage));
            drawInkBar(g, cardX + 8, cardY + 56, cardWidth - 16, blockage,
                    blockage >= 60 ? 0xFFA44F3F : blockage >= 25 ? 0xFFB18443 : 0xFF78916A);
        }
    }

    private void drawCultivatorFigure(GuiGraphics g, int x, int y) {
        int ink = 0xFF806345;
        int body = 0xFFB6A17B;
        int meridian = 0xFF78966A;
        // A simplified ink-and-wash human figure, like a diagram in a cultivation manual.
        g.fill(x + 55, y + 1, x + 125, y + 62, 0x227D966A);
        g.fill(x + 78, y + 10, x + 102, y + 42, ink);
        g.fill(x + 81, y + 13, x + 99, y + 39, body);
        g.fill(x + 48, y + 48, x + 132, y + 76, ink);
        g.fill(x + 51, y + 51, x + 129, y + 73, body);
        g.fill(x + 58, y + 69, x + 122, y + 157, ink);
        g.fill(x + 62, y + 72, x + 118, y + 153, body);
        g.fill(x + 27, y + 57, x + 57, y + 75, ink);
        g.fill(x + 123, y + 57, x + 153, y + 75, ink);
        g.fill(x + 31, y + 70, x + 49, y + 166, body);
        g.fill(x + 131, y + 70, x + 149, y + 166, body);
        g.fill(x + 64, y + 150, x + 86, y + 220, ink);
        g.fill(x + 94, y + 150, x + 116, y + 220, ink);
        g.fill(x + 67, y + 153, x + 83, y + 216, body);
        g.fill(x + 97, y + 153, x + 113, y + 216, body);

        route(g, x + 90, y + 41, x + 90, y + 205, meridian, 3);
        route(g, x + 73, y + 58, x + 73, y + 143, meridian, 2);
        route(g, x + 107, y + 58, x + 107, y + 143, meridian, 2);
        route(g, x + 57, y + 91, x + 123, y + 91, routeColor(1), 3);
        route(g, x + 53, y + 108, x + 127, y + 108, routeColor(2), 3);
        route(g, x + 59, y + 128, x + 121, y + 128, routeColor(3), 3);
        route(g, x + 65, y + 143, x + 115, y + 143, routeColor(4), 3);
        route(g, x + 90, y + 159, x + 38, y + 164, routeColor(5), 2);
        route(g, x + 90, y + 159, x + 142, y + 164, routeColor(5), 2);
        g.fill(x + 82, y + 135, x + 98, y + 151, 0xFF9D7441);
        g.fill(x + 86, y + 139, x + 94, y + 147, 0xFFE8D6A9);
        g.drawCenteredString(font, Component.literal("ДАНЬТЯНЬ"), x + 90, y + 224, 0xFF79532E);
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

    private void drawInkBar(GuiGraphics g, int x, int y, int w, int value, int color) {
        g.fill(x, y, x + w, y + 4, 0xFF9D8763);
        int filled = w * Math.max(0, Math.min(100, value)) / 100;
        g.fill(x, y, x + filled, y + 4, color);
        if (filled > 0) g.fill(x, y, x + filled, y + 1, 0x88F7EAC8);
    }

    private void drawBackButton(GuiGraphics g, int x, int y, int w, int h, int mouseX, int mouseY) {
        boolean hovered = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
        g.fill(x, y, x + w, y + h, hovered ? 0xFF77512E : 0xFF9A7546);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, hovered ? 0xFFE0C28D : 0xFFE9D9B7);
        g.drawCenteredString(font, Component.translatable("gui.back").withStyle(s -> s.withFont(new ResourceLocation("minecraft", "uniform"))), x + w / 2, y + 6, 0xFF49311F);
    }

    private int routeColor(int channel) {
        int total = 0;
        for (int segment = 0; segment < 3; segment++) {
            total += effectiveCondition(ClientMeridianData.getIntegrity(channel, segment),
                    ClientMeridianData.getBlockage(channel, segment));
        }
        return inkGreen(total / 3);
    }

    private static int effectiveCondition(int integrity, int blockage) {
        return integrity * (100 - blockage) / 100;
    }

    private static int inkGreen(int value) {
        return value >= 75 ? 0xFF55764A : value >= 45 ? 0xFF98703A : 0xFF9A493B;
    }

    private static int blockageInk(int value) {
        return value >= 60 ? 0xFF9A493B : value >= 25 ? 0xFF98703A : 0xFF55764A;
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
        if (button == 0) {
            int panelH = Math.min(BOOK_HEIGHT, height - 12);
            int top = Math.max(4, (height - panelH) / 2);
            int left = (width - Math.min(BOOK_WIDTH, width - 16)) / 2;
            int bottom = top + panelH;
            int listLeft = left + 228;
            int listRight = left + Math.min(BOOK_WIDTH, width - 16) - 24;
            int contentTop = top + 49 + 39;
            for (int channel = 0; channel < 8; channel++) {
                int rowY = contentTop + 25 + channel * ROW_HEIGHT;
                if (mouseX >= listLeft - 4 && mouseX <= listRight
                        && mouseY >= rowY - 2 && mouseY <= rowY + 21) {
                    selectedChannel = channel;
                    return true;
                }
            }
            int backX = left + Math.min(BOOK_WIDTH, width - 16) / 2 - 55;
            if (mouseX >= backX && mouseX <= backX + 110
                    && mouseY >= bottom - 29 && mouseY <= bottom - 9) {
                onClose();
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
