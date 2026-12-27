package com.renegadeimmortal.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.renegadeimmortal.item.SpiritStoneItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Клиентский процедурный VFX: объёмные по форме энергетические кольца,
 * радиальные печати и восходящие спирали. Геометрия не создаёт сущностей
 * и потому почти не влияет на серверную нагрузку.
 */
@Mod.EventBusSubscriber(value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class CultivationVfxRenderer {
    private static final Map<Integer, Effect> ACTIVE = new ConcurrentHashMap<>();
    private static final long MICRO_DURATION_MS = 7000L;
    private static final long FOUNDATION_DURATION_MS = 9500L;
    private static final long FAILURE_DURATION_MS = 4500L;
    private static final float[][] RUNE_STROKE = {
            {-0.45F, -0.5F}, {-0.12F, 0.45F}, {0.12F, -0.08F},
            {0.42F, 0.5F}, {0.38F, -0.5F}, {-0.38F, 0.5F}
    };

    private record Effect(long startedAt, int stage, boolean foundation, boolean success) {
    }

    private CultivationVfxRenderer() {
    }

    public static void start(int entityId, int stage, boolean foundation, boolean success) {
        ACTIVE.put(entityId, new Effect(System.currentTimeMillis(),
                Math.max(1, Math.min(15, stage)), foundation, success));
    }

    @SubscribeEvent
    public static void renderWorld(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            ACTIVE.clear();
            return;
        }

        long now = System.currentTimeMillis();
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        var buffers = minecraft.renderBuffers().bufferSource();
        // Светящиеся четырёхугольники с аддитивным смешиванием. Формат вершины: только позиция и цвет.
        RenderType glow = RenderType.lightning();
        VertexConsumer consumer = buffers.getBuffer(glow);

        for (var entry : ACTIVE.entrySet()) {
            Effect effect = entry.getValue();
            long duration = !effect.success() ? FAILURE_DURATION_MS
                    : effect.foundation() ? FOUNDATION_DURATION_MS : MICRO_DURATION_MS;
            float progress = (now - effect.startedAt()) / (float) duration;
            if (progress >= 1.0F) {
                ACTIVE.remove(entry.getKey(), effect);
                continue;
            }

            Entity entity = minecraft.level.getEntity(entry.getKey());
            if (entity == null || !entity.isAlive()) continue;
            // Не тратим время на геометрию эффектов за пределами видимой игровой зоны.
            if (minecraft.player != null && entity.distanceToSqr(minecraft.player) > 48.0D * 48.0D) continue;

            double partial = event.getPartialTick();
            double x = entity.xOld + (entity.getX() - entity.xOld) * partial - camera.x;
            double y = entity.yOld + (entity.getY() - entity.yOld) * partial - camera.y;
            double z = entity.zOld + (entity.getZ() - entity.zOld) * partial - camera.z;

            pose.pushPose();
            pose.translate(x, y, z);
            Matrix4f matrix = pose.last().pose();
            if (effect.success()) drawEffect(consumer, matrix, effect, progress);
            else drawFailureEffect(consumer, matrix, effect, progress);
            pose.popPose();
        }

        // Поглощение камня рисуется на клиенте для всех видимых игроков без пакетов каждый тик.
        for (Player player : minecraft.level.players()) {
            if (!player.isAlive() || !player.isUsingItem()
                    || !(player.getUseItem().getItem() instanceof SpiritStoneItem)) continue;
            double partial = event.getPartialTick();
            double x = player.xOld + (player.getX() - player.xOld) * partial - camera.x;
            double y = player.yOld + (player.getY() - player.yOld) * partial - camera.y;
            double z = player.zOld + (player.getZ() - player.zOld) * partial - camera.z;
            pose.pushPose();
            pose.translate(x, y, z);
            drawQiAbsorption(consumer, pose.last().pose(), player, now);
            pose.popPose();
        }

        buffers.endBatch(glow);
    }

    private static void drawEffect(VertexConsumer out, Matrix4f matrix, Effect effect, float progress) {
        boolean foundation = effect.foundation();
        int stage = effect.stage();
        // Фаза 1: мягкая подготовка (0–2 с), фаза 2: раскрытие прорыва (2–5 с),
        // фаза 3: спокойное рассеивание (5–7 с; для перехода сферы шкала длиннее).
        float preparation = Math.min(1.0F, progress / 0.2857F);
        float burst = Math.max(0.0F, Math.min(1.0F, (progress - 0.2857F) / 0.4286F));
        float settling = Math.max(0.0F, Math.min(1.0F, (progress - 0.7143F) / 0.2857F));
        float phaseScale = progress < 0.2857F ? 0.42F + preparation * 0.58F
                : progress < 0.7143F ? 1.0F + burst * 0.35F : 1.35F - settling * 0.25F;
        float phaseAlpha = progress < 0.2857F ? 0.28F + preparation * 0.52F
                : progress < 0.7143F ? 0.80F + burst * 0.20F : 1.0F - settling * 0.72F;
        float fade = Math.min(1.0F, Math.min(progress * 3.5F, (1.0F - progress) * 3.5F)) * phaseAlpha;
        int alpha = Math.max(0, Math.min(230, (int) (fade * (foundation ? 220 : 105 + stage * 5))));

        // Палитра в духе «Противостояния святого»: холодная Ци,
        // глубокий сине-фиолетовый оттенок и сдержанное золото печатей.
        // Микростадии растут постепенно; переход сферы получает отдельный образ.
        float r = foundation ? 0.58F : 0.18F + stage * 0.018F;
        float g = foundation ? 0.76F : 0.48F + stage * 0.020F;
        float b = foundation ? 1.0F : 0.82F + stage * 0.010F;

        int rings = foundation ? 4 : stage <= 5 ? 1 : stage <= 10 ? 2 : 3;
        float maxRadius = (foundation ? 3.35F : 0.8F + stage * 0.105F) * phaseScale;
        float ringHeight = foundation ? 0.18F : 0.08F;

        // Кольца раскрываются от ног вверх и наружу, каждое со своим радиусом.
        for (int ring = 0; ring < rings; ring++) {
            float delay = ring * (foundation ? 0.10F : 0.13F);
            float t = Math.max(0.0F, Math.min(1.0F, (progress - delay) / (1.0F - delay)));
            float radius = 0.18F + maxRadius * t;
            float y = 0.12F + ring * ringHeight + (foundation ? t * 0.16F : 0.0F);
            int ringAlpha = (int) (alpha * (1.0F - t * 0.35F));
            drawRing(out, matrix, radius, y, 96, r, g, b, ringAlpha, progress * 0.4F + ring * 0.2F);

            if (foundation || stage >= 11) {
                drawRing(out, matrix, radius * 0.82F, y + 0.035F, 64,
                        1.0F, 0.78F, 0.38F, (int) (ringAlpha * 0.55F), -progress * 0.6F);
            }
        }

        // Двойная/многопоточная спираль вокруг тела.
        int strands = foundation ? 4 : stage <= 5 ? 1 : stage <= 10 ? 2 : 3;
        float height = (foundation ? 3.3F : 1.25F + stage * 0.105F) * phaseScale;
        float radius = (foundation ? 1.05F : 0.38F + stage * 0.035F) * phaseScale;
        for (int strand = 0; strand < strands; strand++) {
            drawSpiral(out, matrix, radius, height, 150,
                    progress * (foundation ? 5.5F : 4.0F) + strand * (float) (Math.PI * 2.0 / strands),
                    r, g, b, alpha, foundation ? 0.95F : 0.7F);
        }

        // Три близкие винтовые ленты создают ощущение объёмного потока Ци.
        int ribbonCount = foundation ? 4 : stage <= 5 ? 1 : stage <= 10 ? 2 : 3;
        for (int ribbon = 0; ribbon < ribbonCount; ribbon++) {
            float ribbonPhase = progress * (foundation ? 4.8F : 3.1F) + ribbon * 1.57F;
            float ribbonRadius = radius * (1.08F + ribbon * 0.095F);
            float ribbonHeight = height * (0.90F + ribbon * 0.045F);
            // У перехода сферы внешние ленты получают серебристо-золотой отблеск.
            float ribbonR = foundation && ribbon == 3 ? 0.92F : r;
            float ribbonG = foundation && ribbon == 3 ? 0.82F : g;
            float ribbonB = foundation && ribbon == 3 ? 0.58F : b;
            drawEnergyRibbon(out, matrix, ribbonRadius, ribbonHeight, 88,
                    ribbonPhase, ribbonR, ribbonG, ribbonB,
                    (int) (alpha * (0.62F - ribbon * 0.075F)));
        }

        // Рунические знаки проявляются на внешнем кольце на более высоких ступенях.
        if (foundation || stage >= 6) {
            int runes = foundation ? 16 : stage >= 11 ? 10 : 6;
            float runeRadius = maxRadius * 0.78F;
            for (int i = 0; i < runes; i++) {
                float angle = (float) (Math.PI * 2.0 * i / runes) + progress * 0.22F;
                float runeAlpha = alpha * (0.72F + 0.18F * (float) Math.sin(progress * 8.0F + i));
                drawRune(out, matrix, (float) Math.cos(angle) * runeRadius,
                        0.22F + (i % 3) * 0.045F, (float) Math.sin(angle) * runeRadius,
                        angle, foundation ? 0.20F : 0.12F,
                        1.0F, 0.82F, 0.48F, (int) runeAlpha);
            }
        }

        // Высокие микростадии и переход сферы получают расходящиеся лучи печати.
        if (foundation || stage >= 11) {
            int spokes = foundation ? 24 : 12;
            for (int i = 0; i < spokes; i++) {
                float angle = (float) (Math.PI * 2.0 * i / spokes) + progress * 0.35F;
                float inner = 0.35F;
                float outer = maxRadius * (0.62F + 0.12F * (float) Math.sin(progress * Math.PI));
                line(out, matrix, (float) Math.cos(angle) * inner, 0.16F,
                        (float) Math.sin(angle) * inner, (float) Math.cos(angle) * outer,
                        0.16F, (float) Math.sin(angle) * outer,
                        1.0F, 0.78F, 0.42F, (int) (alpha * 0.65F));
            }
        }

        // Даньтянь получает отдельное трёхмерное ядро: три пересекающихся
        // энергетических обруча пульсируют в центре тела, особенно заметно при прорыве.
        drawDantianCore(out, matrix, foundation ? 0.48F : 0.16F + stage * 0.012F,
                0.48F + (foundation ? 0.18F : stage * 0.008F),
                foundation ? 1.0F : 0.55F, foundation ? 0.82F : 0.94F,
                alpha, progress);
    }

    /** Неудачный прорыв: красные кольца схлопываются, а потоки Ци опускаются к земле. */
    private static void drawFailureEffect(VertexConsumer out, Matrix4f matrix, Effect effect, float progress) {
        float fade = Math.max(0.0F, 1.0F - progress);
        int alpha = (int) (205.0F * fade);
        float radius = 0.18F + 2.0F * (1.0F - progress);
        for (int ring = 0; ring < 3; ring++) {
            drawRing(out, matrix, radius * (1.0F + ring * 0.16F),
                    0.16F + ring * 0.10F, 72, 1.0F, 0.18F, 0.10F,
                    alpha / (ring + 1), progress * 0.8F + ring * 0.3F);
        }
        drawSpiral(out, matrix, 0.72F * fade + 0.05F, -0.9F, 96,
                progress * 5.0F, 1.0F, 0.24F, 0.08F, alpha, 0.8F);
        drawDantianCore(out, matrix, 0.38F * fade + 0.02F, 0.52F,
                1.0F, 0.2F, alpha, progress);
    }

    private static void drawRing(VertexConsumer out, Matrix4f matrix, float radius, float y,
                                 int segments, float r, float g, float b, int alpha, float rotation) {
        for (int i = 0; i < segments; i++) {
            float a0 = rotation + (float) (Math.PI * 2.0 * i / segments);
            float a1 = rotation + (float) (Math.PI * 2.0 * (i + 1) / segments);
            float x0 = (float) Math.cos(a0) * radius;
            float z0 = (float) Math.sin(a0) * radius;
            float x1 = (float) Math.cos(a1) * radius;
            float z1 = (float) Math.sin(a1) * radius;
            line(out, matrix, x0, y, z0, x1, y, z1, r, g, b, alpha);
        }
    }

    private static void drawSpiral(VertexConsumer out, Matrix4f matrix, float radius, float height,
                                   int segments, float phase, float r, float g, float b,
                                   int alpha, float thickness) {
        float previousX = 0.0F, previousY = 0.0F, previousZ = 0.0F;
        for (int i = 0; i <= segments; i++) {
            float t = i / (float) segments;
            float angle = phase + t * (float) (Math.PI * 4.0);
            float currentRadius = radius * (0.72F + 0.28F * t);
            float x = (float) Math.cos(angle) * currentRadius;
            float y = 0.12F + t * height;
            float z = (float) Math.sin(angle) * currentRadius;
            if (i > 0) {
                line(out, matrix, previousX, previousY, previousZ, x, y, z,
                        r, g, b, (int) (alpha * (0.55F + 0.45F * t)));
            }
            previousX = x;
            previousY = y;
            previousZ = z;
        }
    }


    /** Три пересекающихся эллипса формируют объёмное светящееся ядро даньтяня. */
    private static void drawDantianCore(VertexConsumer out, Matrix4f matrix, float radius,
                                        float y, float r, float g, int alpha, float progress) {
        float pulse = 0.88F + 0.12F * (float) Math.sin(progress * Math.PI * 10.0F);
        float size = radius * pulse;
        for (int plane = 0; plane < 3; plane++) {
            float px = 0.0F, py = 0.0F, pz = 0.0F;
            for (int i = 0; i <= 40; i++) {
                float angle = (float) (Math.PI * 2.0 * i / 40.0) + progress * 1.8F;
                float a = (float) Math.cos(angle) * size;
                float b = (float) Math.sin(angle) * size;
                float x = plane == 0 ? a : plane == 1 ? 0.0F : a;
                float yy = plane == 0 ? y + b : plane == 1 ? y + a : y + b * 0.55F;
                float z = plane == 0 ? 0.0F : plane == 1 ? b : b * 0.84F;
                if (i > 0) {
                    line(out, matrix, px, py, pz, x, yy, z, r, g, 1.0F,
                            (int) (alpha * 0.72F));
                }
                px = x; py = yy; pz = z;
            }
        }
    }

    /** Лента строится из трёх близких винтовых линий с переменной яркостью. */
    private static void drawEnergyRibbon(VertexConsumer out, Matrix4f matrix, float radius,
                                         float height, int segments, float phase,
                                         float r, float g, float b, int alpha) {
        for (int lane = -1; lane <= 1; lane++) {
            float laneOffset = lane * 0.045F;
            float px = 0.0F, py = 0.0F, pz = 0.0F;
            for (int i = 0; i <= segments; i++) {
                float t = i / (float) segments;
                float angle = phase + t * (float) (Math.PI * 4.0);
                float wave = (float) Math.sin(t * Math.PI);
                float currentRadius = radius * (0.72F + 0.28F * t) + laneOffset;
                float x = (float) Math.cos(angle) * currentRadius;
                float y = 0.14F + t * height + lane * 0.018F;
                float z = (float) Math.sin(angle) * currentRadius;
                if (i > 0) {
                    int segmentAlpha = (int) (alpha * (0.28F + 0.72F * wave));
                    line(out, matrix, px, py, pz, x, y, z,
                            Math.min(1.0F, r + 0.16F), Math.min(1.0F, g + 0.12F),
                            Math.min(1.0F, b + 0.10F), segmentAlpha);
                }
                px = x; py = y; pz = z;
            }
        }
    }

    /** Компактная угловатая печать, ориентированная по касательной к внешнему кольцу. */
    private static void drawRune(VertexConsumer out, Matrix4f matrix, float x, float y, float z,
                                 float rotation, float size, float r, float g, float b, int alpha) {
        float c = (float) Math.cos(rotation), sn = (float) Math.sin(rotation);
        for (int i = 0; i < RUNE_STROKE.length - 1; i++) {
            float ax = RUNE_STROKE[i][0] * size, ay = RUNE_STROKE[i][1] * size;
            float bx = RUNE_STROKE[i + 1][0] * size, by = RUNE_STROKE[i + 1][1] * size;
            float x0 = x + ax * c - ay * sn, z0 = z + ax * sn + ay * c;
            float x1 = x + bx * c - by * sn, z1 = z + bx * sn + by * c;
            line(out, matrix, x0, y + 0.01F, z0, x1, y + 0.01F, z1, r, g, b, alpha);
        }
        line(out, matrix, x - size * 0.32F * c, y + 0.012F, z - size * 0.32F * sn,
                x + size * 0.32F * c, y + 0.012F, z + size * 0.32F * sn,
                r, g, b, alpha);
    }

    /** Поток от руки с камнем к даньтяню, видимый всем наблюдателям. */
    private static void drawQiAbsorption(VertexConsumer out, Matrix4f matrix, Player player, long now) {
        boolean mainHand = player.getUsedItemHand() == net.minecraft.world.InteractionHand.MAIN_HAND;
        boolean rightArm = (player.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT) == mainHand;
        float side = rightArm ? 0.34F : -0.34F;
        float yaw = (float) Math.toRadians(player.getYRot());
        float forwardX = (float) -Math.sin(yaw), forwardZ = (float) Math.cos(yaw);
        Minecraft minecraft = Minecraft.getInstance();
        boolean firstPerson = player == minecraft.player && minecraft.options.getCameraType().isFirstPerson();
        float reach = firstPerson ? 0.75F : 0.34F;
        // При взгляде по +Z правая сторона игрока — это -X.
        float handX = forwardX * reach - (float) Math.cos(yaw) * side;
        float handZ = forwardZ * reach - (float) Math.sin(yaw) * side;
        float handY = player.getBbHeight() * 0.68F;
        float coreY = player.getBbHeight() * 0.52F;
        float pulse = (float) (now % 1200L) / 1200.0F;

        for (int strand = 0; strand < 3; strand++) {
            float previousX = handX, previousY = handY, previousZ = handZ;
            for (int i = 1; i <= 28; i++) {
                float t = i / 28.0F;
                float angle = t * 9.0F + pulse * (float) (Math.PI * 2.0) + strand * 2.094F;
                float envelope = (float) Math.sin(t * Math.PI);
                float x = handX * (1.0F - t) + (float) Math.cos(angle) * 0.10F * envelope;
                float y = handY + (coreY - handY) * t + (float) Math.sin(angle) * 0.10F * envelope;
                float z = handZ * (1.0F - t) + (float) Math.sin(angle) * 0.10F * envelope;
                line(out, matrix, previousX, previousY, previousZ, x, y, z,
                        0.48F, 0.88F, 1.0F, (int) (185.0F * envelope + 35.0F));
                previousX = x; previousY = y; previousZ = z;
            }
        }

        float orbit = pulse * (float) (Math.PI * 2.0);
        drawRing(out, matrix, 0.20F, coreY, 32, 0.55F, 0.92F, 1.0F, 190, orbit);
        for (int i = 0; i < 4; i++) {
            float a = orbit + i * (float) (Math.PI / 2.0);
            float x = (float) Math.cos(a) * 0.25F;
            float z = (float) Math.sin(a) * 0.25F;
            drawRune(out, matrix, x, coreY + 0.03F, z, a, 0.09F,
                    0.72F, 0.95F, 1.0F, 175);
        }
    }

    private static int channel(float value) {
        return Math.max(0, Math.min(255, Math.round(value * 255.0F)));
    }

    /** Отрезок-луч: яркая сердцевина и мягкий ореол вместо обычной линии в один пиксель. */
    private static void line(VertexConsumer out, Matrix4f matrix,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float r, float g, float b, int alpha) {
        Vector3f direction = new Vector3f(x1 - x0, y1 - y0, z1 - z0);
        if (alpha <= 0 || direction.lengthSquared() < 1.0E-8F) return;
        direction.normalize();
        Vector3f reference = Math.abs(direction.y) > 0.9F ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
        Vector3f first = new Vector3f(direction).cross(reference).normalize();
        Vector3f second = new Vector3f(direction).cross(first).normalize();
        int core = Math.min(255, alpha);
        // Две скрещённые полосы видны с любого ракурса; третья, широкая и бледная, даёт свечение.
        strip(out, matrix, x0, y0, z0, x1, y1, z1, first, 0.014F, r, g, b, core);
        strip(out, matrix, x0, y0, z0, x1, y1, z1, second, 0.014F, r, g, b, core);
        strip(out, matrix, x0, y0, z0, x1, y1, z1, first, 0.050F, r, g, b, core / 5);
    }

    private static void strip(VertexConsumer out, Matrix4f matrix,
                              float x0, float y0, float z0, float x1, float y1, float z1,
                              Vector3f side, float width, float r, float g, float b, int alpha) {
        float wx = side.x * width, wy = side.y * width, wz = side.z * width;
        // Лицевая и обратная стороны: RenderType отсекает задние грани.
        point(out, matrix, x0 - wx, y0 - wy, z0 - wz, r, g, b, alpha);
        point(out, matrix, x1 - wx, y1 - wy, z1 - wz, r, g, b, alpha);
        point(out, matrix, x1 + wx, y1 + wy, z1 + wz, r, g, b, alpha);
        point(out, matrix, x0 + wx, y0 + wy, z0 + wz, r, g, b, alpha);
        point(out, matrix, x0 + wx, y0 + wy, z0 + wz, r, g, b, alpha);
        point(out, matrix, x1 + wx, y1 + wy, z1 + wz, r, g, b, alpha);
        point(out, matrix, x1 - wx, y1 - wy, z1 - wz, r, g, b, alpha);
        point(out, matrix, x0 - wx, y0 - wy, z0 - wz, r, g, b, alpha);
    }

    private static void point(VertexConsumer out, Matrix4f matrix, float x, float y, float z,
                              float r, float g, float b, int alpha) {
        out.vertex(matrix, x, y, z).color(channel(r), channel(g), channel(b), alpha).endVertex();
    }
}
