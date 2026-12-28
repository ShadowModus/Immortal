package com.renegadeimmortal.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.renegadeimmortal.client.vfx.VfxShapes;
import com.renegadeimmortal.item.SpiritStoneItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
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
 * Клиентская отрисовка эффектов культивации. Сама геометрия находится в {@link VfxShapes};
 * здесь только время жизни, камера и передача вершин в Minecraft.
 */
@Mod.EventBusSubscriber(value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class CultivationVfxRenderer {
    private static final Map<Integer, Effect> ACTIVE = new ConcurrentHashMap<>();
    private static final long MICRO_DURATION_MS = 7000L;
    private static final long FOUNDATION_DURATION_MS = 9500L;
    private static final long FAILURE_DURATION_MS = 4500L;
    /** Доля длительности, на которой происходит сам прорыв (вспышка и столп). */
    private static final float BURST_AT = 0.44F;

    private static final class Effect {
        private final long startedAt = System.currentTimeMillis();
        private final int stage;
        private final boolean foundation;
        private final boolean success;
        private boolean thunderPlayed;

        private Effect(int stage, boolean foundation, boolean success) {
            this.stage = stage;
            this.foundation = foundation;
            this.success = success;
        }
    }

    private CultivationVfxRenderer() {
    }

    public static void start(int entityId, int stage, boolean foundation, boolean success) {
        ACTIVE.put(entityId, new Effect(Math.max(1, Math.min(15, stage)), foundation, success));
    }

    @SubscribeEvent
    public static void renderWorld(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            ACTIVE.clear();
            return;
        }

        long now = System.currentTimeMillis();
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        Vector3f left = event.getCamera().getLeftVector();
        Vector3f up = event.getCamera().getUpVector();
        var buffers = minecraft.renderBuffers().bufferSource();
        // Аддитивное свечение; формат вершины — только позиция и цвет.
        RenderType glow = RenderType.lightning();
        VertexConsumer consumer = buffers.getBuffer(glow);

        for (var entry : ACTIVE.entrySet()) {
            Effect effect = entry.getValue();
            long duration = !effect.success ? FAILURE_DURATION_MS
                    : effect.foundation ? FOUNDATION_DURATION_MS : MICRO_DURATION_MS;
            float progress = (now - effect.startedAt) / (float) duration;
            if (progress >= 1.0F) {
                ACTIVE.remove(entry.getKey(), effect);
                continue;
            }

            Entity entity = minecraft.level.getEntity(entry.getKey());
            if (entity == null || !entity.isAlive()) continue;
            // Не тратим время на геометрию эффектов за пределами видимой игровой зоны.
            if (entity.distanceToSqr(minecraft.player) > 48.0D * 48.0D) continue;

            // Гром небесной скорби совпадает со вспышкой перехода сферы.
            if (effect.success && effect.foundation && !effect.thunderPlayed && progress >= BURST_AT) {
                effect.thunderPlayed = true;
                minecraft.level.playLocalSound(entity.getX(), entity.getY(), entity.getZ(),
                        SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.7F, 1.1F, false);
            }

            VfxShapes.View view = view(minecraft, entity, left, up);
            pose.pushPose();
            translate(pose, entity, event.getPartialTick(), camera);
            VfxShapes.Sink sink = sink(consumer, pose.last().pose());
            if (effect.success) VfxShapes.breakthrough(sink, view, progress, effect.stage, effect.foundation);
            else VfxShapes.failure(sink, view, progress);
            pose.popPose();
        }

        // Поглощение камня рисуется на клиенте для всех видимых игроков без пакетов каждый тик.
        float seconds = (now % 600_000L) / 1000.0F;
        for (Player player : minecraft.level.players()) {
            if (!player.isAlive() || !player.isUsingItem()
                    || !(player.getUseItem().getItem() instanceof SpiritStoneItem)) continue;
            boolean mainHand = player.getUsedItemHand() == InteractionHand.MAIN_HAND;
            boolean rightArm = (player.getMainArm() == HumanoidArm.RIGHT) == mainHand;
            float side = rightArm ? 0.34F : -0.34F;
            float yaw = (float) Math.toRadians(player.getYRot());
            VfxShapes.View view = view(minecraft, player, left, up);
            // От первого лица поток начинается дальше от камеры, чтобы его было видно.
            float reach = view.insideBody() ? 0.75F : 0.34F;
            // При взгляде по +Z правая сторона игрока — это -X.
            float handX = (float) (-Math.sin(yaw) * reach - Math.cos(yaw) * side);
            float handZ = (float) (Math.cos(yaw) * reach - Math.sin(yaw) * side);
            pose.pushPose();
            translate(pose, player, event.getPartialTick(), camera);
            VfxShapes.absorption(sink(consumer, pose.last().pose()), view, seconds,
                    handX, player.getBbHeight() * 0.68F, handZ, player.getBbHeight() * 0.52F);
            pose.popPose();
        }

        buffers.endBatch(glow);
    }

    /** Свой эффект от первого лица приглушается, чтобы вспышка не слепила. */
    private static VfxShapes.View view(Minecraft minecraft, Entity entity, Vector3f left, Vector3f up) {
        boolean insideBody = entity == minecraft.player && minecraft.options.getCameraType().isFirstPerson();
        return new VfxShapes.View(-left.x(), -left.y(), -left.z(), up.x(), up.y(), up.z(), insideBody);
    }

    private static void translate(PoseStack pose, Entity entity, float partial, Vec3 camera) {
        pose.translate(entity.xOld + (entity.getX() - entity.xOld) * partial - camera.x,
                entity.yOld + (entity.getY() - entity.yOld) * partial - camera.y,
                entity.zOld + (entity.getZ() - entity.zOld) * partial - camera.z);
    }

    private static VfxShapes.Sink sink(VertexConsumer consumer, Matrix4f matrix) {
        return (x, y, z, r, g, b, a) -> consumer.vertex(matrix, x, y, z)
                .color(r, g, b, Math.max(0.0F, Math.min(1.0F, a))).endVertex();
    }
}
