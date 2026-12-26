package com.renegadeimmortal.client;

import com.renegadeimmortal.network.BreakthroughPacket;
import com.renegadeimmortal.network.NetworkHandler;
import com.renegadeimmortal.network.ToggleMeditationPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class CultivationScreen extends Screen {
    private Button meditationButton;
    private Button breakthroughButton;

    public CultivationScreen() {
        super(Component.translatable("screen.renegadeimmortal.cultivation"));
    }

    @Override
    protected void init() {
        int centerX = width / 2;
        meditationButton = addRenderableWidget(Button.builder(meditationLabel(), button ->
                        NetworkHandler.sendToServer(new ToggleMeditationPacket()))
                .bounds(centerX - 100, height / 2 + 75, 200, 20)
                .build());
        breakthroughButton = addRenderableWidget(Button.builder(breakthroughLabel(), button ->
                        NetworkHandler.sendToServer(new BreakthroughPacket()))
                .bounds(centerX - 100, height / 2 + 101, 200, 20)
                .build());
        addRenderableWidget(Button.builder(Component.literal("Состояние меридианов"), button ->
                        minecraft.setScreen(new MeridianScreen()))
                .bounds(centerX - 100, height / 2 + 127, 200, 20)
                .build());
        addRenderableWidget(Button.builder(Component.translatable("gui.back"), button -> onClose())
                .bounds(centerX - 100, height / 2 + 153, 200, 20)
                .build());
    }

    private Component meditationLabel() {
        return Component.translatable(ClientCultivationData.isMeditating()
                ? "button.renegadeimmortal.stop_meditation"
                : "button.renegadeimmortal.start_meditation");
    }

    private Component breakthroughLabel() {
        return Component.translatable(ClientCultivationData.getLevel() >= 15
                ? "button.renegadeimmortal.cultivation_limit"
                : "button.renegadeimmortal.breakthrough");
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int centerX = width / 2;
        int panelLeft = centerX - 125;
        int panelTop = height / 2 - 140;

        graphics.fill(panelLeft, panelTop, panelLeft + 250, panelTop + 356, 0xE8201B25);
        graphics.fill(panelLeft + 2, panelTop + 2, panelLeft + 248, panelTop + 354, 0xE810111A);
        graphics.drawCenteredString(font, title, centerX, panelTop + 12, 0xFFE6C77A);
        graphics.drawString(font, Component.translatable("screen.renegadeimmortal.stage",
                ClientCultivationData.getStage()), panelLeft + 18, panelTop + 43, 0xFFFFFFFF);
        graphics.drawString(font, Component.translatable("screen.renegadeimmortal.qi",
                ClientCultivationData.getQi(), ClientCultivationData.getMaxQi()),
                panelLeft + 18, panelTop + 66, 0xFF8FD8F0);

        int barLeft = panelLeft + 18;
        int barTop = panelTop + 91;
        int barWidth = 214;
        graphics.fill(barLeft, barTop, barLeft + barWidth, barTop + 8, 0xFF34313B);
        double ratio = Math.min(1.0D, (double) ClientCultivationData.getQi()
                / (double) ClientCultivationData.getMaxQi());
        graphics.fill(barLeft, barTop, barLeft + (int) (barWidth * ratio), barTop + 8, 0xFF56A9C9);

        graphics.drawString(font, Component.translatable("screen.renegadeimmortal.meditation",
                Component.translatable(ClientCultivationData.isMeditating()
                        ? "screen.renegadeimmortal.active"
                        : "screen.renegadeimmortal.inactive")),
                panelLeft + 18, panelTop + 113, 0xFFDDDDDD);
        graphics.drawCenteredString(font,
                Component.translatable("screen.renegadeimmortal.breakthrough_hint",
                        ClientCultivationData.getMaxQi()),
                centerX, panelTop + 138, 0xFFAAA5B0);
        graphics.drawCenteredString(font,
                Component.translatable("screen.renegadeimmortal.preparation",
                        ClientCultivationData.getPreparation()),
                centerX, panelTop + 158, 0xFFE6C77A);

        if (meditationButton != null) {
            meditationButton.setMessage(meditationLabel());
        }
        if (breakthroughButton != null) {
            breakthroughButton.setMessage(breakthroughLabel());
            breakthroughButton.active = ClientCultivationData.canBreakthrough();
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
