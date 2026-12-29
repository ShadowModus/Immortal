package com.renegadeimmortal.network;

import com.renegadeimmortal.cultivation.BreakthroughMessages;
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
            BreakthroughMessages.send(player, result);
            NetworkHandler.sync(player);
        });
        context.setPacketHandled(true);
    }
}
