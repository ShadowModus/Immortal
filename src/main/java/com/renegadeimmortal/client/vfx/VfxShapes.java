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

    // ------------------------------------------------------------------ Создание основы: ступени

    /** Прорыв внутри «Создания основы»: под ногами складываются ярусы фундамента — по одному на ступень. */
    public static void foundationStage(Sink out, View view, float t, int stage) {
        int tiers = Math.max(1, Math.min(3, stage));
        float fade = smooth(0.0F, 0.08F, t) * (1.0F - smooth(0.82F, 1.0F, t));
        float burst = smooth(0.42F, 0.50F, t);
        float after = smooth(0.50F, 1.0F, t);
        formation(out, 3.0F, 0.04F, smooth(0.0F, 0.30F, t), t, VIOLET, GOLD, fade, true, true);
        if (t < 0.46F) inflow(out, 30 + tiers * 8, 4.2F, t / 0.44F, VIOLET, fade);
        for (int i = 0; i < tiers; i++) {
            float rise = smooth(0.12F + i * 0.09F, 0.34F + i * 0.09F, t);
            if (rise <= 0.0F) continue;
            float radius = 2.3F - i * 0.5F;
            float y = -0.3F + rise * (0.45F + i * 0.32F);
            hexagon(out, radius, y, t * (i % 2 == 0 ? 1.6F : -1.6F), GOLD, fade * rise);
            hexagon(out, radius * 0.9F, y, t * (i % 2 == 0 ? 1.6F : -1.6F), VIOLET, fade * rise * 0.8F);
        }
        // Шесть опорных столбов вырастают из углов фундамента.
        float grow = smooth(0.30F, 0.55F, t);
        for (int i = 0; i < 6; i++) {
            float a = i * TAU / 6.0F + t * 1.6F;
            float x = cos(a) * 2.3F;
            float z = sin(a) * 2.3F;
            beam(out, x, 0.0F, z, x, grow * (1.6F + tiers * 0.7F), z, 0.045F, VIOLET, fade * 0.9F);
            glow(out, view, x, grow * (1.6F + tiers * 0.7F), z, 0.18F * grow, GOLD, fade);
        }
        core(out, view, (0.22F + 0.05F * tiers) * smooth(0.05F, 0.35F, t) * (1.0F + burst * (1.0F - after)),
                t * 14.0F, VIOLET, GOLD, fade);
        if (t > 0.42F) {
            pillar(out, (0.3F + 0.08F * tiers) * (1.0F - 0.8F * after), (10.0F + 4.0F * tiers) * burst, t * 9.0F,
                    VIOLET, fade * (1.0F - 0.6F * after) * (view.insideBody() ? 0.35F : 1.0F));
            float w = smooth(0.43F, 0.72F, t);
            band(out, 0.4F + 6.0F * w, 0.1F, 0.25F * (1.0F - w) + 0.02F, GOLD, 1.0F - w);
            dome(out, 0.4F + 4.0F * w, VIOLET, (1.0F - w) * 0.4F);
            embers(out, view, 20 + tiers * 8, 3.0F, t - 0.42F, GOLD, VIOLET, fade);
        }
    }

    // ------------------------------------------------------------------ Формирование ядра: переход

    /** Высота, на которой золотое ядро созревает над головой. */
    private static float coreHeight(float t) {
        return CORE_Y + 4.6F * smooth(0.16F, 0.38F, t) * (1.0F - smooth(0.82F, 0.95F, t));
    }

    /** Переход в «Формирование ядра»: вихрь туч, небесная скорбь, золотое ядро и два дракона. */
    public static void coreFormation(Sink out, View view, float t) {
        float fade = smooth(0.0F, 0.05F, t) * (1.0F - smooth(0.90F, 1.0F, t));
        float burst = smooth(0.62F, 0.68F, t);
        float after = smooth(0.70F, 1.0F, t);
        float dim = view.insideBody() ? 0.35F : 1.0F;
        float orbY = coreHeight(t);

        // Великая печать: три вложенные формации и внешнее кольцо из малых.
        float drawn = smooth(0.0F, 0.18F, t);
        formation(out, 11.0F, 0.05F, drawn, t * 0.9F, GOLD, VIOLET, fade, true, true);
        formation(out, 6.0F, 0.09F, smooth(0.04F, 0.22F, t), -t * 2.0F, CYAN, GOLD, fade * 0.9F, true, true);
        formation(out, 2.4F, 0.13F, smooth(0.08F, 0.24F, t), t * 4.0F, GOLD, WHITE, fade, true, false);
        for (int i = 0; i < 8; i++) {
            float a = t * 0.9F + i * TAU / 8.0F;
            float x = cos(a) * 13.5F;
            float z = sin(a) * 13.5F;
            float on = smooth(0.08F + i * 0.02F, 0.16F + i * 0.02F, t);
            arcAt(out, x, 0.06F, z, 1.4F * on, t * 6.0F, 0.035F, GOLD, fade);
            arcAt(out, x, 0.06F, z, 0.8F * on, -t * 6.0F, 0.02F, VIOLET, fade);
            beam(out, x, 0.0F, z, x, 9.0F * smooth(0.22F, 0.45F, t), z, 0.07F, GOLD, fade * 0.7F);
        }

        // Небесный вихрь: спиральные рукава туч и зрачок над культиватором.
        float sky = smooth(0.05F, 0.30F, t) * fade;
        cloudVortex(out, view, 19.0F, 17.0F, t * 7.0F, sky);

        // Ци всего неба и земли стекается к ядру.
        if (t < 0.64F) inflow(out, 130, 16.0F, t * 2.2F, GOLD, fade);
        if (t < 0.55F) inflow(out, 60, 9.0F, t * 3.1F + 0.3F, CYAN, fade);

        // Сжатие: сферические оболочки Ци схлопываются в точку ядра одна за другой.
        for (int i = 0; i < 5; i++) {
            float w = (t - 0.22F - i * 0.07F) / 0.12F;
            if (w <= 0.0F || w >= 1.0F) continue;
            sphere(out, 0.0F, orbY, 0.0F, 6.0F * (1.0F - w) + 0.4F, t * 5.0F + i, 0.022F,
                    i % 2 == 0 ? GOLD : CYAN, w * fade);
        }

        // Золотое ядро: жемчужина, девять узоров-орбит и лучи.
        float born = smooth(0.18F, 0.50F, t);
        float radius = 0.85F * born * (1.0F - 0.75F * smooth(0.82F, 0.96F, t))
                * (1.0F + 0.08F * (float) Math.sin(t * 120.0F));
        if (radius > 0.02F) {
            glow(out, view, 0.0F, orbY, 0.0F, radius * 3.6F, GOLD, fade * 0.55F * dim);
            glow(out, view, 0.0F, orbY, 0.0F, radius * 1.5F, WHITE, fade * 0.9F * dim);
            sphere(out, 0.0F, orbY, 0.0F, radius, t * 9.0F, 0.02F, GOLD, fade);
            int marks = (int) (9 * smooth(0.28F, 0.60F, t));
            for (int i = 0; i < marks; i++) {
                orbit(out, 0.0F, orbY, 0.0F, radius * (1.45F + i * 0.13F), 0.35F + i * 0.7F,
                        t * (i % 2 == 0 ? 14.0F : -11.0F) + i, 0.014F, i % 3 == 0 ? WHITE : GOLD, fade * 0.9F);
            }
        }

        // Три яруса небесных печатей между землёй и тучами.
        for (int i = 0; i < 3; i++) {
            float on = smooth(0.26F + i * 0.08F, 0.40F + i * 0.08F, t);
            if (on > 0.0F) {
                crown(out, (3.0F + i * 1.6F) * on, 7.5F + i * 2.8F, (i % 2 == 0 ? 1 : -1) * t * 5.0F,
                        i == 1 ? VIOLET : GOLD, fade * on);
            }
        }

        // Небесная скорбь: молнии из зрачка бьют в ядро, всё чаще перед прорывом.
        if (t > 0.34F && t < 0.66F) {
            Random random = new Random((int) (t * 190.0F) * 341873128L);
            int count = 1 + (int) (6 * smooth(0.34F, 0.62F, t));
            for (int i = 0; i < count; i++) {
                float a = random.nextFloat() * TAU;
                float from = 2.0F + random.nextFloat() * 9.0F;
                bolt(out, random, cos(a) * from, 17.0F, sin(a) * from, 0.0F, orbY, 0.0F, fade);
                if (i % 2 == 1) {
                    float g = 3.0F + random.nextFloat() * 9.0F;
                    bolt(out, random, cos(a + 2.0F) * from, 17.0F, sin(a + 2.0F) * from,
                            cos(a + 2.0F) * g, 0.1F, sin(a + 2.0F) * g, fade * 0.9F);
                }
            }
        }

        // Прорыв: столп до небес, ударные волны, купол и лотос.
        if (t >= 0.62F) {
            pillar(out, 1.9F * (1.0F - 0.75F * after), 80.0F * burst, t * 14.0F, GOLD,
                    fade * (1.0F - 0.55F * after) * dim);
            for (int i = 0; i < 4; i++) {
                float w = (t - 0.625F - i * 0.04F) / 0.22F;
                if (w <= 0.0F || w >= 1.0F) continue;
                float r = 0.5F + 30.0F * (1.0F - (1.0F - w) * (1.0F - w));
                band(out, r, 0.2F + i * 0.05F, 0.6F * (1.0F - w) + 0.05F, i % 2 == 0 ? GOLD : CYAN, 1.0F - w);
                if (i < 2) dome(out, r * 0.6F, i == 0 ? GOLD : VIOLET, (1.0F - w) * 0.45F);
            }
            float flash = smooth(0.62F, 0.645F, t) * (1.0F - smooth(0.645F, 0.76F, t));
            if (flash > 0.01F && !view.insideBody()) {
                glow(out, view, 0.0F, orbY, 0.0F, 9.0F, WHITE, flash * 0.65F);
            }
            lotus(out, 5.2F, smooth(0.64F, 0.80F, t), t * 1.2F, fade);
            // Два золотых дракона взвиваются вокруг столпа.
            float climb = (t - 0.64F) / 0.30F;
            dragon(out, view, climb, 0.0F, 6.5F, fade);
            dragon(out, view, climb, TAU / 2.0F, 6.5F, fade);
            embers(out, view, 160, 9.0F, t - 0.62F, GOLD, WHITE, fade);
        }
    }

    /** Ступень внутри «Формирования ядра»: золотое ядро всплывает из даньтяня и получает новые узоры. */
    public static void coreStage(Sink out, View view, float t, int stage) {
        int grade = Math.max(1, Math.min(3, stage));
        float fade = smooth(0.0F, 0.08F, t) * (1.0F - smooth(0.82F, 1.0F, t));
        float lift = smooth(0.12F, 0.40F, t) * (1.0F - smooth(0.78F, 0.95F, t));
        float y = CORE_Y + 2.2F * lift;
        float radius = (0.28F + 0.07F * grade) * smooth(0.05F, 0.35F, t);
        formation(out, 4.0F, 0.04F, smooth(0.0F, 0.30F, t), t, GOLD, VIOLET, fade, true, true);
        if (t < 0.48F) inflow(out, 50 + grade * 10, 6.0F, t / 0.46F, GOLD, fade);
        glow(out, view, 0.0F, y, 0.0F, radius * 3.5F, GOLD, fade * 0.6F * (view.insideBody() ? 0.3F : 1.0F));
        sphere(out, 0.0F, y, 0.0F, radius, t * 9.0F, 0.012F, GOLD, fade);
        for (int i = 0; i < grade * 3; i++) {
            float on = smooth(0.22F + i * 0.025F, 0.34F + i * 0.025F, t);
            if (on > 0.0F) {
                orbit(out, 0.0F, y, 0.0F, radius * (1.5F + i * 0.2F) * on, 0.4F + i * 0.7F,
                        t * (i % 2 == 0 ? 14.0F : -11.0F) + i, 0.01F, i % 3 == 0 ? WHITE : GOLD, fade);
            }
        }
        if (t > 0.46F) {
            float w = smooth(0.46F, 0.76F, t);
            pillar(out, 0.4F * (1.0F - w * 0.8F), 22.0F * smooth(0.46F, 0.54F, t), t * 9.0F, GOLD,
                    fade * (1.0F - 0.6F * w) * (view.insideBody() ? 0.35F : 1.0F));
            band(out, 0.4F + 8.0F * w, 0.1F, 0.3F * (1.0F - w) + 0.02F, GOLD, 1.0F - w);
            dome(out, 0.4F + 5.0F * w, GOLD, (1.0F - w) * 0.4F);
            lotus(out, 2.2F + 0.4F * grade, w, t, fade);
            embers(out, view, 30 + grade * 10, 4.0F, t - 0.46F, GOLD, WHITE, fade);
        }
    }

    // ------------------------------------------------------------------ постижения

    /**
     * Аура практики, пока идёт медитация над принципом. kind: 0 — устойчивость основы,
     * 1..3 — этапы сжатия Ци. time — секунды, progress — доля выполненной практики.
     */
    public static void insightPractice(Sink out, View view, float time, int kind, float progress, float alpha) {
        float[] main = kind == 0 ? VIOLET : kind == 1 ? CYAN : GOLD;
        // Кольцо прогресса с рунами: заполняется вместе с практикой.
        arc(out, 1.5F, 0.05F, -TAU / 4.0F, 1.0F, 0.005F, main, alpha * 0.3F);
        arc(out, 1.5F, 0.05F, -TAU / 4.0F, progress, 0.028F, GOLD, alpha);
        for (int i = 0; i < 8; i++) {
            float a = time * 0.5F + i * TAU / 8.0F;
            float y = 1.25F + 0.18F * (float) Math.sin(time * 1.7F + i);
            glyph(out, cos(a) * 1.35F, y, sin(a) * 1.35F, a, 0.17F, i, main,
                    alpha * (i / 8.0F < progress ? 1.0F : 0.35F));
        }
        if (kind == 0) {
            // Ровный поток: два кольца ходят по телу вверх и вниз навстречу друг другу.
            float swing = (float) Math.sin(time * 1.4F);
            arc(out, 0.75F, CORE_Y + swing * 0.75F, time, 1.0F, 0.01F, CYAN, alpha * 0.85F);
            arc(out, 0.75F, CORE_Y - swing * 0.75F, -time, 1.0F, 0.01F, VIOLET, alpha * 0.85F);
            hexagon(out, 1.1F, 0.08F, time * 0.3F, VIOLET, alpha * 0.7F);
        } else if (kind == 1) {
            // Выравнивание потока: три плавные струи.
            for (int i = 0; i < 3; i++) {
                helix(out, 0.65F, 2.1F, time * 2.0F + i * TAU / 3.0F, CYAN, alpha * 0.7F);
            }
        } else {
            // Уплотнение и удержание: оболочки сходятся к ядру, на третьем этапе — плотнее и чаще.
            for (int i = 0; i < kind; i++) {
                float w = (time * (kind == 2 ? 0.45F : 0.8F) + i / (float) kind) % 1.0F;
                sphere(out, 0.0F, CORE_Y, 0.0F, 1.4F * (1.0F - w) + 0.25F, time + i, 0.006F, GOLD, alpha * w * 0.8F);
            }
            if (kind == 3) {
                for (int i = 0; i < 3; i++) {
                    orbit(out, 0.0F, CORE_Y, 0.0F, 0.45F + i * 0.1F, 0.5F + i, time * 4.0F, 0.01F, GOLD, alpha);
                }
                glow(out, view, 0.0F, CORE_Y, 0.0F, 0.55F, GOLD, alpha * (view.insideBody() ? 0.15F : 0.55F));
            }
        }
    }

    /** Практика завершена: лотос раскрывается под культиватором и ждёт подтверждения. */
    public static void insightReady(Sink out, View view, float t) {
        float fade = smooth(0.0F, 0.1F, t) * (1.0F - smooth(0.7F, 1.0F, t));
        lotus(out, 1.9F, smooth(0.0F, 0.45F, t), t * 1.5F, fade);
        band(out, 0.3F + 3.0F * t, 0.12F, 0.12F * (1.0F - t), GOLD, (1.0F - t) * fade);
        for (int i = 0; i < 3; i++) {
            float w = (t * 1.6F + i / 3.0F) % 1.0F;
            arc(out, 0.6F, 0.1F + w * 2.4F, t * 4.0F, 1.0F, 0.01F, GOLD, fade * (1.0F - w));
        }
        embers(out, view, 24, 1.6F, t * 0.7F, GOLD, WHITE, fade);
    }

    /** Постижение подтверждено: небесная печать нисходит в темя, за спиной вспыхивает нимб. */
    public static void insightConfirm(Sink out, View view, float t) {
        float fade = smooth(0.0F, 0.08F, t) * (1.0F - smooth(0.75F, 1.0F, t));
        float fall = smooth(0.05F, 0.48F, t);
        float y = 8.0F - 5.9F * fall;
        float open = smooth(0.48F, 0.64F, t);
        if (t < 0.62F) {
            float left = 1.0F - smooth(0.50F, 0.62F, t);
            crown(out, 1.6F - 1.1F * fall, y, t * 9.0F, GOLD, fade * left);
            pillar(out, 0.22F, y, t * 9.0F, GOLD, fade * left * 0.6F * (view.insideBody() ? 0.3F : 1.0F));
        }
        if (open > 0.0F) {
            float dim = view.insideBody() ? 0.2F : 1.0F;
            glow(out, view, 0.0F, 1.85F, 0.0F, 1.7F * open, GOLD, fade * 0.5F * dim);
            // Нимб повёрнут к зрителю.
            facingRing(out, view, 0.0F, 1.85F, 0.0F, 0.85F * open, 0.016F, GOLD, fade);
            facingRing(out, view, 0.0F, 1.85F, 0.0F, 1.05F * open, 0.008F, WHITE, fade * 0.8F);
            for (int i = 0; i < 16; i++) {
                float a = i * TAU / 16.0F + t * 1.5F;
                float from = 1.1F * open;
                float to = from + (i % 2 == 0 ? 0.9F : 0.45F) * open;
                beam(out, view.rx() * cos(a) * from + view.ux() * sin(a) * from,
                        1.85F + view.ry() * cos(a) * from + view.uy() * sin(a) * from,
                        view.rz() * cos(a) * from + view.uz() * sin(a) * from,
                        view.rx() * cos(a) * to + view.ux() * sin(a) * to,
                        1.85F + view.ry() * cos(a) * to + view.uy() * sin(a) * to,
                        view.rz() * cos(a) * to + view.uz() * sin(a) * to, 0.012F, GOLD, fade);
            }
            float w = smooth(0.48F, 0.85F, t);
            band(out, 0.3F + 4.0F * w, 0.1F, 0.16F * (1.0F - w) + 0.01F, GOLD, (1.0F - w) * fade);
            embers(out, view, 30, 2.0F, t - 0.48F, GOLD, WHITE, fade);
        }
    }

    // ------------------------------------------------------------------ крупные элементы

    private static void hexagon(Sink out, float radius, float y, float spin, float[] color, float alpha) {
        for (int i = 0; i < 6; i++) {
            float a = spin + i * TAU / 6.0F;
            float b = spin + (i + 1) * TAU / 6.0F;
            beam(out, cos(a) * radius, y, sin(a) * radius, cos(b) * radius, y, sin(b) * radius,
                    0.035F, color, alpha);
            quad(out, cos(a) * radius, y, sin(a) * radius, alpha * 0.22F, cos(b) * radius, y, sin(b) * radius,
                    alpha * 0.22F, 0.0F, y, 0.0F, 0.0F, 0.0F, y, 0.0F, 0.0F, color);
        }
    }

    private static void arcAt(Sink out, float x, float y, float z, float radius, float spin, float width,
                              float[] color, float alpha) {
        if (radius <= 0.05F) return;
        for (int i = 0; i < 24; i++) {
            float a = spin + i * TAU / 24.0F;
            float b = spin + (i + 1) * TAU / 24.0F;
            beam(out, x + cos(a) * radius, y, z + sin(a) * radius,
                    x + cos(b) * radius, y, z + sin(b) * radius, width, color, alpha);
        }
        for (int i = 0; i < 3; i++) {
            float a = -spin + i * TAU / 3.0F;
            float b = a + TAU / 3.0F;
            beam(out, x + cos(a) * radius, y, z + sin(a) * radius,
                    x + cos(b) * radius, y, z + sin(b) * radius, width * 0.6F, color, alpha);
        }
    }

    /** Наклонённая орбита вокруг точки. */
    private static void orbit(Sink out, float cx, float cy, float cz, float radius, float tilt, float turn,
                              float width, float[] color, float alpha) {
        float px = 0.0F;
        float py = 0.0F;
        float pz = 0.0F;
        for (int i = 0; i <= 32; i++) {
            float a = i * TAU / 32.0F;
            float x0 = cos(a) * radius;
            float y0 = sin(a) * radius * cos(tilt);
            float z0 = sin(a) * radius * sin(tilt);
            float spin = turn * 0.2F + tilt;
            float x = cx + x0 * cos(spin) - z0 * sin(spin);
            float z = cz + x0 * sin(spin) + z0 * cos(spin);
            float y = cy + y0;
            if (i > 0) beam(out, px, py, pz, x, y, z, width, color, alpha);
            px = x;
            py = y;
            pz = z;
        }
    }

    private static void sphere(Sink out, float cx, float cy, float cz, float radius, float spin, float width,
                               float[] color, float alpha) {
        if (alpha <= 0.01F) return;
        for (int i = 0; i < 4; i++) {
            orbit(out, cx, cy, cz, radius, TAU / 4.0F, spin + i * 4.0F, width, color, alpha);
        }
        orbit(out, cx, cy, cz, radius, 0.0F, spin, width, color, alpha);
    }

    private static void facingRing(Sink out, View v, float x, float y, float z, float radius, float width,
                                   float[] color, float alpha) {
        for (int i = 0; i < 40; i++) {
            float a = i * TAU / 40.0F;
            float b = (i + 1) * TAU / 40.0F;
            beam(out, x + (v.rx() * cos(a) + v.ux() * sin(a)) * radius,
                    y + (v.ry() * cos(a) + v.uy() * sin(a)) * radius,
                    z + (v.rz() * cos(a) + v.uz() * sin(a)) * radius,
                    x + (v.rx() * cos(b) + v.ux() * sin(b)) * radius,
                    y + (v.ry() * cos(b) + v.uy() * sin(b)) * radius,
                    z + (v.rz() * cos(b) + v.uz() * sin(b)) * radius, width, color, alpha);
        }
    }

    /** Условный знак-печать из нескольких черт (не настоящий иероглиф). */
    private static void glyph(Sink out, float x, float y, float z, float angle, float size, int seed,
                              float[] color, float alpha) {
        Random random = new Random(seed * 7919L + 17L);
        float tx = -sin(angle);
        float tz = cos(angle);
        for (int i = 0; i < 3; i++) {
            float h = y + (i - 1) * size * 0.75F;
            float a = -size * (0.4F + random.nextFloat() * 0.6F);
            float b = size * (0.4F + random.nextFloat() * 0.6F);
            beam(out, x + tx * a, h, z + tz * a, x + tx * b, h, z + tz * b, 0.008F, color, alpha);
        }
        float shift = (random.nextFloat() - 0.5F) * size;
        beam(out, x + tx * shift, y - size, z + tz * shift, x + tx * shift, y + size, z + tz * shift,
                0.008F, color, alpha);
    }

    /** Лотос из двух венцов лепестков. */
    private static void lotus(Sink out, float radius, float open, float spin, float alpha) {
        if (open <= 0.0F || alpha <= 0.01F) return;
        for (int layer = 0; layer < 2; layer++) {
            int petals = 12;
            float length = radius * (layer == 0 ? 1.0F : 0.68F);
            float lift = (layer == 0 ? 0.35F : 0.7F) * length;
            for (int i = 0; i < petals; i++) {
                float a = spin * (layer == 0 ? 1 : -1) + (i + layer * 0.5F) * TAU / petals;
                for (int side = -1; side <= 1; side += 2) {
                    float px = 0.0F;
                    float py = 0.1F;
                    float pz = 0.0F;
                    for (int k = 0; k <= 8; k++) {
                        float s = k / 8.0F;
                        float d = (0.25F + 0.75F * s) * length * open;
                        float w = a + side * 0.24F * (float) Math.sin(s * Math.PI);
                        float x = cos(w) * d;
                        float y = 0.1F + s * s * lift * open;
                        float z = sin(w) * d;
                        if (k > 0) {
                            beam(out, px, py, pz, x, y, z, 0.022F, layer == 0 ? GOLD : WHITE, alpha * 0.85F);
                        }
                        px = x;
                        py = y;
                        pz = z;
                    }
                }
            }
        }
    }

    /** Вихрь туч: спиральные рукава из мягких клубов и светлый зрачок. */
    private static void cloudVortex(Sink out, View view, float height, float radius, float spin, float alpha) {
        if (alpha <= 0.01F) return;
        Random random = new Random(4242L);
        for (int i = 0; i < 190; i++) {
            float s = i / 190.0F;
            float a = (i % 5) * TAU / 5.0F + s * 7.0F - spin;
            float r = 2.0F + (radius - 2.0F) * s + random.nextFloat() * 1.6F;
            float y = height + random.nextFloat() * 1.2F + s * 1.5F;
            glow(out, view, cos(a) * r, y, sin(a) * r, 1.1F + s * 1.6F,
                    i % 4 == 0 ? GOLD : VIOLET, alpha * (0.20F - 0.08F * s));
        }
        for (int i = 0; i < 5; i++) {
            float px = 0.0F;
            float py = 0.0F;
            float pz = 0.0F;
            for (int k = 0; k <= 28; k++) {
                float s = k / 28.0F;
                float a = i * TAU / 5.0F + s * 7.0F - spin;
                float r = 2.0F + (radius - 2.0F) * s;
                float x = cos(a) * r;
                float y = height + s * 1.5F;
                float z = sin(a) * r;
                if (k > 0) {
                    beam(out, px, py, pz, x, y, z, 0.22F * (1.0F - s) + 0.03F, VIOLET, alpha * (1.0F - s));
                    beam(out, px, py, pz, x, y, z, 0.05F * (1.0F - s), WHITE, alpha * (1.0F - s));
                }
                px = x;
                py = y;
                pz = z;
            }
        }
        arc(out, 2.0F, height, spin, 1.0F, 0.07F, WHITE, alpha);
    }

    /** Дракон из Ци: извивающееся тело с гребнем, голова с рогами и усами. climb — 0..1 вверх по спирали. */
    private static void dragon(Sink out, View view, float climb, float phase, float radius, float alpha) {
        if (climb <= 0.0F || climb >= 1.3F) return;
        float fade = alpha * (1.0F - smooth(1.0F, 1.3F, climb));
        float[] head = dragonPoint(climb, phase, radius);
        float[] previous = head;
        for (int i = 1; i <= 56; i++) {
            float back = climb - i * 0.0085F;
            if (back < 0.0F) break;
            float[] p = dragonPoint(back, phase, radius);
            float taper = 1.0F - i / 60.0F;
            beam(out, previous[0], previous[1], previous[2], p[0], p[1], p[2], 0.46F * taper, GOLD, fade);
            beam(out, previous[0], previous[1], previous[2], p[0], p[1], p[2], 0.14F * taper, WHITE, fade);
            if (i % 3 == 0) {
                beam(out, p[0], p[1], p[2], p[0] * 1.16F, p[1] + 1.2F * taper, p[2] * 1.16F,
                        0.09F * taper, GOLD, fade);
            }
            previous = p;
        }
        float[] neck = dragonPoint(Math.max(0.0F, climb - 0.02F), phase, radius);
        float dx = head[0] - neck[0];
        float dy = head[1] - neck[1];
        float dz = head[2] - neck[2];
        float n = (float) Math.sqrt(dx * dx + dy * dy + dz * dz) + 1.0E-4F;
        dx /= n;
        dy /= n;
        dz /= n;
        float sx = -dz;
        float sz = dx;
        glow(out, view, head[0], head[1], head[2], 2.0F, GOLD, fade * 0.8F);
        for (int side = -1; side <= 1; side += 2) {
            beam(out, head[0] + dx * 2.0F, head[1] + dy * 2.0F, head[2] + dz * 2.0F,
                    head[0] + sx * 0.8F * side, head[1] + 0.35F, head[2] + sz * 0.8F * side, 0.2F, GOLD, fade);
            beam(out, head[0], head[1] + 0.45F, head[2], head[0] - dx * 2.2F + sx * 1.3F * side, head[1] + 2.1F,
                    head[2] - dz * 2.2F + sz * 1.3F * side, 0.14F, WHITE, fade);
            beam(out, head[0] + dx * 1.8F, head[1], head[2] + dz * 1.8F,
                    head[0] - dx * 0.9F + sx * 3.0F * side, head[1] - 0.8F,
                    head[2] - dz * 0.9F + sz * 3.0F * side, 0.06F, GOLD, fade);
        }
    }

    private static float[] dragonPoint(float climb, float phase, float radius) {
        float a = phase + climb * 11.0F;
        float r = radius + 0.45F * (float) Math.sin(climb * 26.0F);
        return new float[]{cos(a) * r, 0.6F + climb * 13.0F + 0.35F * (float) Math.sin(climb * 34.0F), sin(a) * r};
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
