package com.renegadeimmortal.cultivation;

import com.renegadeimmortal.cultivation.PlayerCultivationData.BreakthroughResult;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Ответ игроку на попытку прорыва: один и тот же для кнопки в книге и для команды. */
public final class BreakthroughMessages {
    private BreakthroughMessages() {
    }

    public static void send(ServerPlayer player, BreakthroughResult result) {
        // Требования зависят от сферы: переход к Формированию ядра строже перехода к Созданию основы.
        boolean core = PlayerCultivationData.getRealmIndex(player) == 1;
        String text = switch (result) {
            case SUCCESS -> "§6Прорыв свершился! Новая ступень: §e" + PlayerCultivationData.getStage(player);
            case FAILURE -> "§cПрорыв не удался! Потеряна часть Ци, повреждены культивация и меридианы.";
            case CULTIVATION_LIMIT -> "§eДостигнут предел текущего этапа культивации. Новые сферы появятся в следующих версиях мода.";
            case INSIGHT_REQUIRED -> "§dСначала постигните принцип следующей сферы: панель «Постижение» в книге культивации.";
            case INSUFFICIENT_QI -> "§cДля прорыва необходимо накопить полный запас Ци.";
            case INSUFFICIENT_PREPARATION -> "§eОснова ещё не готова. Медитируйте при полной Ци: нужно 25% подготовки, "
                    + "а для перехода в новую сферу — 100%.";
            case BREAKTHROUGH_IN_PROGRESS -> "§bСтабилизируйте Ци и дождитесь завершения прорыва.";
            case INSUFFICIENT_MERIDIAN_QUALITY -> "§cТело не выдержит переход. Требуется поток меридианов не ниже "
                    + (core ? 80 : 70) + "% и травма культивации не выше " + (core ? 15 : 25) + "%.";
        };
        player.sendSystemMessage(Component.literal(text));
    }
}
