package com.renegadeimmortal.cultivation;

import com.renegadeimmortal.RenegadeImmortal;
import com.renegadeimmortal.network.NetworkHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.fml.common.Mod;

/**
 * Серверная точка запуска эффектов прорыва.
 * Визуальная часть полностью отрисовывается собственной клиентской 3D-геометрией;
 * ванильные частицы здесь намеренно не используются.
 */
@Mod.EventBusSubscriber(modid = RenegadeImmortal.MOD_ID)
public final class BreakthroughEffects {
    private BreakthroughEffects() {
    }

    /**
     * @param previousRealm сфера до прорыва
     * @param previousLevel уровень до прорыва
     * @param enteringFoundation true только для перехода Сгущение Ци -> Создание основы
     * @param success результат прорыва
     */
    public static void start(ServerPlayer player, int previousRealm, int previousLevel,
                             boolean enteringFoundation, boolean success) {
        NetworkHandler.broadcastBreakthroughVfx(player,
                enteringFoundation ? 1 : previousLevel + 1, enteringFoundation, success);

        float pitch = enteringFoundation ? 0.72F
                : Math.max(0.82F, 1.45F - Math.min(15, previousLevel + 1) * 0.025F);
        if (success) {
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE,
                    SoundSource.PLAYERS, enteringFoundation ? 1.35F : 0.65F, pitch);
            if (enteringFoundation) {
                player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP,
                        SoundSource.PLAYERS, 1.0F, 0.65F);
            }
        } else {
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.ANVIL_LAND,
                    SoundSource.PLAYERS, 0.8F, 0.65F);
        }
    }
}
