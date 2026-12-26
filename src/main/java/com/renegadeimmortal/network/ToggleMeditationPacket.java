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
                com.renegadeimmortal.cultivation.PlayerCultivationData.toggleMeditation(player);
                NetworkHandler.sync(player);
            }
        });
        context.setPacketHandled(true);
    }
}
