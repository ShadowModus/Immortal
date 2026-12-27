package com.renegadeimmortal.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** Shared renderer for the licensed Xianxia UI kit atlas. */
public final class XianxiaGui {
    public static final ResourceLocation ATLAS =
            new ResourceLocation("renegadeimmortal", "textures/gui/xianxia_atlas.png");
    private static final int TEX_W = 2048;
    private static final int TEX_H = 1024;

    private XianxiaGui() {}

    public static void drawWindow(GuiGraphics g, int x, int y, int width, int height) {
        nineSlice(g, 0, 0, 1024, 640, x, y, width, height, 96, 88, 96, 88);
    }

    public static void drawTitle(GuiGraphics g, int x, int y, int width, int height) {
        nineSlice(g, 1024, 0, 768, 144, x, y, width, height, 180, 32, 180, 32);
    }

    public static void drawButton(GuiGraphics g, int x, int y, int width, int height,
                                  boolean hovered, boolean nephrite) {
        int sx = 1024;
        int sy = nephrite ? 480 : hovered ? 320 : 160;
        nineSlice(g, sx, sy, 512, 160, x, y, width, height, 112, 48, 112, 48);
    }

    public static void drawCultivator(GuiGraphics g, int x, int y, int width, int height) {
        blit(g, x, y, width, height, 1536, 160, 360, 394);
    }

    private static void nineSlice(GuiGraphics g, int sx, int sy, int sw, int sh,
                                  int x, int y, int width, int height,
                                  int sl, int st, int sr, int sb) {
        int dl = Math.min(sl / 2, Math.max(1, width / 3));
        int dr = Math.min(sr / 2, Math.max(1, width / 3));
        int dt = Math.min(st / 2, Math.max(1, height / 3));
        int db = Math.min(sb / 2, Math.max(1, height / 3));
        int cw = width - dl - dr;
        int ch = height - dt - db;
        int csw = sw - sl - sr;
        int csh = sh - st - sb;

        blit(g, x, y, dl, dt, sx, sy, sl, st);
        blit(g, x + dl, y, cw, dt, sx + sl, sy, csw, st);
        blit(g, x + dl + cw, y, dr, dt, sx + sw - sr, sy, sr, st);

        blit(g, x, y + dt, dl, ch, sx, sy + st, sl, csh);
        blit(g, x + dl, y + dt, cw, ch, sx + sl, sy + st, csw, csh);
        blit(g, x + dl + cw, y + dt, dr, ch, sx + sw - sr, sy + st, sr, csh);

        blit(g, x, y + dt + ch, dl, db, sx, sy + sh - sb, sl, sb);
        blit(g, x + dl, y + dt + ch, cw, db, sx + sl, sy + sh - sb, csw, sb);
        blit(g, x + dl + cw, y + dt + ch, dr, db, sx + sw - sr, sy + sh - sb, sr, sb);
    }

    private static void blit(GuiGraphics g, int x, int y, int width, int height,
                             int u, int v, int sourceWidth, int sourceHeight) {
        if (width <= 0 || height <= 0 || sourceWidth <= 0 || sourceHeight <= 0) return;
        g.blit(ATLAS, x, y, width, height, u, v, sourceWidth, sourceHeight, TEX_W, TEX_H);
    }
}
