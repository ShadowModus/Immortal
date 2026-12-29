package com.renegadeimmortal.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.renegadeimmortal.client.vfx.VfxShapes;
import com.renegadeimmortal.item.SpiritStoneItem;
import com.renegadeimmortal.network.InsightVfxPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.sounds.SoundEvent;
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
    private static final long CORE_DURATION_MS = 18000L;
    private static final long FAILURE_DURATION_MS = 4500L;
    private static final long READY_DURATION_MS = 4000L;
    private static final long CONFIRM_DURATION_MS = 5000L;
    /** Практика присылает пакет раз в секунду; без него аура гаснет. */
    private static final long AURA_TIMEOUT_MS = 1800L;
    private static final Map<Integer, Aura> AURAS = new ConcurrentHashMap<>();
    private static final Map<Integer, Moment> MOMENTS = new ConcurrentHashMap<>();
    /** Доля длительности, на которой происходит сам прорыв (вспышка и столп). */
    private static final float BURST_AT = 0.44F;

    private static final class Effect {
        private final long startedAt = System.currentTimeMillis();
        private final int realm;
        private final int stage;
        private final boolean transition;
        private final boolean success;
        /** Сколько звуковых сигналов уже прозвучало. */
        private int cues;

        private Effect(int realm, int stage, boolean transition, boolean success) {
            this.realm = realm;
            this.stage = stage;
            this.transition = transition;
            this.success = success;
        }

        private boolean coreTransition() {
            return success && transition && realm >= 2;
        }

        private long duration() {
            if (!success) return FAILURE_DURATION_MS;
            if (coreTransition()) return CORE_DURATION_MS;
            return transition ? FOUNDATION_DURATION_MS : MICRO_DURATION_MS;
        }
    }

    private record Aura(long since, long updatedAt, int kind, float progress) {
    }

    private record Moment(long startedAt, boolean confirmed) {
    }

    private CultivationVfxRenderer() {
    }

    public static void start(int entityId, int realm, int stage, boolean transition, boolean success) {
        AURAS.remove(entityId);
        ACTIVE.put(entityId, new Effect(realm, Math.max(1, Math.min(15, stage)), transition, success));
    }

    public static void insight(InsightVfxPacket packet) {
        long now = System.currentTimeMillis();
        int id = packet.entityId();
        if (packet.event() == InsightVfxPacket.Event.PRACTICE) {
            Aura old = AURAS.get(id);
            long since = old == null || now - old.updatedAt() > AURA_TIMEOUT_MS ? now : old.since();
            AURAS.put(id, new Aura(since, now, packet.kind(), packet.progress()));
            return;
        }
        AURAS.remove(id);
        MOMENTS.put(id, new Moment(now, packet.event() == InsightVfxPacket.Event.CONFIRMED));
    }

    @SubscribeEvent
    public static void renderWorld(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            ACTIVE.clear();
            AURAS.clear();
            MOMENTS.clear();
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
            long duration = effect.duration();
            float progress = (now - effect.startedAt) / (float) duration;
            if (progress >= 1.0F) {
                ACTIVE.remove(entry.getKey(), effect);
                continue;
            }

            Entity entity = minecraft.level.getEntity(entry.getKey());
            if (entity == null || !entity.isAlive()) continue;
            // Не тратим время на геометрию эффектов за пределами видимой игровой зоны.
            double range = effect.coreTransition() ? 160.0D : 48.0D;
            if (entity.distanceToSqr(minecraft.player) > range * range) continue;

            playCues(minecraft, entity, effect, progress);

            VfxShapes.View view = view(minecraft, entity, left, up);
            pose.pushPose();
            translate(pose, entity, event.getPartialTick(), camera);
            VfxShapes.Sink sink = sink(consumer, pose.last().pose());
            if (!effect.success) VfxShapes.failure(sink, view, progress);
            else if (effect.coreTransition()) VfxShapes.coreFormation(sink, view, progress);
            else if (effect.realm >= 2) VfxShapes.coreStage(sink, view, progress, effect.stage);
            else if (effect.realm == 1 && !effect.transition) {
                VfxShapes.foundationStage(sink, view, progress, effect.stage);
            } else VfxShapes.breakthrough(sink, view, progress, effect.stage, effect.transition);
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

        drawInsights(minecraft, event, camera, consumer, pose, left, up, now);

        buffers.endBatch(glow);
    }

    private static void drawInsights(Minecraft minecraft, RenderLevelStageEvent event, Vec3 camera,
                                     VertexConsumer consumer, PoseStack pose, Vector3f left, Vector3f up, long now) {
        for (var entry : AURAS.entrySet()) {
            Aura aura = entry.getValue();
            if (now - aura.updatedAt() > AURA_TIMEOUT_MS) {
                AURAS.remove(entry.getKey(), aura);
                continue;
            }
            Entity entity = minecraft.level.getEntity(entry.getKey());
            if (entity == null || !entity.isAlive() || entity.distanceToSqr(minecraft.player) > 48.0D * 48.0D) {
                continue;
            }
            float alpha = Math.min(1.0F, (now - aura.since()) / 800.0F)
                    * Math.min(1.0F, (AURA_TIMEOUT_MS - (now - aura.updatedAt())) / 600.0F);
            pose.pushPose();
            translate(pose, entity, event.getPartialTick(), camera);
            VfxShapes.insightPractice(sink(consumer, pose.last().pose()), view(minecraft, entity, left, up),
                    (now % 600_000L) / 1000.0F, aura.kind(), aura.progress(), alpha);
            pose.popPose();
        }
        for (var entry : MOMENTS.entrySet()) {
            Moment moment = entry.getValue();
            float progress = (now - moment.startedAt())
                    / (float) (moment.confirmed() ? CONFIRM_DURATION_MS : READY_DURATION_MS);
            if (progress >= 1.0F) {
                MOMENTS.remove(entry.getKey(), moment);
                continue;
            }
            Entity entity = minecraft.level.getEntity(entry.getKey());
            if (entity == null || !entity.isAlive() || entity.distanceToSqr(minecraft.player) > 48.0D * 48.0D) {
                continue;
            }
            pose.pushPose();
            translate(pose, entity, event.getPartialTick(), camera);
            VfxShapes.Sink sink = sink(consumer, pose.last().pose());
            VfxShapes.View view = view(minecraft, entity, left, up);
            if (moment.confirmed()) VfxShapes.insightConfirm(sink, view, progress);
            else VfxShapes.insightReady(sink, view, progress);
            pose.popPose();
        }
    }

    /** Звуки переходов сфер, привязанные к кадрам эффекта. */
    private static void playCues(Minecraft minecraft, Entity entity, Effect effect, float progress) {
        if (!effect.success || !effect.transition) return;
        if (!effect.coreTransition()) {
            // Гром небесной скорби совпадает со вспышкой перехода сферы.
            if (effect.cues == 0 && progress >= BURST_AT) {
                effect.cues = 1;
                play(minecraft, entity, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.7F, 1.1F);
            }
            return;
        }
        float[] thunder = {0.35F, 0.42F, 0.48F, 0.53F, 0.57F, 0.60F};
        if (effect.cues < thunder.length && progress >= thunder[effect.cues]) {
            play(minecraft, entity, SoundEvents.LIGHTNING_BOLT_THUNDER, 1.0F, 0.7F + effect.cues * 0.08F);
            effect.cues++;
        } else if (effect.cues == thunder.length && progress >= 0.62F) {
            effect.cues++;
            play(minecraft, entity, SoundEvents.END_PORTAL_SPAWN, 0.8F, 1.0F);
            play(minecraft, entity, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.2F, 0.6F);
        } else if (effect.cues == thunder.length + 1 && progress >= 0.70F) {
            effect.cues++;
            play(minecraft, entity, SoundEvents.ENDER_DRAGON_GROWL, 0.8F, 1.25F);
        }
    }

    private static void play(Minecraft minecraft, Entity entity, SoundEvent sound, float volume, float pitch) {
        minecraft.level.playLocalSound(entity.getX(), entity.getY(), entity.getZ(),
                sound, SoundSource.PLAYERS, volume, pitch, false);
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
