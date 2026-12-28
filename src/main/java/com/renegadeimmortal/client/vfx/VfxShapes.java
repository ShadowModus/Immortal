package com.renegadeimmortal.client.vfx;

import java.util.Random;

/**
 * Геометрия эффектов культивации без зависимостей от Minecraft: только четырёхугольники
 * с цветом в вершинах (аддитивное свечение). Начало координат — у ног культиватора.
 */
public final class VfxShapes {
    /** Приёмник вершин; каждые четыре вершины образуют четырёхугольник. */
    public interface Sink {
        void vertex(float x, float y, float z, float r, float g, float b, float a);
    }

    /** Направления «вправо» и «вверх» камеры для плоских свечений. */
    public record View(float rx, float ry, float rz, float ux, float uy, float uz, boolean insideBody) {
    }

    private static final float TAU = (float) (Math.PI * 2.0);
    private static final float CORE_Y = 0.95F;

    // Палитра: холодная лазурная Ци, фиолетовая тень, золото печатей, киноварь неудачи.
    private static final float[] CYAN = {0.30F, 0.82F, 1.00F};
    private static final float[] VIOLET = {0.55F, 0.32F, 1.00F};
    private static final float[] GOLD = {1.00F, 0.76F, 0.30F};
    private static final float[] WHITE = {0.92F, 0.97F, 1.00F};
    private static final float[] RED = {1.00F, 0.16F, 0.08F};

    private VfxShapes() {
    }

    // ------------------------------------------------------------------ сцены

