package com.renegadeimmortal.event;

import com.renegadeimmortal.config.ModConfig;
import com.renegadeimmortal.cultivation.MeridianData;
import com.renegadeimmortal.cultivation.PlayerCultivationData;
import com.renegadeimmortal.network.NetworkHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class PlayerCultivationEvents {
    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            // Touch both data stores once so old worlds receive safe defaults.
            PlayerCultivationData.getQi(player);
            MeridianData.getAverageIntegrity(player);
            NetworkHandler.sync(player);
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % 20 != 0 || !PlayerCultivationData.isMeditating(player)) return;

        long qiGain = PlayerCultivationData.getMeditationQiGain(player, ModConfig.QI_PER_SECOND.get());
        PlayerCultivationData.addQi(player, qiGain);

        int meditationTicks = PlayerCultivationData.getMeditationTicks(player) + 20;
        PlayerCultivationData.setMeditationTicks(player, meditationTicks);

        // At a full Qi reserve, focused meditation gradually prepares the foundation for a breakthrough.
        if (PlayerCultivationData.tickBreakthroughPreparation(player)) {
            PlayerCultivationData.addBreakthroughPreparation(player, 5);
        }
        // Gentle recovery while meditating: one point per channel every 10 seconds.
        if (meditationTicks % 200 == 0) {
            MeridianData.restoreAll(player, 1);
        }
        // Focused meditation slowly dissolves internal residue: one blockage point per section every 20 seconds.
        if (meditationTicks % 400 == 0) {
            MeridianData.cleanseAllBlockages(player, 1);
        }
        // Cultivation injuries heal more slowly than ordinary meridian strain.
        if (meditationTicks % 600 == 0) {
            PlayerCultivationData.healCultivation(player, 1);
        }
        NetworkHandler.sync(player);
    }
}
