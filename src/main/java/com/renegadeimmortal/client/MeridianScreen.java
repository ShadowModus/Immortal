package com.renegadeimmortal.client;

import com.renegadeimmortal.cultivation.MeridianCleansing;
import com.renegadeimmortal.network.CleanseMeridiansPacket;
import com.renegadeimmortal.network.NetworkHandler;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Карта духовного тела: 24 участка светятся на силуэте, выбранный канал разобран справа. */
public final class MeridianScreen extends InkScreen {
    private static final ResourceLocation BACKGROUND = texture("meridian_bg");

    private static final String[] NAMES = {"Центральный", "Сердечный", "Лёгочный", "Печёночный",
            "Почечный", "Конечностей", "Даньтянь", "Управляющий"};
    private static final String[] SEGMENTS = {"Начало", "Середина", "Конец"};

    /** Положение участков на силуэте: [канал][участок]{x, y}. */
    private static final int[][][] NODES = {
            {{104, 112}, {104, 132}, {104, 152}},
            {{116, 122}, {132, 138}, {142, 162}},
            {{92, 122}, {76, 138}, {66, 162}},
            {{118, 146}, {122, 162}, {132, 174}},
            {{90, 146}, {86, 162}, {76, 174}},
            {{146, 206}, {104, 210}, {62, 206}},
            {{90, 186}, {104, 176}, {118, 186}},
            {{104, 68}, {104, 84}, {104, 97}}
    };

    private static final int ROW_Y = 72;
    private static final int ROW_H = 14;
    private int selected;

    public MeridianScreen() {
        super(Component.literal("Внутренние меридианы"));
    }

    @Override
    protected void drawCanvas(GuiGraphics g, int mouseX, int mouseY) {
        image(g, BACKGROUND, 0, 0, CANVAS_W, CANVAS_H);
        drawBody(g);
        drawList(g, mouseX, mouseY);
        drawDetails(g);
        int flow = ClientMeridianData.getFlowEfficiency();
        text(g, "Циркуляция Ци: " + flow + "%", 104, 258, 170, conditionColor(flow), true);
        button(g, 206, 252, 144, 22, "Очистить · " + MeridianCleansing.QI_COST + " Ци", mouseX, mouseY, canCleanse());
        button(g, 356, 252, 100, 22, "Назад", mouseX, mouseY, true);
    }

    private void drawBody(GuiGraphics g) {
        int pulse = (int) (Util.getMillis() / 180L % 8L);
        for (int channel = 0; channel < NODES.length; channel++) {
            boolean active = channel == selected;
            for (int segment = 0; segment < 2; segment++) {
                int[] a = NODES[channel][segment];
                int[] b = NODES[channel][segment + 1];
                for (int i = 1; i < 8; i++) {
                    int x = a[0] + (b[0] - a[0]) * i / 8;
                    int y = a[1] + (b[1] - a[1]) * i / 8;
                    g.fill(x, y, x + 1, y + 1, !active ? 0x555FA8B0 : i == pulse ? 0xFFFFFFFF : 0xFFF8DA94);
                }
            }
            for (int segment = 0; segment < 3; segment++) {
                int[] p = NODES[channel][segment];
                if (active) node(g, p[0], p[1], 0xFFFFFFFF);
                int color = conditionColor(effective(channel, segment));
                g.fill(p[0] - 2, p[1] - 2, p[0] + 2, p[1] + 2, color);
                if (!active) node(g, p[0], p[1], color);
            }
        }
    }

    private void drawList(GuiGraphics g, int mouseX, int mouseY) {
        text(g, "КАНАЛ", 212, 59, 90, GOLD, false);
        for (int segment = 0; segment < 3; segment++) {
            text(g, segment == 0 ? "НАЧ." : segment == 1 ? "СРЕД." : "КОН.", 344 + segment * 42, 59, 36, GOLD, true);
        }
        for (int channel = 0; channel < NAMES.length; channel++) {
            int y = ROW_Y + channel * ROW_H;
            if (channel == selected) {
                g.fillGradient(206, y - 3, 456, y + 10, 0x88A8262E, 0x55501A2A);
                g.fill(206, y - 3, 208, y + 10, GOLD);
            } else if (inside(mouseX, mouseY, 206, y - 3, 250, ROW_H)) {
                g.fill(206, y - 3, 456, y + 10, 0x33FFFFFF);
            }
            text(g, NAMES[channel], 212, y, 110, PAPER, false);
            for (int segment = 0; segment < 3; segment++) {
                int value = effective(channel, segment);
                text(g, value + "%", 344 + segment * 42, y, 36, conditionColor(value), true);
            }
        }
    }

    private void drawDetails(GuiGraphics g) {
        g.fill(208, 186, 454, 187, 0x88D8B36B);
        text(g, NAMES[selected].toUpperCase(), 331, 192, 240, GOLD, true);
        for (int segment = 0; segment < 3; segment++) {
            int x = 210 + segment * 82;
            int integrity = ClientMeridianData.getIntegrity(selected, segment);
            int blockage = ClientMeridianData.getBlockage(selected, segment);
            text(g, SEGMENTS[segment], x, 205, 76, JADE, false);
            text(g, "Цел. " + integrity + "%", x, 217, 76, PAPER, false);
            bar(g, x, 227, integrity, conditionColor(integrity));
            text(g, "Засор " + blockage + "%", x, 232, 76, PAPER, false);
            bar(g, x, 242, blockage, blockage >= 60 ? 0xFFE0584C : 0xFFD1A85F);
        }
    }

    private static void bar(GuiGraphics g, int x, int y, int value, int color) {
        g.fill(x, y, x + 76, y + 3, 0xFF05080F);
        g.fill(x, y, x + 76 * Math.max(0, Math.min(100, value)) / 100, y + 3, color);
    }

    private static int effective(int channel, int segment) {
        return ClientMeridianData.getIntegrity(channel, segment)
                * (100 - ClientMeridianData.getBlockage(channel, segment)) / 100;
    }

    private static int conditionColor(int value) {
        return value >= 75 ? 0xFF7FF0C8 : value >= 45 ? 0xFFF0C060 : 0xFFE0584C;
    }

    /** Кнопка активна, когда есть что очищать и хватает Ци; окончательно проверяет сервер. */
    private static boolean canCleanse() {
        if (ClientCultivationData.getQi() < MeridianCleansing.QI_COST) return false;
        for (int channel = 0; channel < NAMES.length; channel++) {
            for (int segment = 0; segment < 3; segment++) {
                if (ClientMeridianData.getBlockage(channel, segment) > 0) return true;
            }
        }
        return false;
    }

    @Override
    protected boolean clickCanvas(int mouseX, int mouseY) {
        for (int channel = 0; channel < NAMES.length; channel++) {
            boolean row = inside(mouseX, mouseY, 206, ROW_Y - 3 + channel * ROW_H, 250, ROW_H);
            for (int[] p : NODES[channel]) row |= inside(mouseX, mouseY, p[0] - 5, p[1] - 5, 10, 10);
            if (row) {
                selected = channel;
                return true;
            }
        }
        if (inside(mouseX, mouseY, 206, 252, 144, 22)) {
            if (canCleanse()) NetworkHandler.sendToServer(new CleanseMeridiansPacket());
            return true;
        }
        if (inside(mouseX, mouseY, 356, 252, 100, 22)) {
            minecraft.setScreen(new CultivationScreen());
            return true;
        }
        return false;
    }
}
