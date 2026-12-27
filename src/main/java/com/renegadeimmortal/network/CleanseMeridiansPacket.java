package com.renegadeimmortal.network;

import com.renegadeimmortal.cultivation.MeridianCleansing;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record CleanseMeridiansPacket() {
    public static void encode(CleanseMeridiansPacket packet, FriendlyByteBuf buffer) {
    }

    public static CleanseMeridiansPacket decode(FriendlyByteBuf buffer) {
        return new CleanseMeridiansPacket();
    }

    public static void handle(CleanseMeridiansPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) MeridianCleansing.cleanse(player);
        });
        context.setPacketHandled(true);
    }
}
