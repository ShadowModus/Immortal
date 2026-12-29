package com.renegadeimmortal.event;

import com.renegadeimmortal.config.ModConfig;
import com.renegadeimmortal.cultivation.MeridianData;
import com.renegadeimmortal.cultivation.CultivationInsightData;
import com.renegadeimmortal.cultivation.PlayerCultivationData;
import com.renegadeimmortal.network.NetworkHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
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

    /**
     * Forge не переносит getPersistentData() на новую сущность игрока после смерти и возврата из Энда,
     * поэтому культивацию, меридианы и постижения копируем сами.
     */
    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        CompoundTag old = event.getOriginal().getPersistentData();
        if (!old.contains("RenegadeImmortal", Tag.TAG_COMPOUND)) return;
        event.getEntity().getPersistentData().put("RenegadeImmortal", old.getCompound("RenegadeImmortal").copy());
        PlayerCultivationData.stopMeditation(event.getEntity());
    }

    @SubscribeEvent
    public void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) NetworkHandler.sync(player);
    }

    @SubscribeEvent
    public void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) NetworkHandler.sync(player);
    }

    @SubscribeEvent
    public void onPlayerHurt(LivingHurtEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer attacker
                && event.getEntity() != attacker) {
            event.setAmount((float) (event.getAmount() * PlayerCultivationData.getCombatDamageMultiplier(attacker)));
        }
        if (event.getEntity() instanceof ServerPlayer player) {
            float reduction = PlayerCultivationData.getDamageReduction(player);
            if (reduction > 0.0F) event.setAmount(event.getAmount() * (1.0F - reduction));
        }
        if (event.getEntity() instanceof ServerPlayer player
                && PlayerCultivationData.isMeditating(player)) {
            PlayerCultivationData.stopMeditation(player);
            NetworkHandler.sync(player);
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                    "§cПолученный урон прервал медитацию."));
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (!PlayerCultivationData.isMeditating(player)) return;

        if (!PlayerCultivationData.canContinueMeditation(player)) {
            PlayerCultivationData.stopMeditation(player);
            NetworkHandler.sync(player);
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                    "§eМедитация прервана: для сосредоточения необходимо сохранять покой."));
            return;
        }
        if (player.tickCount % 20 != 0) return;

        long qiGain = PlayerCultivationData.getMeditationQiGain(player, ModConfig.QI_PER_SECOND.get());
        if (qiGain > 0L) PlayerCultivationData.addQi(player, qiGain);

        int meditationTicks = PlayerCultivationData.getMeditationTicks(player) + 20;
        PlayerCultivationData.setMeditationTicks(player, meditationTicks);

        // At a full Qi reserve, focused meditation gradually prepares the foundation for a breakthrough.
        boolean insightReady = CultivationInsightData.tickPractice(player);
        if (insightReady) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                    "§6Практика завершена. Подтвердите постижение в книге культивации или командой §e/cultivation insight confirm"));
        }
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
