package com.renegadeimmortal.network;

import com.renegadeimmortal.RenegadeImmortal;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class NetworkHandler {
    private static final String PROTOCOL_VERSION = "9";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(RenegadeImmortal.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );
    private static int packetId;

    private NetworkHandler() {
    }

    public static void register() {
        CHANNEL.registerMessage(packetId++, SyncCultivationPacket.class,
                SyncCultivationPacket::encode, SyncCultivationPacket::decode, SyncCultivationPacket::handle);
        CHANNEL.registerMessage(packetId++, ToggleMeditationPacket.class,
                ToggleMeditationPacket::encode, ToggleMeditationPacket::decode, ToggleMeditationPacket::handle);
        CHANNEL.registerMessage(packetId++, BreakthroughPacket.class,
                BreakthroughPacket::encode, BreakthroughPacket::decode, BreakthroughPacket::handle);
        CHANNEL.registerMessage(packetId++, CleanseMeridiansPacket.class,
                CleanseMeridiansPacket::encode, CleanseMeridiansPacket::decode, CleanseMeridiansPacket::handle);
        CHANNEL.registerMessage(packetId++, InsightActionPacket.class,
                InsightActionPacket::encode, InsightActionPacket::decode, InsightActionPacket::handle);
        CHANNEL.registerMessage(packetId++, BreakthroughVfxPacket.class,
                BreakthroughVfxPacket::encode, BreakthroughVfxPacket::decode, BreakthroughVfxPacket::handle);
        CHANNEL.registerMessage(packetId++, InsightVfxPacket.class,
                InsightVfxPacket::encode, InsightVfxPacket::decode, InsightVfxPacket::handle);
    }

    public static void sync(ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), SyncCultivationPacket.from(player));
    }

    public static void broadcastInsightVfx(ServerPlayer player, InsightVfxPacket.Event event,
                                           int kind, float progress) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new InsightVfxPacket(player.getId(), event, kind, progress));
    }

    public static void broadcastBreakthroughVfx(ServerPlayer player, int realm, int stage,
                                                  boolean realmTransition, boolean success) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                BreakthroughVfxPacket.forPlayer(player, realm, stage, realmTransition, success));
    }

    public static void sendToServer(ToggleMeditationPacket packet) {
        CHANNEL.sendToServer(packet);
    }

    public static void sendToServer(BreakthroughPacket packet) {
        CHANNEL.sendToServer(packet);
    }

    public static void sendToServer(CleanseMeridiansPacket packet) {
        CHANNEL.sendToServer(packet);
    }

    public static void sendToServer(InsightActionPacket packet) {
        CHANNEL.sendToServer(packet);
    }
}
