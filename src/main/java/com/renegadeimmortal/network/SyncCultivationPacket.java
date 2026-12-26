package com.renegadeimmortal.network;

import com.renegadeimmortal.client.ClientCultivationData;
import com.renegadeimmortal.config.ModConfig;
import com.renegadeimmortal.cultivation.PlayerCultivationData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SyncCultivationPacket(long qi, long maxQi, String stage, int level, boolean meditating, int preparation) {
    public static SyncCultivationPacket from(ServerPlayer player) {
        return new SyncCultivationPacket(
                PlayerCultivationData.getQi(player),
                ModConfig.MAX_QI.get(),
                PlayerCultivationData.getStage(player),
                PlayerCultivationData.getCultivationLevel(player),
                PlayerCultivationData.isMeditating(player),
                PlayerCultivationData.getBreakthroughPreparation(player)
        );
    }

    public static void encode(SyncCultivationPacket packet, FriendlyByteBuf buffer) {
        buffer.writeLong(packet.qi);
        buffer.writeLong(packet.maxQi);
        buffer.writeUtf(packet.stage, 128);
        buffer.writeVarInt(packet.level);
        buffer.writeBoolean(packet.meditating);
        buffer.writeVarInt(packet.preparation);
    }

    public static SyncCultivationPacket decode(FriendlyByteBuf buffer) {
        return new SyncCultivationPacket(
                buffer.readLong(),
                buffer.readLong(),
                buffer.readUtf(128),
                buffer.readVarInt(),
                buffer.readBoolean(),
                buffer.readVarInt()
        );
    }

    public static void handle(SyncCultivationPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientCultivationData.update(
                        packet.qi, packet.maxQi, packet.stage, packet.level, packet.meditating, packet.preparation)));
        context.setPacketHandled(true);
    }
}
