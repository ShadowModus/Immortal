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
    private static final ResourceLocation HERITAGE_PANEL = new ResourceLocation("renegadeimmortal", "textures/gui/heritage_panel.png");
    private static final ResourceLocation CULTIVATOR_FIGURE = new ResourceLocation("renegadeimmortal", "textures/gui/meridian_cultivator.png");
    private int selectedChannel;

    private static Component readable(String value) {
        return Component.literal(value);
    }

    public MeridianScreen() {
        super(readable("Внутренние меридианы"));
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
        // Reuse the painted inheritance-art texture so both cultivation screens share one art direction.
        int w = right - left;
        int h = bottom - top;
        g.pose().pushPose();
        g.pose().translate(left, top, 0);
        g.pose().scale(w / 64.0F, h / 40.0F, 1.0F);
        g.blit(HERITAGE_PANEL, 0, 0, 0, 0, 64, 40, 64, 40);
        g.pose().popPose();
        g.fill(left + 18, top + 50, right - 18, bottom - 30, 0x7A071412);
    }

    private void drawHeader(GuiGraphics g, int left, int top, int panelW) {
        g.drawCenteredString(font, title, left + panelW / 2, top + 15, 0xFFFFD98A);
        g.drawCenteredString(font, readable("ИЛЛЮСТРИРОВАННЫЙ ТРАКТАТ О ВНУТРЕННЕЙ ЦИ"),
                left + panelW / 2, top + 30, 0xFFB7D9C6);
        int cx = left + panelW / 2;
        g.fill(cx - 46, top + 43, cx - 8, top + 44, 0xFFD8B36B);
        g.fill(cx + 8, top + 43, cx + 46, top + 44, 0xFFD8B36B);
        g.fill(cx - 3, top + 40, cx + 3, top + 47, 0xFF9BE5B8);
    }

    private void drawFlow(GuiGraphics g, int left, int top, int right, int flow) {
        g.fill(left, top, right, top + 27, 0xFFB98D48);
        g.fill(left + 2, top + 2, right - 2, top + 25, 0xFF17433D);
        g.drawString(font, readable("Циркуляция Ци"), left + 11, top + 9, 0xFFB7D9C6);
        g.drawString(font, readable(flow + "%"), right - 39, top + 9, inkGreen(flow));
        int barLeft = left + 112;
        int barRight = right - 54;
        g.fill(barLeft, top + 10, barRight, top + 17, 0xFF06191B);
        g.fill(barLeft + 1, top + 11, barLeft + 1 + (barRight - barLeft - 2) * flow / 100,
                top + 16, flow >= 45 ? 0xFF3F9B78 : 0xFFA44F3F);
    }

    private void drawIllustrationPage(GuiGraphics g, int x, int y, int w) {
        g.fill(x, y, x + w, y + 225, 0xFFB98D48);
        g.fill(x + 2, y + 2, x + w - 2, y + 223, 0xFF17433D);
        g.fill(x + 6, y + 6, x + w - 6, y + 219, 0xFF20594E);
        g.drawCenteredString(font, readable("КАРТА ДУХОВНОГО ТЕЛА"),
                x + w / 2, y + 8, 0xFFFFD98A);
        g.fill(x + 10, y + 24, x + w - 10, y + 25, 0x6689C7A8);
        g.fill(x + w / 2 - 1, y + 31, x + w / 2 + 1, y + 207, 0x3389E0B8);
    }

    private void drawChannelHeader(GuiGraphics g, int listLeft, int listRight, int contentTop) {
        g.drawString(font, readable("ЭНЕРГЕТИЧЕСКИЕ КАНАЛЫ"),
                listLeft, contentTop + 8, 0xFFFFD98A);
        g.drawString(font, readable("НАЧ."), listRight - 145, contentTop + 8, 0xFFFFD98A);
        g.drawString(font, readable("СРЕД."), listRight - 96, contentTop + 8, 0xFFFFD98A);
        g.drawString(font, readable("КОН."), listRight - 47, contentTop + 8, 0xFFFFD98A);
    }

    private void drawChannelRows(GuiGraphics g, int listLeft, int listRight, int contentTop) {
        for (int channel = 0; channel < 8; channel++) {
            int rowY = contentTop + 25 + channel * ROW_HEIGHT;
            boolean selected = channel == selectedChannel;
            int rowPaper = selected ? 0xFF397E68 : ((channel & 1) == 0 ? 0x88245D50 : 0x55204D47);
            g.fill(listLeft - 4, rowY - 2, listRight, rowY + 21, rowPaper);
            if (selected) {
                g.fill(listLeft - 4, rowY - 2, listLeft - 1, rowY + 21, 0xFFFFD98A);
                g.fill(listLeft, rowY - 2, listRight, rowY - 1, 0x6689C7A8);
            }
            g.drawString(font, readable((channel + 1) + ". " + channelName(channel)),
                    listLeft + 3, rowY + 5, 0xFFE7D8B8);
            for (int segment = 0; segment < 3; segment++) {
                int cellX = listRight - 148 + segment * 49;
                int integrity = ClientMeridianData.getIntegrity(channel, segment);
                int blockage = ClientMeridianData.getBlockage(channel, segment);
                int effective = effectiveCondition(integrity, blockage);
                g.fill(cellX - 1, rowY - 1, cellX + 44, rowY + 19, 0xFFB98D48);
                g.fill(cellX + 1, rowY + 1, cellX + 42, rowY + 17, 0xFF17433D);
                g.drawCenteredString(font, readable(effective + "%"), cellX + 21, rowY + 5,
                        inkGreen(effective));
            }
        }
    }

    private void drawDetailPage(GuiGraphics g, int left, int right, int detailTop, int detailBottom, int panelW) {
        g.fill(left + 19, detailTop, right - 19, detailBottom, 0xFFB98D48);
        g.fill(left + 21, detailTop + 2, right - 21, detailBottom - 2, 0xFF17433D);
        g.fill(left + 25, detailTop + 5, right - 25, detailTop + 6, 0x77946D42);
        g.drawString(font, readable("ВЫБРАННЫЙ КАНАЛ  /  " + channelName(selectedChannel).toUpperCase()),
                left + 30, detailTop + 8, 0xFFFFD98A);

        int cardGap = 9;
        int cardWidth = (panelW - 66 - cardGap * 2) / 3;
        for (int segment = 0; segment < 3; segment++) {
            int cardX = left + 30 + segment * (cardWidth + cardGap);
            int cardY = detailTop + 24;
            int integrity = ClientMeridianData.getIntegrity(selectedChannel, segment);
            int blockage = ClientMeridianData.getBlockage(selectedChannel, segment);
            g.fill(cardX, cardY, cardX + cardWidth, detailBottom - 8, 0xFF20594E);
            g.fill(cardX, cardY, cardX + cardWidth, cardY + 1, 0xFFFFD98A);
            g.drawString(font, readable(segmentName(segment)), cardX + 8, cardY + 6, 0xFFFFD98A);
            g.drawString(font, readable("Целостность"), cardX + 8, cardY + 21, 0xFFB7D9C6);
            g.drawString(font, readable(integrity + "%"), cardX + cardWidth - 35, cardY + 21,
                    inkGreen(integrity));
            drawInkBar(g, cardX + 8, cardY + 33, cardWidth - 16, integrity, 0xFF3F9B78);
            g.drawString(font, readable("Закупорка"), cardX + 8, cardY + 44, 0xFFB7D9C6);
            g.drawString(font, readable(blockage + "%"), cardX + cardWidth - 35, cardY + 44,
                    blockageInk(blockage));
            drawInkBar(g, cardX + 8, cardY + 56, cardWidth - 16, blockage,
                    blockage >= 60 ? 0xFFA44F3F : blockage >= 25 ? 0xFFD1A85F : 0xFF78916A);
        }
    }

    private void drawCultivatorFigure(GuiGraphics g, int x, int y) {
        // Original lotus-seated cultivator illustration with glowing meridian routes.
        g.blit(CULTIVATOR_FIGURE, x + 36, y + 8, 0, 0, 64, 96, 64, 96);
        g.drawCenteredString(font, readable("ДУХОВНОЕ ТЕЛО"), x + 68, y + 207, 0xFFFFD98A);
        g.drawCenteredString(font, readable("ДАНЬТЯНЬ"), x + 68, y + 221, 0xFFE7D8B8);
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
        g.fill(x, y, x + w, y + 4, 0xFF06191B);
        int filled = w * Math.max(0, Math.min(100, value)) / 100;
        g.fill(x, y, x + filled, y + 4, color);
        if (filled > 0) g.fill(x, y, x + filled, y + 1, 0x88B0F0C5);
    }

    private void drawBackButton(GuiGraphics g, int x, int y, int w, int h, int mouseX, int mouseY) {
        boolean hovered = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
        g.fill(x, y, x + w, y + h, hovered ? 0xFF0A201F : 0xFFB98D48);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, hovered ? 0xFF397E68 : 0xFF24584D);
        g.drawCenteredString(font, Component.translatable("gui.back"), x + w / 2, y + 6, 0xFFFFE6B0);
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
        return value >= 75 ? 0xFF8FE0B2 : value >= 45 ? 0xFFD1A85F : 0xFFA44F3F;
    }

    private static int blockageInk(int value) {
        return value >= 60 ? 0xFFA44F3F : value >= 25 ? 0xFFD1A85F : 0xFF8FE0B2;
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
