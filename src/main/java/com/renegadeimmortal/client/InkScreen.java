package com.renegadeimmortal.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * Базовый экран на холсте 480x280. Холст целиком уменьшается под маленькие окна,
 * поэтому раскладка не «разъезжается» ни при каком масштабе интерфейса.
 */
abstract class InkScreen extends Screen {
    protected static final int CANVAS_W = 480;
    protected static final int CANVAS_H = 280;

    protected static final int GOLD = 0xFFF8DA94;
    protected static final int JADE = 0xFF9FD8D0;
    protected static final int PAPER = 0xFFE9DFC6;
    protected static final int MUTED = 0xFF8C93A6;

    private static final ResourceLocation BUTTONS = texture("buttons");
    private static final ResourceLocation NODE = texture("node");

    private float scale = 1.0F;
    private int originX;
    private int originY;

    protected InkScreen(Component title) {
        super(title);
    }

    protected static ResourceLocation texture(String name) {
        return new ResourceLocation("renegadeimmortal", "textures/gui/" + name + ".png");
    }

    protected abstract void drawCanvas(GuiGraphics g, int mouseX, int mouseY);

    protected abstract boolean clickCanvas(int mouseX, int mouseY);

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        scale = Math.min(1.0F, Math.min((width - 4) / (float) CANVAS_W, (height - 4) / (float) CANVAS_H));
        originX = Math.round((width - CANVAS_W * scale) / 2.0F);
        originY = Math.round((height - CANVAS_H * scale) / 2.0F);
        g.pose().pushPose();
        g.pose().translate(originX, originY, 0);
        g.pose().scale(scale, scale, 1.0F);
        RenderSystem.enableBlend();
        drawCanvas(g, toCanvasX(mouseX), toCanvasY(mouseY));
        g.pose().popPose();
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && clickCanvas(toCanvasX(mouseX), toCanvasY(mouseY))) return true;
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private int toCanvasX(double x) {
        return (int) Math.floor((x - originX) / scale);
    }

    private int toCanvasY(double y) {
        return (int) Math.floor((y - originY) / scale);
    }

    protected static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /** Текстура двойного разрешения, растянутая в прямоугольник w x h. */
    protected static void image(GuiGraphics g, ResourceLocation tex, int x, int y, int w, int h) {
        RenderSystem.enableBlend();
        g.blit(tex, x, y, w, h, 0.0F, 0.0F, w * 2, h * 2, w * 2, h * 2);
    }

    /** Строка, которая при нехватке места уменьшается, а не вылезает за рамку. */
    protected void text(GuiGraphics g, String value, int x, int y, int maxWidth, int color, boolean centered) {
        int raw = font.width(value);
        float k = raw > maxWidth ? maxWidth / (float) raw : 1.0F;
        g.pose().pushPose();
        g.pose().translate(centered ? x - raw * k / 2.0F : x, y, 0);
        g.pose().scale(k, k, 1.0F);
        g.drawString(font, value, 0, 0, color);
        g.pose().popPose();
    }

    protected void button(GuiGraphics g, int x, int y, int w, int h, String label,
                          int mouseX, int mouseY, boolean enabled) {
        int state = !enabled ? 2 : inside(mouseX, mouseY, x, y, w, h) ? 1 : 0;
        RenderSystem.enableBlend();
        g.blit(BUTTONS, x, y, w, h, 0.0F, state * 52.0F, 280, 52, 280, 156);
        text(g, label, x + w / 2, y + (h - 8) / 2, w - 24, enabled ? GOLD : MUTED, true);
    }

    /** Светящийся узел 16x16 с центром в (cx, cy), окрашенный в color. */
    protected static void node(GuiGraphics g, int cx, int cy, int color) {
        RenderSystem.enableBlend();
        g.setColor((color >> 16 & 255) / 255.0F, (color >> 8 & 255) / 255.0F, (color & 255) / 255.0F, 1.0F);
        image(g, NODE, cx - 8, cy - 8, 16, 16);
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
