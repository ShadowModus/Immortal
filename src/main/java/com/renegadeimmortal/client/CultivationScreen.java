package com.renegadeimmortal.client;

import com.mojang.math.Axis;
import com.renegadeimmortal.network.BreakthroughPacket;
import com.renegadeimmortal.network.InsightActionPacket;
import com.renegadeimmortal.network.NetworkHandler;
import com.renegadeimmortal.network.ToggleMeditationPacket;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Окно культивации: жемчужина-сосуд Ци в кольце восьми триграмм и два свитка. */
public final class CultivationScreen extends InkScreen {
    private static final ResourceLocation BACKGROUND = texture("cultivation_bg");
    private static final ResourceLocation BEAD_EMPTY = texture("bead_empty");
    private static final ResourceLocation BEAD_FULL = texture("bead_full");
    private static final ResourceLocation HALO = texture("halo_ring");

    private static final int BEAD_X = 240;
    private static final int BEAD_Y = 122;
    private static final int BUTTON_Y = 244;
    private static final int BUTTON_W = 140;
    private static final int BUTTON_H = 26;
    private static final int[] BUTTON_X = {22, 170, 318};

    public CultivationScreen() {
        super(Component.translatable("screen.renegadeimmortal.cultivation"));
    }

    @Override
    protected void drawCanvas(GuiGraphics g, int mouseX, int mouseY) {
        image(g, BACKGROUND, 0, 0, CANVAS_W, CANVAS_H);

        long qi = ClientCultivationData.getQi();
        long maxQi = Math.max(1L, ClientCultivationData.getMaxQi());
        double fill = Math.min(1.0D, qi / (double) maxQi);
        boolean meditating = ClientCultivationData.isMeditating();

        drawBead(g, fill, meditating);
        text(g, "Ци  " + qi + " / " + maxQi, BEAD_X, 196, 150, GOLD, true);
        drawPreparation(g);
        drawStageScroll(g);
        button(g, 26, 204, 116, 20, "Эффекты  ›", mouseX, mouseY, true);
        drawSpiritScroll(g, meditating, fill >= 1.0D, mouseX, mouseY);

        button(g, BUTTON_X[0], BUTTON_Y, BUTTON_W, BUTTON_H,
                meditating ? "Завершить медитацию" : "Начать медитацию", mouseX, mouseY, true);
        button(g, BUTTON_X[1], BUTTON_Y, BUTTON_W, BUTTON_H, "Совершить прорыв",
                mouseX, mouseY, ClientCultivationData.canBreakthrough());
        button(g, BUTTON_X[2], BUTTON_Y, BUTTON_W, BUTTON_H, "Меридианы", mouseX, mouseY, true);
    }

    private void drawBead(GuiGraphics g, double fill, boolean meditating) {
        long time = Util.getMillis();
        g.pose().pushPose();
        g.pose().translate(BEAD_X, BEAD_Y, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees((time % (meditating ? 24000L : 90000L))
                * 360.0F / (meditating ? 24000L : 90000L)));
        image(g, HALO, -68, -68, 136, 136);
        g.pose().popPose();

        image(g, BEAD_EMPTY, BEAD_X - 48, BEAD_Y - 48, 96, 96);
        if (fill > 0.0D) {
            int level = (int) Math.round(80 * fill);
            int cut = fill >= 1.0D ? 0 : 88 - level;
            g.blit(BEAD_FULL, BEAD_X - 48, BEAD_Y - 48 + cut, 96, 96 - cut,
                    0.0F, cut * 2.0F, 192, 192 - cut * 2, 192, 192);
        }
        if (meditating) {
            for (int i = 0; i < 14; i++) {
                float t = ((time + i * 271L) % 3800L) / 3800.0F;
                double angle = i * 2.4D + t * 2.0D;
                double radius = 70.0D * (1.0F - t);
                node(g, BEAD_X + (int) (Math.cos(angle) * radius),
                        BEAD_Y + (int) (Math.sin(angle) * radius), 0xFF58B8C8);
            }
        }
        text(g, (int) (fill * 100) + "%", BEAD_X, BEAD_Y - 4, 60, 0xFFFFFFFF, true);
    }

    private void drawPreparation(GuiGraphics g) {
        int preparation = ClientCultivationData.getPreparation();
        text(g, "Подготовка основы: " + preparation + "%", BEAD_X, 212, 150, JADE, true);
        for (int i = 0; i < 20; i++) {
            node(g, BEAD_X - 66 + i * 7, 230, preparation >= (i + 1) * 5 ? 0xFFFFC866
                    : i == 4 ? 0xFF7A3038 : 0xFF232838);
        }
    }

    private void drawStageScroll(GuiGraphics g) {
        int level = ClientCultivationData.getLevel();
        text(g, "СТУПЕНЬ", 84, 61, 116, GOLD, true);
        text(g, ClientCultivationData.getStage(), 84, 80, 116, PAPER, true);
        text(g, "Ступень " + level + " из " + ClientCultivationData.getMaxLevel(), 84, 93, 116, JADE, true);
        for (int i = 0; i < 15; i++) {
            int x = 44 + (i % 5) * 20;
            int y = 122 + (i / 5) * 24;
            node(g, x, y, i < (int) Math.ceil(level * 15.0D / ClientCultivationData.getMaxLevel())
                    ? 0xFF7FF0E8 : 0xFF343A52);
        }
        int needFlow = level == 15 && ClientCultivationData.getMaxLevel() == 15 ? 70
                : level == 3 && ClientCultivationData.getStage().startsWith("Создание основы") ? 80 : 0;
        text(g, "Поток Ци: " + ClientMeridianData.getFlowEfficiency() + "%" + (needFlow > 0 ? " из " + needFlow + "%" : ""),
                84, 193, 116, ClientMeridianData.getFlowEfficiency() >= needFlow ? PAPER : 0xFFE0705C, true);
    }

