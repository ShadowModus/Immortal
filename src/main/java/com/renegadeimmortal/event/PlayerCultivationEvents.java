package com.renegadeimmortal.event;

import com.renegadeimmortal.config.ModConfig;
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
            NetworkHandler.sync(player);
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % 20 != 0 || !PlayerCultivationData.isMeditating(player)) return;
        PlayerCultivationData.addQi(player, ModConfig.QI_PER_SECOND.get());
        NetworkHandler.sync(player);
    }
}
