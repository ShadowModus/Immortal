package com.renegadeimmortal.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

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
    private static final long MICRO_DURATION_MS = 2100L;
    private static final long FOUNDATION_DURATION_MS = 3400L;

    private record Effect(long startedAt, int stage, boolean foundation) {
    }

    private CultivationVfxRenderer() {
    }

    public static void start(int entityId, int stage, boolean foundation) {
        ACTIVE.put(entityId, new Effect(System.currentTimeMillis(),
                Math.max(1, Math.min(15, stage)), foundation));
    }

    @SubscribeEvent
    public static void renderWorld(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || ACTIVE.isEmpty()) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            ACTIVE.clear();
            return;
        }

        long now = System.currentTimeMillis();
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        var buffers = minecraft.renderBuffers().bufferSource();
        RenderType lines = RenderType.lines();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        VertexConsumer consumer = buffers.getBuffer(lines);

        for (var entry : ACTIVE.entrySet()) {
            Effect effect = entry.getValue();
            long duration = effect.foundation() ? FOUNDATION_DURATION_MS : MICRO_DURATION_MS;
            float progress = (now - effect.startedAt()) / (float) duration;
            if (progress >= 1.0F) {
                ACTIVE.remove(entry.getKey(), effect);
                continue;
            }

            Entity entity = minecraft.level.getEntity(entry.getKey());
            if (entity == null || !entity.isAlive()) continue;

            double partial = event.getPartialTick();
            double x = entity.xOld + (entity.getX() - entity.xOld) * partial - camera.x;
            double y = entity.yOld + (entity.getY() - entity.yOld) * partial - camera.y;
            double z = entity.zOld + (entity.getZ() - entity.zOld) * partial - camera.z;

            pose.pushPose();
            pose.translate(x, y, z);
            Matrix4f matrix = pose.last().pose();
            drawEffect(consumer, matrix, effect, progress);
            pose.popPose();
        }

        buffers.endBatch(lines);
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private static void drawEffect(VertexConsumer out, Matrix4f matrix, Effect effect, float progress) {
        boolean foundation = effect.foundation();
        int stage = effect.stage();
        float strength = foundation ? 1.0F : 0.25F + stage / 20.0F;
        float fade = Math.min(1.0F, Math.min(progress * 5.0F, (1.0F - progress) * 2.2F));
        int alpha = Math.max(0, Math.min(230, (int) (fade * (foundation ? 220 : 105 + stage * 5))));

        float r = foundation ? 0.25F : 0.25F + stage * 0.025F;
        float g = foundation ? 0.88F : 0.68F + stage * 0.012F;
        float b = foundation ? 1.0F : 0.98F - stage * 0.025F;

        int rings = foundation ? 4 : stage <= 5 ? 1 : stage <= 10 ? 2 : 3;
        float maxRadius = foundation ? 3.35F : 0.8F + stage * 0.105F;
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
        float height = foundation ? 3.3F : 1.25F + stage * 0.105F;
        float radius = foundation ? 1.05F : 0.38F + stage * 0.035F;
        for (int strand = 0; strand < strands; strand++) {
            drawSpiral(out, matrix, radius, height, 150,
                    progress * (foundation ? 5.5F : 4.0F) + strand * (float) (Math.PI * 2.0 / strands),
                    r, g, b, alpha, foundation ? 0.95F : 0.7F);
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

    private static int channel(float value) {
        return Math.max(0, Math.min(255, Math.round(value * 255.0F)));
    }

    private static void line(VertexConsumer out, Matrix4f matrix,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float r, float g, float b, int alpha) {
        out.vertex(matrix, x0, y0, z0).color(channel(r), channel(g), channel(b), alpha).endVertex();
        out.vertex(matrix, x1, y1, z1).color(channel(r), channel(g), channel(b), alpha).endVertex();
    }
}
