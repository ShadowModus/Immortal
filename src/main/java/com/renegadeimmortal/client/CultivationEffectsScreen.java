package com.renegadeimmortal.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Displays active cultivation bonuses and the next realm-stage improvement. */
public final class CultivationEffectsScreen extends InkScreen {
    public CultivationEffectsScreen() {
        super(Component.literal("Эффекты культивации"));
    }

    @Override
    protected void drawCanvas(GuiGraphics g, int mouseX, int mouseY) {
        image(g, texture("cultivation_bg"), 0, 0, CANVAS_W, CANVAS_H);

        text(g, "ЭФФЕКТЫ КУЛЬТИВАЦИИ", 240, 24, 300, GOLD, true);
        text(g, ClientCultivationData.getStage(), 240, 43, 300, PAPER, true);

        text(g, "ТЕКУЩИЕ ЭФФЕКТЫ", 120, 78, 190, GOLD, true);
        text(g, "СЛЕДУЮЩАЯ СТУПЕНЬ", 360, 78, 190, GOLD, true);
        drawScrollRule(g, 32, 91, 220);
        drawScrollRule(g, 260, 91, 220);

        int realm = ClientCultivationData.getMaxLevel() == 3 ? 1 : 0;
        int level = ClientCultivationData.getLevel();

        text(g, "Урон", 48, 119, 130, PAPER, false);
        text(g, signed(damageBonus(realm, level)) + "%", 211, 119, 64, JADE, true);
        text(g, "Снижение получаемого", 48, 148, 160, PAPER, false);
        text(g, "урона", 48, 161, 130, PAPER, false);
        text(g, signed(defenseBonus(realm, level)) + "%", 211, 161, 64, JADE, true);

        text(g, "Эти бонусы действуют", 120, 198, 190, MUTED, true);
        text(g, "постоянно и зависят от", 120, 211, 190, MUTED, true);
        text(g, "текущей ступени.", 120, 224, 190, MUTED, true);

        if (realm == 1 && level >= 3) {
            text(g, "Предел текущей версии", 360, 119, 190, PAPER, true);
            text(g, "Следующие ступени будут", 360, 148, 190, MUTED, true);
            text(g, "добавлены вместе с их", 360, 161, 190, MUTED, true);
            text(g, "механиками культивации.", 360, 174, 190, MUTED, true);
        } else {
            int nextRealm = realm;
            int nextLevel = level + 1;
            if (realm == 0 && level >= 15) {
                nextRealm = 1;
                nextLevel = 1;
            }
            text(g, nextStageName(nextRealm, nextLevel), 360, 119, 190, PAPER, true);
            text(g, "Урон", 288, 148, 120, PAPER, false);
            text(g, signed(damageBonus(nextRealm, nextLevel)) + "%", 438, 148, 64, JADE, true);
            text(g, "Снижение получаемого", 288, 174, 145, PAPER, false);
            text(g, "урона", 288, 187, 120, PAPER, false);
            text(g, signed(defenseBonus(nextRealm, nextLevel)) + "%", 438, 187, 64, JADE, true);
            text(g, "После успешного прорыва", 360, 224, 210, MUTED, true);
        }

        button(g, 170, 244, 140, 26, "Назад", mouseX, mouseY, true);
    }

    private void drawScrollRule(GuiGraphics g, int x, int y, int width) {
        for (int i = 0; i < width / 8; i++) {
            node(g, x + i * 8, y, 0x887D9B9A);
        }
    }

    private static int damageBonus(int realm, int level) {
        if (level <= 0) return 0;
        return realm == 0 ? level : 15 + Math.max(0, level - 1) * 5;
    }

    private static double defenseBonus(int realm, int level) {
        if (level <= 0) return 0.0D;
        return realm == 0 ? level * 0.5D : 10.0D + Math.max(0, level - 1) * 3.0D;
    }

    private static String signed(double value) {
        return (value > 0 ? "+" : "") + (value == Math.rint(value)
                ? Integer.toString((int) value) : String.format(java.util.Locale.ROOT, "%.1f", value));
    }

    private static String nextStageName(int realm, int level) {
        if (realm == 0) return "Сгущение Ци — " + level + "-й уровень";
        String[] names = {"", "Начальная ступень", "Средняя ступень", "Поздняя ступень"};
        return "Создание основы — " + names[Math.max(1, Math.min(3, level))];
    }

    @Override
    protected boolean clickCanvas(int mouseX, int mouseY) {
        if (inside(mouseX, mouseY, 170, 244, 140, 26)) {
            minecraft.setScreen(new CultivationScreen());
            return true;
        }
        return false;
    }
}
