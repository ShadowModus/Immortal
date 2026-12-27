package com.renegadeimmortal.network;

import com.renegadeimmortal.cultivation.PlayerCultivationData;
import com.renegadeimmortal.cultivation.PlayerCultivationData.BreakthroughResult;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record BreakthroughPacket() {
    public static void encode(BreakthroughPacket packet, FriendlyByteBuf buffer) {
    }

    public static BreakthroughPacket decode(FriendlyByteBuf buffer) {
        return new BreakthroughPacket();
    }

    public static void handle(BreakthroughPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null) return;

            BreakthroughResult result = PlayerCultivationData.attemptBreakthrough(player);
            switch (result) {
                case SUCCESS -> player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                        "§6Прорыв свершился! Новая ступень: §e"
                                + PlayerCultivationData.getStage(player)));
                case FAILURE -> player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                        "§cПрорыв не удался! Потеряна часть Ци, повреждены культивация и меридианы."));
                case CULTIVATION_LIMIT -> player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                        "§eВы достигли 15-го уровня Сгущения Ци. Дальнейший путь будет открыт в следующем этапе развития мода."));
                case INSUFFICIENT_QI -> player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                        "§cДля прорыва необходимо полностью накопить Ци."));
                case INSUFFICIENT_PREPARATION -> player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                        "§eОснова ещё не готова. Медитируйте при полном запасе Ци: требуется не менее 25% подготовки."));
                case BREAKTHROUGH_IN_PROGRESS -> player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                        "§bСтабилизируйте Ци и дождитесь завершения процесса прорыва."));
                case INSUFFICIENT_MERIDIAN_QUALITY -> player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                        "§cМеридианы или состояние тела пока не готовы к переходу в Создание основы."));
            }
            NetworkHandler.sync(player);
        });
        context.setPacketHandled(true);
    }
}
