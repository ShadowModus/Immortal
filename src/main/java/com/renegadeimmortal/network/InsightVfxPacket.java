package com.renegadeimmortal.network;

import com.renegadeimmortal.client.CultivationVfxRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Эффект постижения для самого игрока и всех, кто его видит. */
public record InsightVfxPacket(int entityId, Event event, int kind, float progress) {
    public enum Event { PRACTICE, READY, CONFIRMED }

    public static void encode(InsightVfxPacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.entityId());
        buffer.writeEnum(packet.event());
        buffer.writeVarInt(packet.kind());
        buffer.writeFloat(packet.progress());
    }

    public static InsightVfxPacket decode(FriendlyByteBuf buffer) {
        return new InsightVfxPacket(buffer.readVarInt(), buffer.readEnum(Event.class),
                buffer.readVarInt(), buffer.readFloat());
    }

    public static void handle(InsightVfxPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> CultivationVfxRenderer.insight(packet)));
        context.setPacketHandled(true);
    }
}