    /** Успешный прорыв. t — доля от всей длительности, stage — новый уровень 1..15. */
    public static void breakthrough(Sink out, View view, float t, int stage, boolean foundation) {
        float grade = foundation ? 1.0F : Math.max(1, Math.min(15, stage)) / 15.0F;
        // Увеличенный радиус сцены: печать должна читаться вокруг всего культиватора,
        // а не выглядеть маленьким декоративным кругом под ногами.
        float size = foundation ? 6.4F : 1.8F + grade * 2.0F;
        float[] main = foundation ? VIOLET : CYAN;
        float[] accent = foundation || stage >= 11 ? GOLD : WHITE;

        float fade = smooth(0.0F, 0.08F, t) * (1.0F - smooth(0.80F, 1.0F, t));
        float gather = smooth(0.02F, 0.42F, t);
        float burst = smooth(0.43F, 0.50F, t);
        float after = smooth(0.50F, 1.0F, t);

        // 1. Формация на земле прорисовывается по кругу, затем медленно вращается.
        formation(out, size, 0.04F, smooth(0.0F, 0.34F, t), t * 1.3F, main, accent, fade,
                foundation || stage >= 6, foundation || stage >= 11);

        // 2. Ци мира стекается в даньтянь.
        if (t < 0.47F) {
            int streams = foundation ? 72 : 18 + stage * 2;
            inflow(out, streams, size * 1.35F, t / 0.45F, main, fade);
        }

        // 3. Ядро сжимается перед прорывом и вспыхивает.
        float squeeze = 1.0F - 0.55F * smooth(0.30F, 0.43F, t) + 1.4F * burst * (1.0F - after);
        float coreRadius = (0.16F + 0.14F * grade) * gather * squeeze;
        core(out, view, coreRadius, t * 14.0F, main, accent, fade);

        // 4. Спирали вокруг тела.
        int strands = foundation ? 4 : stage <= 5 ? 2 : stage <= 10 ? 3 : 4;
        float height = (foundation ? 7.5F : 3.0F + grade * 2.2F) * smooth(0.12F, 0.55F, t);
        for (int i = 0; i < strands; i++) {
            float phase = t * (foundation ? 22.0F : 17.0F) + i * TAU / strands;
            helix(out, size * 0.34F, height, phase, i % 2 == 0 ? main : accent, fade * 0.9F);
        }

        // 5. Прорыв: столп света, ударные волны и вспышка.
        if (t >= 0.43F) {
            float pillarHeight = (foundation ? 72.0F : 7.0F + grade * 15.0F) * smooth(0.43F, 0.53F, t);
            float pillarRadius = (foundation ? 1.25F : 0.30F + grade * 0.38F) * (1.0F - 0.8F * after);
            float power = fade * (1.0F - 0.65F * after) * (view.insideBody() ? 0.35F : 1.0F);
            pillar(out, pillarRadius, pillarHeight, t * 9.0F, main, power);

            int waves = foundation ? 3 : stage >= 11 ? 2 : 1;
            for (int i = 0; i < waves; i++) {
                float w = (t - 0.44F - i * 0.07F) / 0.26F;
                if (w <= 0.0F || w >= 1.0F) continue;
                float radius = 0.5F + size * 2.6F * (1.0F - (1.0F - w) * (1.0F - w));
                band(out, radius, 0.10F, 0.34F * (1.0F - w) + 0.035F, main, 1.0F - w);
                dome(out, radius * 1.05F, i % 2 == 0 ? main : accent, (1.0F - w) * 0.42F);
            }
            float flash = smooth(0.43F, 0.46F, t) * (1.0F - smooth(0.46F, 0.60F, t));
            if (flash > 0.01F && !view.insideBody()) {
                glow(out, view, 0.0F, CORE_Y, 0.0F, size * 1.25F, WHITE, flash * 0.55F);
            }
        }

        // 6. Венцы из рунных кругов над головой (высокие ступени и переход сферы).
        if ((foundation || stage >= 11) && t > 0.47F) {
            float rise = smooth(0.47F, 0.68F, t);
            int crowns = foundation ? 3 : 1;
            for (int i = 0; i < crowns; i++) {
                float y = 2.3F + i * (foundation ? 1.5F : 0.9F) * rise;
                crown(out, size * (0.55F - i * 0.11F) * rise, y, (i % 2 == 0 ? 1 : -1) * t * 6.0F,
                        accent, fade * rise);
            }
        }

        // 7. Небесная скорбь: молнии бьют по столпу только при переходе сферы.
        if (foundation && t > 0.45F && t < 0.72F) {
            int frame = (int) (t * 70.0F);
            Random random = new Random(frame * 341873128L);
            for (int i = 0; i < 3; i++) {
                float angle = random.nextFloat() * TAU;
                float reach = 1.0F + random.nextFloat() * 2.4F;
                bolt(out, random, (float) Math.cos(angle) * reach * 2.2F, 11.0F,
                        (float) Math.sin(angle) * reach * 2.2F,
                        (float) Math.cos(angle) * reach * 0.35F, 0.1F + random.nextFloat() * 2.0F,
                        (float) Math.sin(angle) * reach * 0.35F, fade);
            }
        }

        // 8. Остаточные искры Ци медленно поднимаются.
        if (t > 0.48F) {
            embers(out, view, foundation ? 70 : 12 + stage * 2, size, t - 0.48F, accent, main,
                    fade * smooth(0.48F, 0.58F, t));
        }
    }

