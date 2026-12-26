package com.renegadeimmortal.cultivation;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;

/**
 * Persistent state of the player's internal energy channels.
 * Values are server-owned and stored inside the existing player data compound.
 */
public final class MeridianData {
    public static final int MAX_INTEGRITY = 100;
    private static final String ROOT_KEY = "RenegadeImmortal";
    private static final String MERIDIANS_KEY = "Meridians";

    public static final String[] CHANNELS = {
            "Центральный канал",
            "Сердечный канал",
            "Лёгочный канал",
            "Печёночный канал",
            "Почечный канал",
            "Канал конечностей",
            "Канал даньтяня",
            "Управляющий канал"
    };

    private MeridianData() {
    }

    private static CompoundTag getChannels(Player player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(ROOT_KEY, Tag.TAG_COMPOUND)) {
            root.put(ROOT_KEY, new CompoundTag());
        }

        CompoundTag cultivation = root.getCompound(ROOT_KEY);
        if (!cultivation.contains(MERIDIANS_KEY, Tag.TAG_COMPOUND)) {
            cultivation.put(MERIDIANS_KEY, new CompoundTag());
        }

        CompoundTag channels = cultivation.getCompound(MERIDIANS_KEY);
        for (String channel : CHANNELS) {
            if (!channels.contains(channel, Tag.TAG_INT)) {
                channels.putInt(channel, MAX_INTEGRITY);
            } else {
                channels.putInt(channel, clamp(channels.getInt(channel)));
            }
        }
        return channels;
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(MAX_INTEGRITY, value));
    }

    public static int getIntegrity(Player player, String channel) {
        if (!isKnownChannel(channel)) return 0;
        return getChannels(player).getInt(channel);
    }

    public static void damage(Player player, String channel, int amount) {
        if (amount <= 0 || !isKnownChannel(channel)) return;
        CompoundTag channels = getChannels(player);
        channels.putInt(channel, clamp(channels.getInt(channel) - amount));
    }

    public static void restore(Player player, String channel, int amount) {
        if (amount <= 0 || !isKnownChannel(channel)) return;
        CompoundTag channels = getChannels(player);
        channels.putInt(channel, clamp(channels.getInt(channel) + amount));
    }

    public static void damageAll(Player player, int amount) {
        if (amount <= 0) return;
        CompoundTag channels = getChannels(player);
        for (String channel : CHANNELS) {
            channels.putInt(channel, clamp(channels.getInt(channel) - amount));
        }
    }

    public static void restoreAll(Player player, int amount) {
        if (amount <= 0) return;
        CompoundTag channels = getChannels(player);
        for (String channel : CHANNELS) {
            channels.putInt(channel, clamp(channels.getInt(channel) + amount));
        }
    }

    public static int getAverageIntegrity(Player player) {
        CompoundTag channels = getChannels(player);
        int total = 0;
        for (String channel : CHANNELS) {
            total += channels.getInt(channel);
        }
        return total / CHANNELS.length;
    }

    public static int getFlowEfficiencyPercent(Player player) {
        return getAverageIntegrity(player);
    }

    public static boolean isDamaged(Player player) {
        return getAverageIntegrity(player) < MAX_INTEGRITY;
    }

    private static boolean isKnownChannel(String channel) {
        for (String known : CHANNELS) {
            if (known.equals(channel)) return true;
        }
        return false;
    }
}
