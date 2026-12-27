package com.renegadeimmortal.cultivation;

import com.renegadeimmortal.network.NetworkHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Очищение закупорок: общая логика для команды и кнопки на экране меридианов. */
public final class MeridianCleansing {
    public static final long QI_COST = 100L;
    public static final int POWER = 10;

    private MeridianCleansing() {
    }

    /** @return false, если не хватило Ци. */
    public static boolean cleanse(ServerPlayer player) {
        if (!hasBlockage(player)) {
            player.sendSystemMessage(Component.literal("§aЗакупорок в меридианах не обнаружено."));
            return true;
        }
        if (!PlayerCultivationData.spendQi(player, QI_COST)) {
            player.sendSystemMessage(Component.literal("§cДля очищения меридианов требуется " + QI_COST + " Ци."));
            return false;
        }
        MeridianData.cleanseAllBlockages(player, POWER);
        NetworkHandler.sync(player);
        player.sendSystemMessage(Component.literal("§aВы направили Ци по каналам и очистили закупорки на "
                + POWER + " пунктов. Потрачено: " + QI_COST + " Ци."));
        return true;
    }

    /** Средняя закупорка округляется вниз, поэтому проверяется каждый участок. */
    private static boolean hasBlockage(ServerPlayer player) {
        for (String channel : MeridianData.CHANNELS) {
            for (String segment : MeridianData.SEGMENTS) {
                if (MeridianData.getSegmentBlockage(player, channel, segment) > 0) return true;
            }
        }
        return false;
    }
}