    /** Неудача: печать трескается, Ци схлопывается и разлетается киноварными осколками. */
    public static void failure(Sink out, View view, float t) {
        float fade = smooth(0.0F, 0.06F, t) * (1.0F - smooth(0.65F, 1.0F, t));
        float collapse = smooth(0.05F, 0.40F, t);
        float flicker = 0.7F + 0.3F * (float) Math.sin(t * 90.0F);

        formation(out, 2.0F - 0.5F * collapse, 0.04F, 1.0F, -t * 2.0F, RED, RED, fade * flicker, true, false);
        core(out, view, 0.34F * (1.0F - collapse) + 0.03F, -t * 20.0F, RED, RED, fade);
        Random random = new Random(99L);
        for (int i = 0; i < 9; i++) {
            float angle = i * TAU / 9.0F + random.nextFloat() * 0.4F;
            float x = 0.0F;
            float z = 0.0F;
            int steps = (int) (7 * smooth(0.10F, 0.45F, t));
            for (int s = 0; s < steps; s++) {
                float a = angle + (random.nextFloat() - 0.5F) * 0.9F;
                float nx = x + (float) Math.cos(a) * 0.36F;
                float nz = z + (float) Math.sin(a) * 0.36F;
                beam(out, x, 0.06F, z, nx, 0.06F, nz, 0.022F * (1.0F - s / 8.0F), RED, fade);
                x = nx;
                z = nz;
            }
        }
        if (t > 0.40F) {
            float w = smooth(0.40F, 0.85F, t);
            for (int i = 0; i < 26; i++) {
                float a = random.nextFloat() * TAU;
                float up = random.nextFloat() * 1.4F - 0.3F;
                float d0 = 0.2F + w * (1.5F + random.nextFloat());
                float d1 = d0 + 0.35F * (1.0F - w);
                beam(out, (float) Math.cos(a) * d0, CORE_Y + up * d0 * 0.6F, (float) Math.sin(a) * d0,
                        (float) Math.cos(a) * d1, CORE_Y + up * d1 * 0.6F, (float) Math.sin(a) * d1,
                        0.025F, RED, (1.0F - w) * fade);
            }
        }
    }

    /** Поглощение камня: три жгута Ци от руки к даньтяню. time — секунды. */
    public static void absorption(Sink out, View view, float time, float handX, float handY, float handZ,
                                  float coreY) {
        for (int strand = 0; strand < 3; strand++) {
            float px = handX;
            float py = handY;
            float pz = handZ;
            for (int i = 1; i <= 24; i++) {
                float s = i / 24.0F;
                float envelope = (float) Math.sin(s * Math.PI);
                float a = s * 9.0F - time * 7.0F + strand * TAU / 3.0F;
                float x = handX * (1.0F - s) + (float) Math.cos(a) * 0.11F * envelope;
                float y = handY + (coreY - handY) * s + (float) Math.sin(a) * 0.11F * envelope;
                float z = handZ * (1.0F - s) + (float) Math.sin(a) * 0.11F * envelope;
                float pulse = 0.45F + 0.55F * (float) Math.pow(0.5F + 0.5F * Math.sin(s * 14.0F - time * 12.0F), 3.0D);
                beam(out, px, py, pz, x, y, z, 0.006F + 0.006F * pulse,
                        strand == 2 ? VIOLET : CYAN, pulse);
                px = x;
                py = y;
                pz = z;
            }
        }
        glow(out, view, handX, handY, handZ, 0.16F, CYAN, 0.55F);
        glow(out, view, 0.0F, coreY, 0.0F, view.insideBody() ? 0.07F : 0.2F, WHITE, 0.4F);
    }

    // ------------------------------------------------------------------ элементы

