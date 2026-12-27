package com.renegadeimmortal.cultivation;

import com.renegadeimmortal.RenegadeImmortal;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Вспышка, расходящееся кольцо и восходящая спираль Ци после удачного прорыва. Видны всем рядом. */
@Mod.EventBusSubscriber(modid = RenegadeImmortal.MOD_ID)
public final class BreakthroughEffects {
    private static final int DURATION = 40;
    private static final Map<UUID, Integer> ACTIVE = new HashMap<>();
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1.0F, 0.8F, 0.3F), 1.4F);
    private static final DustParticleOptions CYAN = new DustParticleOptions(new Vector3f(0.35F, 0.9F, 0.95F), 1.2F);

    private BreakthroughEffects() {
    }

    public static void start(ServerPlayer player) {
        ACTIVE.put(player.getUUID(), 0);
        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.FLASH, player.getX(), player.getY() + 1.0D, player.getZ(),
                1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.4F);
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 0.7F);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        Integer tick = ACTIVE.get(player.getUUID());
        if (tick == null) return;
        ServerLevel level = player.serverLevel();
        double x = player.getX();
        double y = player.getY();
        double z = player.getZ();

        // Две волны кольца у ног.
        if (tick < 16 || (tick >= 20 && tick < 36)) {
            double radius = 0.4D + (tick % 20) * 0.22D;
            for (int i = 0; i < 40; i++) {
                double angle = Math.PI * 2.0D * i / 40.0D;
                level.sendParticles(tick < 20 ? GOLD : CYAN, x + Math.cos(angle) * radius, y + 0.15D,
                        z + Math.sin(angle) * radius, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
        // Двойная спираль вокруг тела.
        for (int strand = 0; strand < 2; strand++) {
            double angle = tick * 0.45D + strand * Math.PI;
            level.sendParticles(ParticleTypes.END_ROD, x + Math.cos(angle) * 0.9D, y + tick * 0.065D,
                    z + Math.sin(angle) * 0.9D, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }

        if (tick + 1 >= DURATION) ACTIVE.remove(player.getUUID());
        else ACTIVE.put(player.getUUID(), tick + 1);
    }
}
