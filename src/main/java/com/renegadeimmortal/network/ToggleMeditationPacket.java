package com.renegadeimmortal.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record ToggleMeditationPacket() {
    public static void encode(ToggleMeditationPacket packet, FriendlyByteBuf buffer) {
    }

    public static ToggleMeditationPacket decode(FriendlyByteBuf buffer) {
        return new ToggleMeditationPacket();
    }

    public static void handle(ToggleMeditationPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) {
                if (!com.renegadeimmortal.cultivation.PlayerCultivationData.isMeditating(player)
                        && !com.renegadeimmortal.cultivation.PlayerCultivationData.canStartMeditation(player)) {
                    player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                            "§eСейчас нельзя начать медитацию. Остановитесь на безопасном месте."));
                } else {
                    boolean active = com.renegadeimmortal.cultivation.PlayerCultivationData.toggleMeditation(player);
                    player.sendSystemMessage(net.minecraft.network.chat.Component.literal(active
                            ? "§aВы погружаетесь в медитацию."
                            : "§eВы завершили медитацию."));
                    NetworkHandler.sync(player);
                }
            }
        });
        context.setPacketHandled(true);
    }
}