    /** Многослойная печать: круги, восемь триграмм, восьмиконечная звезда и деления. */
    private static void formation(Sink out, float radius, float y, float drawn, float spin,
                                  float[] main, float[] accent, float alpha,
                                  boolean trigrams, boolean star) {
        if (alpha <= 0.01F || drawn <= 0.0F) return;
        arc(out, radius, y, spin, drawn, 0.020F, main, alpha);
        arc(out, radius * 0.93F, y, -spin, drawn, 0.008F, main, alpha * 0.8F);
        arc(out, radius * 0.62F, y, -spin * 1.4F, drawn, 0.014F, accent, alpha * 0.85F);
        arc(out, radius * 0.24F, y, spin * 2.0F, drawn, 0.010F, main, alpha);
        for (int i = 0; i < (int) (48 * drawn); i++) {
            float a = spin + i * TAU / 48.0F;
            float inner = i % 6 == 0 ? 0.84F : 0.89F;
            beam(out, cos(a) * radius * inner, y, sin(a) * radius * inner,
                    cos(a) * radius * 0.93F, y, sin(a) * radius * 0.93F, 0.006F, main, alpha * 0.8F);
        }
        if (trigrams) {
            // Линии триграмм багуа: три черты, сплошные или разорванные.
            int[] codes = {7, 3, 5, 1, 0, 4, 2, 6};
            for (int i = 0; i < (int) (8 * drawn); i++) {
                float a = -spin * 0.6F + i * TAU / 8.0F;
                for (int line = 0; line < 3; line++) {
                    float d = radius * (0.67F + line * 0.055F);
                    float half = radius * 0.085F;
                    if ((codes[i] >> line & 1) == 1) {
                        tangent(out, a, d, -half, half, y, accent, alpha);
                    } else {
                        tangent(out, a, d, -half, -half * 0.25F, y, accent, alpha);
                        tangent(out, a, d, half * 0.25F, half, y, accent, alpha);
                    }
                }
            }
        }
        if (star) {
            for (int i = 0; i < (int) (8 * drawn); i++) {
                float a = spin * 0.8F + i * TAU / 8.0F;
                float b = a + 3.0F * TAU / 8.0F;
                beam(out, cos(a) * radius * 0.6F, y, sin(a) * radius * 0.6F,
                        cos(b) * radius * 0.6F, y, sin(b) * radius * 0.6F, 0.007F, main, alpha * 0.65F);
            }
        }
    }

    private static void tangent(Sink out, float angle, float distance, float from, float to, float y,
                                float[] color, float alpha) {
        float c = cos(angle);
        float s = sin(angle);
        beam(out, c * distance - s * from, y, s * distance + c * from,
                c * distance - s * to, y, s * distance + c * to, 0.011F, color, alpha);
    }

    /** Нити Ци, закручивающиеся снаружи к центру тела. */
    private static void inflow(Sink out, int count, float radius, float phase, float[] color, float alpha) {
        Random random = new Random(7L);
        for (int i = 0; i < count; i++) {
            float angle = random.nextFloat() * TAU;
            float startY = random.nextFloat() * 2.8F;
            float speed = 1.6F + random.nextFloat();
            float head = (random.nextFloat() + phase * speed) % 1.0F;
            float px = 0.0F;
            float py = 0.0F;
            float pz = 0.0F;
            for (int k = 0; k <= 7; k++) {
                float s = Math.max(0.0F, head - (7 - k) * 0.035F);
                float r = radius * (1.0F - s * s);
                float a = angle + s * 2.6F;
                float x = cos(a) * r;
                float y = startY + (CORE_Y - startY) * s * s;
                float z = sin(a) * r;
                if (k > 0) {
                    float tail = k / 7.0F;
                    beam(out, px, py, pz, x, y, z, 0.004F + 0.012F * tail, color, alpha * tail * (1.0F - head * 0.3F));
                }
                px = x;
                py = y;
                pz = z;
            }
        }
    }

    /** Ядро даньтяня: свечение, три гироскопических обруча и жемчужина. */
    private static void core(Sink out, View view, float radius, float spin, float[] main, float[] accent,
                             float alpha) {
        if (radius <= 0.01F || alpha <= 0.01F) return;
        float dim = view.insideBody() ? 0.3F : 1.0F;
        glow(out, view, 0.0F, CORE_Y, 0.0F, radius * 3.2F, main, alpha * 0.45F * dim);
        glow(out, view, 0.0F, CORE_Y, 0.0F, radius * 1.3F, WHITE, alpha * 0.85F * dim);
        for (int plane = 0; plane < 3; plane++) {
            float tilt = plane * 1.05F + spin * 0.11F;
            float turn = plane * 2.1F + spin * 0.23F;
            float px = 0.0F;
            float py = 0.0F;
            float pz = 0.0F;
            for (int i = 0; i <= 28; i++) {
                float a = i * TAU / 28.0F;
                float x0 = cos(a) * radius * 1.9F;
                float y0 = sin(a) * radius * 1.9F * cos(tilt);
                float z0 = sin(a) * radius * 1.9F * sin(tilt);
                float x = x0 * cos(turn) - z0 * sin(turn);
                float z = x0 * sin(turn) + z0 * cos(turn);
                float y = CORE_Y + y0;
                if (i > 0) beam(out, px, py, pz, x, y, z, 0.007F, plane == 1 ? accent : main, alpha);
                px = x;
                py = y;
                pz = z;
            }
        }
    }

