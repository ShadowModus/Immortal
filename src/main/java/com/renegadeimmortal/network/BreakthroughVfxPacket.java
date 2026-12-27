package com.renegadeimmortal.network;

import com.renegadeimmortal.client.CultivationVfxRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Announces a successful breakthrough to the player and everyone tracking them. */
public record BreakthroughVfxPacket(int entityId, int stage, boolean foundationTransition) {
    public static void encode(BreakthroughVfxPacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.entityId());
        buffer.writeVarInt(packet.stage());
        buffer.writeBoolean(packet.foundationTransition());
    }

    public static BreakthroughVfxPacket decode(FriendlyByteBuf buffer) {
        return new BreakthroughVfxPacket(buffer.readVarInt(), buffer.readVarInt(), buffer.readBoolean());
    }

    public static void handle(BreakthroughVfxPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> CultivationVfxRenderer.start(packet.entityId(), packet.stage(),
                        packet.foundationTransition())));
        context.setPacketHandled(true);
    }

    public static BreakthroughVfxPacket forPlayer(ServerPlayer player, int stage, boolean foundationTransition) {
        return new BreakthroughVfxPacket(player.getId(), stage, foundationTransition);
    }
}
