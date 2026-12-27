package com.renegadeimmortal.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Meridian inspection screen with a full-size cultivator illustration and kit artwork. */
public final class MeridianScreen extends Screen {
    private static final int BOOK_WIDTH = 640;
    private static final int BOOK_HEIGHT = 430;
    private static final int ROW_HEIGHT = 25;
    private int selectedChannel;

    public MeridianScreen() {
        super(Component.literal("Внутренние меридианы"));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, 0xB8071112);
        int w = Math.min(BOOK_WIDTH, width - 16);
        int h = Math.min(BOOK_HEIGHT, height - 12);
        int x = (width - w) / 2;
        int y = (height - h) / 2;

        XianxiaGui.drawWindow(g, x, y, w, h);
        int ribbonW = Math.min(370, w - 80);
        XianxiaGui.drawTitle(g, x + (w - ribbonW) / 2, y + 7, ribbonW, 62);
        g.drawCenteredString(font, title, x + w / 2, y + 24, 0xFFFFE7B5);
        g.drawCenteredString(font, Component.literal("КАРТА ДУХОВНОГО ТЕЛА"),
                x + w / 2, y + 47, 0xFFD8C9A6);

        int flow = ClientMeridianData.getFlowEfficiency();
        int summaryY = y + 78;
        g.drawString(font, Component.literal("Циркуляция Ци"), x + 27, summaryY + 6, 0xFFB7D9C6);
        g.drawString(font, Component.literal(flow + "%"), x + w - 56, summaryY + 6, colorFor(flow));
        int barX = x + 132;
        int barW = w - 205;
        g.fill(barX, summaryY + 8, barX + barW, summaryY + 15, 0xFF07100F);
        g.fill(barX, summaryY + 8, barX + barW * flow / 100, summaryY + 15, 0xFF6FBF98);

        int contentY = summaryY + 31;
        int leftX = x + 23;
        int leftW = 218;
        int listX = leftX + leftW + 14;
        int listRight = x + w - 23;
        int listW = listRight - listX;

        g.fill(leftX, contentY, leftX + leftW, contentY + 274, 0x9A071313);
        g.fill(listX, contentY, listRight, contentY + 224, 0x9A071313);
        g.drawCenteredString(font, Component.literal("КУЛЬТИВАТОР"),
                leftX + leftW / 2, contentY + 8, 0xFFFFD98A);
        XianxiaGui.drawCultivator(g, leftX + 12, contentY + 28, leftW - 24, 232);
        g.drawCenteredString(font, Component.literal("ДАНЬТЯНЬ"),
                leftX + leftW / 2, contentY + 253, 0xFFFFD98A);

        g.drawString(font, Component.literal("ЭНЕРГЕТИЧЕСКИЕ КАНАЛЫ"),
                listX + 10, contentY + 9, 0xFFFFD98A);
        g.drawString(font, Component.literal("НАЧ."), listRight - 137, contentY + 9, 0xFFD8C9A6);
        g.drawString(font, Component.literal("СРЕД."), listRight - 91, contentY + 9, 0xFFD8C9A6);
        g.drawString(font, Component.literal("КОН."), listRight - 44, contentY + 9, 0xFFD8C9A6);

        for (int channel = 0; channel < 8; channel++) {
            int rowY = contentY + 29 + channel * ROW_HEIGHT;
            boolean selected = channel == selectedChannel;
            if (selected) {
                g.fill(listX + 4, rowY - 2, listRight - 4, rowY + 20, 0x886E5835);
                g.fill(listX + 4, rowY - 2, listX + 7, rowY + 20, 0xFFFFD98A);
            } else if ((channel & 1) == 0) {
                g.fill(listX + 8, rowY + 19, listRight - 8, rowY + 20, 0x443B7564);
            }
            g.drawString(font, Component.literal((channel + 1) + ". " + channelName(channel)),
                    listX + 12, rowY + 5, 0xFFE7D8B8);
            for (int segment = 0; segment < 3; segment++) {
                int integrity = ClientMeridianData.getIntegrity(channel, segment);
                int blockage = ClientMeridianData.getBlockage(channel, segment);
                int effective = integrity * (100 - blockage) / 100;
                int cellX = listRight - 142 + segment * 47;
                g.drawCenteredString(font, Component.literal(effective + "%"),
                        cellX + 19, rowY + 5, colorFor(effective));
            }
        }

        int detailY = contentY + 235;
        g.fill(listX, detailY, listRight, contentY + 274, 0x9A071313);
        g.drawString(font, Component.literal("ВЫБРАННЫЙ КАНАЛ: " +
                channelName(selectedChannel).toUpperCase()), listX + 10, detailY + 7, 0xFFFFD98A);
        int cardGap = 7;
        int cardW = (listW - 26 - cardGap * 2) / 3;
        for (int segment = 0; segment < 3; segment++) {
            int cardX = listX + 9 + segment * (cardW + cardGap);
            int integrity = ClientMeridianData.getIntegrity(selectedChannel, segment);
            int blockage = ClientMeridianData.getBlockage(selectedChannel, segment);
            g.drawString(font, Component.literal(segmentName(segment)), cardX, detailY + 23, 0xFFB7D9C6);
            g.drawString(font, Component.literal("Целостность " + integrity + "%"),
                    cardX, detailY + 36, colorFor(integrity));
            g.drawString(font, Component.literal("Закупорка " + blockage + "%"),
                    cardX, detailY + 49, colorFor(100 - blockage));
        }

        int backX = x + w / 2 - 54;
        int backY = y + h - 34;
        boolean hovered = mouseX >= backX && mouseX <= backX + 108 &&
                mouseY >= backY && mouseY <= backY + 25;
        XianxiaGui.drawButton(g, backX, backY, 108, 25, hovered, true);
        g.drawCenteredString(font, Component.translatable("gui.back"),
                backX + 54, backY + 8, 0xFF34291B);
        super.render(g, mouseX, mouseY, partialTick);
    }

    private static int colorFor(int value) {
        return value >= 75 ? 0xFF8FE0B2 : value >= 45 ? 0xFFD1A85F : 0xFFA44F3F;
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
        if (button == 0) {
            int w = Math.min(BOOK_WIDTH, width - 16);
            int h = Math.min(BOOK_HEIGHT, height - 12);
            int x = (width - w) / 2;
            int y = (height - h) / 2;
            int contentY = y + 78 + 31;
            int listX = x + 23 + 218 + 14;
            int listRight = x + w - 23;
            for (int channel = 0; channel < 8; channel++) {
                int rowY = contentY + 29 + channel * ROW_HEIGHT;
                if (mouseX >= listX && mouseX <= listRight &&
                        mouseY >= rowY - 2 && mouseY <= rowY + 20) {
                    selectedChannel = channel;
                    return true;
                }
            }
            int backX = x + w / 2 - 54;
            int backY = y + h - 34;
            if (mouseX >= backX && mouseX <= backX + 108 &&
                    mouseY >= backY && mouseY <= backY + 25) {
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