    private static void helix(Sink out, float radius, float height, float phase, float[] color, float alpha) {
        if (height <= 0.05F || alpha <= 0.01F) return;
        float px = 0.0F;
        float py = 0.0F;
        float pz = 0.0F;
        for (int i = 0; i <= 64; i++) {
            float s = i / 64.0F;
            float a = phase - s * TAU * 2.0F;
            float r = radius * (1.15F - 0.45F * s);
            float x = cos(a) * r;
            float y = 0.05F + s * height;
            float z = sin(a) * r;
            if (i > 0) {
                float taper = (float) Math.sin(s * Math.PI);
                beam(out, px, py, pz, x, y, z, 0.004F + 0.026F * taper, color, alpha * (0.25F + 0.75F * taper));
            }
            px = x;
            py = y;
            pz = z;
        }
    }

    /** Столп света: два вложенных цилиндра с угасанием к небу и бегущие жилы. */
    private static void pillar(Sink out, float radius, float height, float spin, float[] color, float alpha) {
        if (alpha <= 0.01F || height <= 0.1F) return;
        cylinder(out, radius * 0.38F, height, WHITE, alpha * 0.55F);
        cylinder(out, radius, height * 0.92F, color, alpha * 0.28F);
        for (int i = 0; i < 6; i++) {
            float a = spin + i * TAU / 6.0F;
            float x = cos(a) * radius * 1.15F;
            float z = sin(a) * radius * 1.15F;
            float low = (spin * 0.9F + i * 1.7F) % 1.0F * height * 0.6F;
            beam(out, x, low, z, x, low + height * 0.18F, z, 0.012F, color, alpha * 0.8F);
        }
    }

    private static void cylinder(Sink out, float radius, float height, float[] color, float alpha) {
        for (int i = 0; i < 24; i++) {
            float a0 = i * TAU / 24.0F;
            float a1 = (i + 1) * TAU / 24.0F;
            float x0 = cos(a0) * radius;
            float z0 = sin(a0) * radius;
            float x1 = cos(a1) * radius;
            float z1 = sin(a1) * radius;
            quad(out, x0, 0.0F, z0, alpha, x1, 0.0F, z1, alpha,
                    x1, height, z1, 0.0F, x0, height, z0, 0.0F, color);
        }
    }

    /** Плоская мягкая ударная волна. */
    private static void band(Sink out, float radius, float y, float width, float[] color, float alpha) {
        for (int i = 0; i < 64; i++) {
            float a0 = i * TAU / 64.0F;
            float a1 = (i + 1) * TAU / 64.0F;
            float in = Math.max(0.0F, radius - width * 3.0F);
            quad(out, cos(a0) * in, y, sin(a0) * in, 0.0F, cos(a1) * in, y, sin(a1) * in, 0.0F,
                    cos(a1) * radius, y, sin(a1) * radius, alpha * 0.8F,
                    cos(a0) * radius, y, sin(a0) * radius, alpha * 0.8F, color);
        }
        arc(out, radius, y, 0.0F, 1.0F, width * 0.12F, WHITE, alpha);
    }

    /** Полусфера давления из меридианов. */
    private static void dome(Sink out, float radius, float[] color, float alpha) {
        for (int m = 0; m < 16; m++) {
            float a = m * TAU / 16.0F;
            float px = cos(a) * radius;
            float py = 0.05F;
            float pz = sin(a) * radius;
            for (int i = 1; i <= 8; i++) {
                float b = i / 8.0F * TAU / 4.0F;
                float x = cos(a) * cos(b) * radius;
                float y = 0.05F + sin(b) * radius;
                float z = sin(a) * cos(b) * radius;
                beam(out, px, py, pz, x, y, z, 0.008F, color, alpha * (1.0F - i / 10.0F));
                px = x;
                py = y;
                pz = z;
            }
        }
    }

