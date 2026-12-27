package com.renegadeimmortal.cultivation;

import com.renegadeimmortal.RenegadeImmortal;
import com.renegadeimmortal.network.NetworkHandler;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Серверная хореография прорывов. Микростадии Сгущения Ци получают
 * нарастающие по масштабу эффекты; переход в Возведение основания — отдельный
 * крупный эффект. Геометрический клиентский рендерер будет следующим слоем VFX.
 */
@Mod.EventBusSubscriber(modid = RenegadeImmortal.MOD_ID)
public final class BreakthroughEffects {
    private static final Map<UUID, ActiveEffect> ACTIVE = new HashMap<>();

    private record Profile(int duration, int ringCount, int pointsPerRing, int spiralStrands,
                           double maxRadius, double spiralHeight, DustParticleOptions primary,
                           DustParticleOptions secondary, float soundPitch) {
    }

    private record ActiveEffect(int tick, Profile profile) {
    }

    private BreakthroughEffects() {
    }

    /**
     * @param previousRealm сфера до прорыва
     * @param previousLevel уровень до прорыва
     * @param enteringFoundation true только для перехода Сгущение Ци -> Возведение основания
     */
    public static void start(ServerPlayer player, int previousRealm, int previousLevel,
                             boolean enteringFoundation, boolean success) {
        Profile profile = !success ? backlash()
                : enteringFoundation ? foundationTransition()
                : microStage(Math.max(1, Math.min(15, previousLevel + 1)));
        ACTIVE.put(player.getUUID(), new ActiveEffect(0, profile));
        NetworkHandler.broadcastBreakthroughVfx(player, enteringFoundation ? 1 : previousLevel + 1,
                enteringFoundation, success);

        ServerLevel level = player.serverLevel();
        if (success) {
            level.sendParticles(ParticleTypes.FLASH, player.getX(), player.getY() + 1.0D,
                    player.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
            level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE,
                    SoundSource.PLAYERS, enteringFoundation ? 1.35F : 0.65F, profile.soundPitch());
        } else {
            level.playSound(null, player.blockPosition(), SoundEvents.ANVIL_LAND,
                    SoundSource.PLAYERS, 0.8F, 0.65F);
        }
        if (success && enteringFoundation) {
            level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP,
                    SoundSource.PLAYERS, 1.0F, 0.65F);
        }
    }

    private static Profile microStage(int level) {
        // Цвет и масштаб постепенно меняются внутри одной сферы.
        float progress = (level - 1) / 14.0F;
        DustParticleOptions primary = dust(
                0.25F + 0.55F * progress,
                0.72F + 0.18F * progress,
                0.95F - 0.25F * progress,
                0.75F + 0.45F * progress);
        DustParticleOptions secondary = dust(0.75F, 0.9F, 1.0F, 0.55F + 0.35F * progress);

        if (level <= 5) {
            return new Profile(140, 1, 20, 1, 0.9D + progress * 0.2D,
                    1.25D, primary, secondary, 1.45F - progress * 0.08F);
        }
        if (level <= 10) {
            return new Profile(140, 2, 24, 2, 1.35D + progress * 0.25D,
                    1.75D, primary, secondary, 1.28F - progress * 0.08F);
        }
        return new Profile(140, 2, 32, 3, 1.8D + progress * 0.35D,
                2.2D, primary, secondary, 1.08F - progress * 0.08F);
    }

    private static Profile foundationTransition() {
        return new Profile(190, 3, 48, 4, 3.2D, 3.4D,
                dust(0.25F, 0.9F, 1.0F, 1.8F),
                dust(1.0F, 0.72F, 0.3F, 1.45F), 0.72F);
    }

    private static Profile backlash() {
        return new Profile(90, 2, 28, 2, 1.7D, 0.85D,
                dust(1.0F, 0.16F, 0.12F, 1.35F),
                dust(0.95F, 0.42F, 0.12F, 0.95F), 0.65F);
    }

    private static DustParticleOptions dust(float red, float green, float blue, float scale) {
        return new DustParticleOptions(new Vector3f(red, green, blue), scale);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        ActiveEffect active = ACTIVE.get(player.getUUID());
        if (active == null) return;

        Profile profile = active.profile();
        int tick = active.tick();
        ServerLevel level = player.serverLevel();
        double x = player.getX();
        double y = player.getY();
        double z = player.getZ();

        // Кольца расходятся от земли. Для малых прорывов используется одно кольцо,
        // для поздних уровней — несколько волн, для перехода сферы — три.
        if (tick % 2 == 0) {
            for (int ring = 0; ring < profile.ringCount(); ring++) {
                int ringAge = Math.max(0, tick - ring * 7);
                if (ringAge >= profile.duration() / 2) continue;
                double radius = 0.25D + profile.maxRadius()
                        * Math.min(1.0D, ringAge / (double) (profile.duration() / 2));
                DustParticleOptions color = ring % 2 == 0 ? profile.primary() : profile.secondary();
                for (int point = 0; point < profile.pointsPerRing(); point++) {
                    double angle = Math.PI * 2.0D * point / profile.pointsPerRing();
                    level.sendParticles(color, x + Math.cos(angle) * radius, y + 0.12D + ring * 0.025D,
                            z + Math.sin(angle) * radius, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                }
            }
        }

        // Спиральные потоки постепенно поднимаются вокруг тела.
        for (int strand = 0; strand < profile.spiralStrands(); strand++) {
            double phase = tick * (0.28D + profile.spiralStrands() * 0.035D)
                    + strand * Math.PI * 2.0D / profile.spiralStrands();
            double radius = 0.45D + profile.maxRadius() * 0.22D;
            double height = (tick / (double) profile.duration()) * profile.spiralHeight();
            level.sendParticles(strand % 2 == 0 ? profile.primary() : profile.secondary(),
                    x + Math.cos(phase) * radius, y + 0.15D + height,
                    z + Math.sin(phase) * radius, 1, 0.0D, 0.015D, 0.0D, 0.0D);
        }

        // Небольшие искры добавляются только на более высоких уровнях и переходе сферы.
        if (profile.spiralStrands() >= 3 && tick % 3 == 0) {
            level.sendParticles(ParticleTypes.END_ROD, x, y + 0.6D, z,
                    2, 0.55D, 0.8D, 0.55D, 0.015D);
        }

        if (tick + 1 >= profile.duration()) ACTIVE.remove(player.getUUID());
        else ACTIVE.put(player.getUUID(), new ActiveEffect(tick + 1, profile));
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ACTIVE.remove(event.getEntity().getUUID());
    }
}
