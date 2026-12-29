package com.renegadeimmortal.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Displays active cultivation bonuses and the next realm-stage improvement. */
public final class CultivationEffectsScreen extends InkScreen {
    private static final ResourceLocation BACKGROUND = texture("effects_bg");
    private static final ResourceLocation DAMAGE_ICON = texture("icon_damage");
    private static final ResourceLocation GUARD_ICON = texture("icon_guard");
    private static final ResourceLocation QI_ICON = texture("icon_qi");

    public CultivationEffectsScreen() {
        super(Component.literal("Эффекты культивации"));
    }

    @Override
    protected void drawCanvas(GuiGraphics g, int mouseX, int mouseY) {
        image(g, BACKGROUND, 0, 0, CANVAS_W, CANVAS_H);

        String currentStage = ClientCultivationData.getStage();
        int realm = currentStage.startsWith("Формирование ядра") ? 2
                : currentStage.startsWith("Создание основы") ? 1 : 0;
        int level = ClientCultivationData.getLevel();
        long maxQi = ClientCultivationData.getMaxQi();
        text(g, ClientCultivationData.getStage(), 240, 52, 300, PAPER, true);

        text(g, "СЕЙЧАС", 116, 78, 180, GOLD, true);
        int damage = damageBonus(realm, level);
        double guard = defenseBonus(realm, level);
        row(g, 30, 94, DAMAGE_ICON, "Урон", signed(damage) + "%", damage / 51.0D, 0xFFE0705C, null);
        row(g, 30, 132, GUARD_ICON, "Защита", signed(guard) + "%", guard / 22.0D, 0xFF5FD0B8, null);
        row(g, 30, 170, QI_ICON, "Запас Ци", Long.toString(maxQi), realm == 0 ? 1.0D / 3.0D : 1.0D,
                0xFF6FA8F0, null);
        int injury = ClientCultivationData.getCultivationInjury();
        text(g, "Культивационная травма: " + injury + "%", 116, 212, 180,
                injury <= 25 ? JADE : 0xFFE0705C, true);

        text(g, "СЛЕДУЮЩАЯ СТУПЕНЬ", 364, 78, 180, GOLD, true);
        if (realm >= 2 && level >= 3) {
            text(g, "Вершина Формирования ядра", 364, 124, 180, PAPER, true);
            text(g, "Дальнейшие сферы", 364, 148, 180, MUTED, true);
            text(g, "будут открываться", 364, 160, 180, MUTED, true);
            text(g, "в следующих этапах.", 364, 172, 180, MUTED, true);
        } else {
            boolean newRealm = (realm == 0 && level >= 15)
                    || (realm == 1 && level >= 3);
            int nextRealm = newRealm ? realm + 1 : realm;
            int nextLevel = newRealm ? 1 : level + 1;
            int nextDamage = damageBonus(nextRealm, nextLevel);
            double nextGuard = defenseBonus(nextRealm, nextLevel);
            long nextQi = newRealm ? (maxQi > Long.MAX_VALUE / 3L ? Long.MAX_VALUE : maxQi * 3L) : maxQi;
            row(g, 278, 94, DAMAGE_ICON, "Урон", signed(nextDamage) + "%", nextDamage / 51.0D,
                    0xFFE0705C, gain(nextDamage - damage));
            row(g, 278, 132, GUARD_ICON, "Защита", signed(nextGuard) + "%", nextGuard / 22.0D,
                    0xFF5FD0B8, gain(nextGuard - guard));
            row(g, 278, 170, QI_ICON, "Запас Ци", Long.toString(nextQi),
                    nextRealm == 0 ? 1.0D / 3.0D : 1.0D, 0xFF6FA8F0, newRealm ? "×3" : null);
            text(g, nextStageName(nextRealm, nextLevel), 364, 212, 180, JADE, true);
        }

        button(g, 170, 244, 140, 26, "Назад", mouseX, mouseY, true);
    }

    /** Строка эффекта: значок, название, значение, прирост и полоса относительно текущего предела мода. */
    private void row(GuiGraphics g, int x, int y, ResourceLocation icon, String label, String value,
                     double fill, int color, String gain) {
        image(g, icon, x, y, 20, 20);
        text(g, label, x + 27, y + 2, 62, PAPER, false);
        if (gain != null) text(g, gain, x + 106, y + 2, 34, GOLD, true);
        text(g, value, x + 151, y + 2, 48, color, true);
        int width = 145;
        int filled = (int) Math.round(width * Math.max(0.0D, Math.min(1.0D, fill)));
        g.fill(x + 27, y + 14, x + 27 + width, y + 18, 0xFF05080F);
        g.fill(x + 27, y + 14, x + 27 + filled, y + 18, color);
        if (filled > 0) g.fill(x + 27, y + 14, x + 27 + filled, y + 15, 0x88FFFFFF);
    }

    private static String gain(double difference) {
        return difference > 0.0D ? "▲" + signed(difference).substring(1) : null;
    }

    private static int damageBonus(int realm, int level) {
        if (level <= 0) return 0;
        if (realm == 0) return level;
        return realm == 1 ? 15 + Math.max(0, level - 1) * 5 : 35 + Math.max(0, level - 1) * 8;
    }

    private static double defenseBonus(int realm, int level) {
        if (level <= 0) return 0.0D;
        if (realm == 0) return level * 0.5D;
        return realm == 1 ? 10.0D + Math.max(0, level - 1) * 3.0D
                : Math.min(22.0D, 16.0D + Math.max(0, level - 1) * 3.0D);
    }

    private static String signed(double value) {
        return (value > 0 ? "+" : "") + (value == Math.rint(value)
                ? Integer.toString((int) value) : String.format(java.util.Locale.ROOT, "%.1f", value));
    }

    private static String nextStageName(int realm, int level) {
        if (realm == 0) return "Сгущение Ци — " + level + "-й уровень";
        String[] names = {"", "Начальная ступень", "Средняя ступень", "Поздняя ступень"};
        String realmName = realm >= 2 ? "Формирование ядра" : "Создание основы";
        return realmName + " — " + names[Math.max(1, Math.min(3, level))];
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