    private static void crown(Sink out, float radius, float y, float spin, float[] color, float alpha) {
        if (radius <= 0.05F) return;
        arc(out, radius, y, spin, 1.0F, 0.012F, color, alpha);
        arc(out, radius * 0.78F, y, -spin, 1.0F, 0.006F, color, alpha * 0.8F);
        for (int i = 0; i < 12; i++) {
            float a = spin + i * TAU / 12.0F;
            float d = radius * 0.89F;
            tangent(out, a, d, -radius * 0.05F, radius * 0.05F, y, color, alpha);
            beam(out, cos(a) * radius, y, sin(a) * radius, cos(a) * radius * 1.12F, y + 0.12F,
                    sin(a) * radius * 1.12F, 0.008F, color, alpha);
        }
    }

    private static void bolt(Sink out, Random random, float x0, float y0, float z0,
                             float x1, float y1, float z1, float alpha) {
        float px = x0;
        float py = y0;
        float pz = z0;
        for (int i = 1; i <= 12; i++) {
            float s = i / 12.0F;
            float jitter = i == 12 ? 0.0F : 0.55F;
            float x = x0 + (x1 - x0) * s + (random.nextFloat() - 0.5F) * jitter;
            float y = y0 + (y1 - y0) * s + (random.nextFloat() - 0.5F) * jitter;
            float z = z0 + (z1 - z0) * s + (random.nextFloat() - 0.5F) * jitter;
            beam(out, px, py, pz, x, y, z, 0.022F, WHITE, alpha);
            beam(out, px, py, pz, x, y, z, 0.085F, VIOLET, alpha * 0.3F);
            px = x;
            py = y;
            pz = z;
        }
    }

    private static void embers(Sink out, View view, int count, float radius, float time, float[] first,
                               float[] second, float alpha) {
        Random random = new Random(1234L);
        for (int i = 0; i < count; i++) {
            float a = random.nextFloat() * TAU + time * 2.0F;
            float r = 0.3F + random.nextFloat() * radius * 0.9F;
            float y = (random.nextFloat() * 2.6F + time * (2.0F + random.nextFloat() * 3.0F)) % 4.0F;
            float twinkle = 0.55F + 0.45F * (float) Math.sin(time * 40.0F + i);
            glow(out, view, cos(a) * r, y, sin(a) * r, 0.035F + random.nextFloat() * 0.04F,
                    i % 3 == 0 ? second : first, alpha * twinkle * (1.0F - y / 4.5F));
        }
    }

    // ------------------------------------------------------------------ примитивы

    private static void arc(Sink out, float radius, float y, float start, float fraction, float width,
                            float[] color, float alpha) {
        int segments = Math.max(12, Math.min(96, (int) (radius * 32.0F)));
        int drawn = (int) (segments * Math.min(1.0F, fraction));
        for (int i = 0; i < drawn; i++) {
            float a0 = start + i * TAU / segments;
            float a1 = start + (i + 1) * TAU / segments;
            beam(out, cos(a0) * radius, y, sin(a0) * radius, cos(a1) * radius, y, sin(a1) * radius,
                    width, color, alpha);
        }
    }

