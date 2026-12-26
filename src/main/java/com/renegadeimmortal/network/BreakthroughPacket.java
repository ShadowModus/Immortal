package com.renegadeimmortal.network;

import com.renegadeimmortal.cultivation.PlayerCultivationData;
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

            if (PlayerCultivationData.performBreakthrough(player)) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                        "§6Прорыв свершился! Новая ступень: §e"
                                + PlayerCultivationData.getStage(player)));
            } else if (PlayerCultivationData.getCultivationLevel(player)
                    >= PlayerCultivationData.MAX_QI_CONDENSATION_LEVEL) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                        "§eВы достигли 15-го уровня Сгущения Ци. Дальнейший путь будет открыт в следующем этапе развития мода."));
            } else {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                        "§cДля прорыва необходимо полностью накопить Ци."));
            }
            NetworkHandler.sync(player);
        });
        context.setPacketHandled(true);
    }
}