    private void drawSpiritScroll(GuiGraphics g, boolean meditating, boolean full, int mouseX, int mouseY) {
        text(g, "СОСТОЯНИЕ ДУХА", 396, 61, 116, GOLD, true);
        text(g, meditating ? "Медитация" : "Покой", 396, 80, 116, meditating ? 0xFF8FF0C8 : PAPER, true);
        text(g, "ДЛЯ ПРОРЫВА", 396, 106, 116, GOLD, true);
        condition(g, 126, "Полный запас Ци", full);
        boolean qiRealmTransition = ClientCultivationData.getMaxLevel() == 15
                && ClientCultivationData.getLevel() == 15;
        boolean coreRealmTransition = ClientCultivationData.getStage().startsWith("Создание основы")
                && ClientCultivationData.getLevel() == 3;
        boolean realmTransition = qiRealmTransition || coreRealmTransition;
        int requiredInjury = coreRealmTransition ? 15 : 25;
        condition(g, 144, realmTransition ? "Основа готова на 100%" : "Основа от 25%",
                ClientCultivationData.getPreparation() >= (realmTransition ? 100 : 25));
        int injury = ClientCultivationData.getCultivationInjury();
        condition(g, 162, "Травма не выше " + requiredInjury + "%", injury <= requiredInjury);
        drawInsightPanel(g, mouseX, mouseY);
    }

    private void drawInsightPanel(GuiGraphics g, int mouseX, int mouseY) {
        text(g, "ПОСТИЖЕНИЕ", 396, 184, 116, GOLD, true);
        if (!ClientCultivationData.hasRequiredInsight()) {
            text(g, "Не требуется", 396, 202, 116, JADE, true);
            return;
        }

        text(g, ClientCultivationData.getInsightTitle(), 396, 195, 116, PAPER, true);
        java.util.List<net.minecraft.util.FormattedCharSequence> lines = font.split(
                Component.literal(ClientCultivationData.getInsightDescription()), 116);
        // Ограничиваем область описания свитка: длинные формулировки не заходят
        // на шкалу практики и соседние элементы интерфейса.
        g.enableScissor(340, 203, 456, 223);
        for (int i = 0; i < Math.min(2, lines.size()); i++) {
            int lineWidth = font.width(lines.get(i));
            g.drawString(font, lines.get(i), 396 - lineWidth / 2, 205 + i * 9, JADE);
        }
        g.disableScissor();
        int progress = ClientCultivationData.getInsightProgress();
        int required = ClientCultivationData.getInsightRequiredProgress();
        if ("core_compression".equals(ClientCultivationData.getInsightId())) {
            int phase = Math.min(3, progress / 20 + 1);
            int phaseProgress = progress >= 60 ? 20 : progress % 20;
            text(g, "Этап " + phase + "/3 · " + phaseProgress + "/20 сек", 396, 224, 116, JADE, true);
        } else {
            text(g, "Практика " + progress + "/" + required + " сек", 396, 224, 116, JADE, true);
        }
        boolean readyToConfirm = progress >= required && !ClientCultivationData.isInsightComplete();
        String label = ClientCultivationData.isInsightComplete() ? "Постигнуто"
                : readyToConfirm ? "Подтвердить"
                : ClientCultivationData.isInsightActive() ? "Практика идёт" : "Начать практику";
        button(g, 340, 232, 112, 12, label, mouseX, mouseY,
                !ClientCultivationData.isInsightComplete() && (!ClientCultivationData.isInsightActive() || readyToConfirm));
    }

    private void condition(GuiGraphics g, int y, String label, boolean met) {
        node(g, 345, y + 4, met ? 0xFF7FF0A8 : 0xFF8A3840);
        text(g, label, 355, y, 100, met ? PAPER : MUTED, false);
    }

    @Override
    protected boolean clickCanvas(int mouseX, int mouseY) {
        if (inside(mouseX, mouseY, 340, 232, 112, 12)) {
            if (ClientCultivationData.hasRequiredInsight() && !ClientCultivationData.isInsightComplete()
                    && (!ClientCultivationData.isInsightActive()
                    || ClientCultivationData.getInsightProgress() >= ClientCultivationData.getInsightRequiredProgress())) {
                boolean confirm = ClientCultivationData.getInsightProgress() >= ClientCultivationData.getInsightRequiredProgress();
                NetworkHandler.sendToServer(new InsightActionPacket(confirm));
            }
            return true;
        }
        if (inside(mouseX, mouseY, 26, 204, 116, 20)) {
            minecraft.setScreen(new CultivationEffectsScreen());
            return true;
        }
        if (inside(mouseX, mouseY, BUTTON_X[0], BUTTON_Y, BUTTON_W, BUTTON_H)) {
            NetworkHandler.sendToServer(new ToggleMeditationPacket());
            return true;
        }
        if (inside(mouseX, mouseY, BUTTON_X[1], BUTTON_Y, BUTTON_W, BUTTON_H)) {
            if (ClientCultivationData.canBreakthrough()) NetworkHandler.sendToServer(new BreakthroughPacket());
            return true;
        }
        if (inside(mouseX, mouseY, BUTTON_X[2], BUTTON_Y, BUTTON_W, BUTTON_H)) {
            minecraft.setScreen(new MeridianScreen());
            return true;
        }
        return false;
    }
}