    /** Луч: две скрещённые полосы (сердцевина) и широкая бледная третья (ореол). */
    private static void beam(Sink out, float x0, float y0, float z0, float x1, float y1, float z1,
                             float width, float[] color, float alpha) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float dz = z1 - z0;
        float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (alpha <= 0.01F || length < 1.0E-4F) return;
        dx /= length;
        dy /= length;
        dz /= length;
        // first = direction x reference, second = direction x first
        float ax = Math.abs(dy) > 0.9F ? 0.0F : -dz;
        float ay = Math.abs(dy) > 0.9F ? dz : 0.0F;
        float az = Math.abs(dy) > 0.9F ? -dy : dx;
        float n = (float) Math.sqrt(ax * ax + ay * ay + az * az);
        ax /= n;
        ay /= n;
        az /= n;
        float bx = dy * az - dz * ay;
        float by = dz * ax - dx * az;
        float bz = dx * ay - dy * ax;
        strip(out, x0, y0, z0, x1, y1, z1, ax * width, ay * width, az * width, color, alpha);
        strip(out, x0, y0, z0, x1, y1, z1, bx * width, by * width, bz * width, color, alpha);
        float wide = width * 3.5F;
        strip(out, x0, y0, z0, x1, y1, z1, ax * wide, ay * wide, az * wide, color, alpha * 0.18F);
    }

    private static void strip(Sink out, float x0, float y0, float z0, float x1, float y1, float z1,
                              float wx, float wy, float wz, float[] color, float alpha) {
        quad(out, x0 - wx, y0 - wy, z0 - wz, alpha, x1 - wx, y1 - wy, z1 - wz, alpha,
                x1 + wx, y1 + wy, z1 + wz, alpha, x0 + wx, y0 + wy, z0 + wz, alpha, color);
    }

    /** Круглое мягкое свечение, повёрнутое к камере. */
    private static void glow(Sink out, View v, float x, float y, float z, float radius, float[] color,
                             float alpha) {
        if (alpha <= 0.01F || radius <= 0.0F) return;
        int sides = radius < 0.1F ? 6 : 20;
        for (int i = 0; i < sides; i++) {
            float a0 = i * TAU / sides;
            float a1 = (i + 1) * TAU / sides;
            float x0 = x + (v.rx() * cos(a0) + v.ux() * sin(a0)) * radius;
            float y0 = y + (v.ry() * cos(a0) + v.uy() * sin(a0)) * radius;
            float z0 = z + (v.rz() * cos(a0) + v.uz() * sin(a0)) * radius;
            float x1 = x + (v.rx() * cos(a1) + v.ux() * sin(a1)) * radius;
            float y1 = y + (v.ry() * cos(a1) + v.uy() * sin(a1)) * radius;
            float z1 = z + (v.rz() * cos(a1) + v.uz() * sin(a1)) * radius;
            quad(out, x, y, z, alpha, x0, y0, z0, 0.0F, x1, y1, z1, 0.0F, x, y, z, alpha, color);
        }
    }

    /** Четырёхугольник с обеих сторон: тип отрисовки отсекает задние грани. */
    private static void quad(Sink out, float x0, float y0, float z0, float a0,
                             float x1, float y1, float z1, float a1,
                             float x2, float y2, float z2, float a2,
                             float x3, float y3, float z3, float a3, float[] c) {
        out.vertex(x0, y0, z0, c[0], c[1], c[2], a0);
        out.vertex(x1, y1, z1, c[0], c[1], c[2], a1);
        out.vertex(x2, y2, z2, c[0], c[1], c[2], a2);
        out.vertex(x3, y3, z3, c[0], c[1], c[2], a3);
        out.vertex(x3, y3, z3, c[0], c[1], c[2], a3);
        out.vertex(x2, y2, z2, c[0], c[1], c[2], a2);
        out.vertex(x1, y1, z1, c[0], c[1], c[2], a1);
        out.vertex(x0, y0, z0, c[0], c[1], c[2], a0);
    }

    private static float smooth(float from, float to, float x) {
        float s = Math.max(0.0F, Math.min(1.0F, (x - from) / (to - from)));
        return s * s * (3.0F - 2.0F * s);
    }

    private static float cos(float a) {
        return (float) Math.cos(a);
    }

    private static float sin(float a) {
        return (float) Math.sin(a);
    }
}
