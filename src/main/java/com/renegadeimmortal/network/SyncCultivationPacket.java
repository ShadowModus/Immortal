package com.renegadeimmortal.network;

import com.renegadeimmortal.client.ClientCultivationData;
import com.renegadeimmortal.client.ClientMeridianData;
import com.renegadeimmortal.cultivation.MeridianData;
import com.renegadeimmortal.config.ModConfig;
import com.renegadeimmortal.cultivation.PlayerCultivationData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SyncCultivationPacket(long qi, long maxQi, String stage, int level, int maxLevel, int cultivationInjury, boolean meditating, int preparation, int[] meridianIntegrity, int[] meridianBlockage, int flowEfficiency) {
    public static SyncCultivationPacket from(ServerPlayer player) {
        int count = MeridianData.CHANNELS.length * MeridianData.SEGMENTS.length;
        int[] integrity = new int[count];
        int[] blockage = new int[count];
        for (int channel = 0; channel < MeridianData.CHANNELS.length; channel++) {
            for (int segment = 0; segment < MeridianData.SEGMENTS.length; segment++) {
                int index = channel * MeridianData.SEGMENTS.length + segment;
                integrity[index] = MeridianData.getSegmentIntegrity(player,
                        MeridianData.CHANNELS[channel], MeridianData.SEGMENTS[segment]);
                blockage[index] = MeridianData.getSegmentBlockage(player,
                        MeridianData.CHANNELS[channel], MeridianData.SEGMENTS[segment]);
            }
        }
        return new SyncCultivationPacket(
                PlayerCultivationData.getQi(player),
                PlayerCultivationData.getMaxQi(player),
                PlayerCultivationData.getStage(player),
                PlayerCultivationData.getCultivationLevel(player),
                PlayerCultivationData.getMaxCultivationLevel(player),
                PlayerCultivationData.getCultivationInjury(player),
                PlayerCultivationData.isMeditating(player),
                PlayerCultivationData.getBreakthroughPreparation(player),
                integrity,
                blockage,
                MeridianData.getFlowEfficiencyPercent(player)
        );
    }

    public static void encode(SyncCultivationPacket packet, FriendlyByteBuf buffer) {
        buffer.writeLong(packet.qi);
        buffer.writeLong(packet.maxQi);
        buffer.writeUtf(packet.stage, 128);
        buffer.writeVarInt(packet.level);
        buffer.writeVarInt(packet.maxLevel);
        buffer.writeVarInt(packet.cultivationInjury);
        buffer.writeBoolean(packet.meditating);
        buffer.writeVarInt(packet.preparation);
        for (int value : packet.meridianIntegrity) buffer.writeVarInt(value);
        for (int value : packet.meridianBlockage) buffer.writeVarInt(value);
        buffer.writeVarInt(packet.flowEfficiency);
    }

    public static SyncCultivationPacket decode(FriendlyByteBuf buffer) {
        return new SyncCultivationPacket(
                buffer.readLong(),
                buffer.readLong(),
                buffer.readUtf(128),
                buffer.readVarInt(),
                buffer.readVarInt(),
                buffer.readVarInt(),
                buffer.readBoolean(),
                buffer.readVarInt(),
                readMeridianArray(buffer),
                readMeridianArray(buffer),
                buffer.readVarInt()
        );
    }

    private static int[] readMeridianArray(FriendlyByteBuf buffer) {
        int[] values = new int[MeridianData.CHANNELS.length * MeridianData.SEGMENTS.length];
        for (int i = 0; i < values.length; i++) values[i] = buffer.readVarInt();
        return values;
    }

    public static void handle(SyncCultivationPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientCultivationData.update(
                        packet.qi, packet.maxQi, packet.stage, packet.level, packet.maxLevel, packet.cultivationInjury, packet.meditating, packet.preparation)));
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientMeridianData.update(packet.meridianIntegrity, packet.meridianBlockage, packet.flowEfficiency)));
        context.setPacketHandled(true);
    }
}
