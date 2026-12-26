package com.renegadeimmortal.cultivation;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;

/**
 * Persistent state of the player's internal energy channels.
 * Each channel has three independently saved sections with integrity and blockage.
 */
public final class MeridianData {
    public static final int MAX_INTEGRITY = 100;
    public static final int MAX_BLOCKAGE = 100;
    private static final String ROOT_KEY = "RenegadeImmortal";
    private static final String MERIDIANS_KEY = "Meridians";
    private static final String SEGMENTS_KEY = "MeridianSegments";
    private static final String BLOCKAGES_KEY = "MeridianBlockages";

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

    public static final String[] SEGMENTS = {
            "Начальный участок",
            "Средний участок",
            "Конечный участок"
    };

    private MeridianData() {
    }

    private static CompoundTag getCultivationRoot(Player player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(ROOT_KEY, Tag.TAG_COMPOUND)) root.put(ROOT_KEY, new CompoundTag());
        return root.getCompound(ROOT_KEY);
    }

    private static CompoundTag getChannels(Player player) {
        CompoundTag cultivation = getCultivationRoot(player);
        if (!cultivation.contains(MERIDIANS_KEY, Tag.TAG_COMPOUND)) cultivation.put(MERIDIANS_KEY, new CompoundTag());
        CompoundTag channels = cultivation.getCompound(MERIDIANS_KEY);
        for (String channel : CHANNELS) {
            if (!channels.contains(channel, Tag.TAG_INT)) channels.putInt(channel, MAX_INTEGRITY);
            else channels.putInt(channel, clamp(channels.getInt(channel), MAX_INTEGRITY));
        }
        return channels;
    }

    /** Old saves are migrated lazily: old integrity is copied to all three sections. */
    private static CompoundTag getSegments(Player player, String channel) {
        if (!isKnownChannel(channel)) return new CompoundTag();
        CompoundTag cultivation = getCultivationRoot(player);
        CompoundTag channels = getChannels(player);
        if (!cultivation.contains(SEGMENTS_KEY, Tag.TAG_COMPOUND)) cultivation.put(SEGMENTS_KEY, new CompoundTag());
        CompoundTag allSegments = cultivation.getCompound(SEGMENTS_KEY);
        if (!allSegments.contains(channel, Tag.TAG_COMPOUND)) {
            CompoundTag migrated = new CompoundTag();
            int oldIntegrity = clamp(channels.getInt(channel), MAX_INTEGRITY);
            for (String segment : SEGMENTS) migrated.putInt(segment, oldIntegrity);
            allSegments.put(channel, migrated);
        }
        CompoundTag segments = allSegments.getCompound(channel);
        for (String segment : SEGMENTS) {
            if (!segments.contains(segment, Tag.TAG_INT)) segments.putInt(segment, clamp(channels.getInt(channel), MAX_INTEGRITY));
            else segments.putInt(segment, clamp(segments.getInt(segment), MAX_INTEGRITY));
        }
        updateLegacyIntegrity(channels, channel, segments);
        return segments;
    }

    private static CompoundTag getBlockageSegments(Player player, String channel) {
        if (!isKnownChannel(channel)) return new CompoundTag();
        CompoundTag cultivation = getCultivationRoot(player);
        if (!cultivation.contains(BLOCKAGES_KEY, Tag.TAG_COMPOUND)) cultivation.put(BLOCKAGES_KEY, new CompoundTag());
        CompoundTag all = cultivation.getCompound(BLOCKAGES_KEY);
        if (!all.contains(channel, Tag.TAG_COMPOUND)) all.put(channel, new CompoundTag());
        CompoundTag segments = all.getCompound(channel);
        for (String segment : SEGMENTS) {
            if (!segments.contains(segment, Tag.TAG_INT)) segments.putInt(segment, 0);
            else segments.putInt(segment, clamp(segments.getInt(segment), MAX_BLOCKAGE));
        }
        return segments;
    }

    private static int clamp(int value, int maximum) {
        return Math.max(0, Math.min(maximum, value));
    }

    private static void updateLegacyIntegrity(CompoundTag channels, String channel, CompoundTag segments) {
        int total = 0;
        for (String segment : SEGMENTS) total += segments.getInt(segment);
        channels.putInt(channel, total / SEGMENTS.length);
    }

    public static int getIntegrity(Player player, String channel) {
        if (!isKnownChannel(channel)) return 0;
        CompoundTag segments = getSegments(player, channel);
        int total = 0;
        for (String segment : SEGMENTS) total += segments.getInt(segment);
        return total / SEGMENTS.length;
    }

    public static int getSegmentIntegrity(Player player, String channel, String segment) {
        if (!isKnownChannel(channel) || !isKnownSegment(segment)) return 0;
        return getSegments(player, channel).getInt(segment);
    }

    public static int getSegmentBlockage(Player player, String channel, String segment) {
        if (!isKnownChannel(channel) || !isKnownSegment(segment)) return 0;
        return getBlockageSegments(player, channel).getInt(segment);
    }

    public static void addBlockage(Player player, String channel, String segment, int amount) {
        if (amount <= 0 || !isKnownChannel(channel) || !isKnownSegment(segment)) return;
        CompoundTag blockages = getBlockageSegments(player, channel);
        blockages.putInt(segment, clamp(blockages.getInt(segment) + amount, MAX_BLOCKAGE));
    }

    public static void reduceBlockage(Player player, String channel, String segment, int amount) {
        if (amount <= 0 || !isKnownChannel(channel) || !isKnownSegment(segment)) return;
        CompoundTag blockages = getBlockageSegments(player, channel);
        blockages.putInt(segment, clamp(blockages.getInt(segment) - amount, MAX_BLOCKAGE));
    }

    public static void cleanseAllBlockages(Player player, int amount) {
        if (amount <= 0) return;
        for (String channel : CHANNELS) {
            for (String segment : SEGMENTS) reduceBlockage(player, channel, segment, amount);
        }
    }

    public static void damageSegment(Player player, String channel, String segment, int amount) {
        if (amount <= 0 || !isKnownChannel(channel) || !isKnownSegment(segment)) return;
        CompoundTag segments = getSegments(player, channel);
        segments.putInt(segment, clamp(segments.getInt(segment) - amount, MAX_INTEGRITY));
        updateLegacyIntegrity(getChannels(player), channel, segments);
    }

    public static void restoreSegment(Player player, String channel, String segment, int amount) {
        if (amount <= 0 || !isKnownChannel(channel) || !isKnownSegment(segment)) return;
        CompoundTag segments = getSegments(player, channel);
        segments.putInt(segment, clamp(segments.getInt(segment) + amount, MAX_INTEGRITY));
        updateLegacyIntegrity(getChannels(player), channel, segments);
    }

    public static void damage(Player player, String channel, int amount) {
        if (amount <= 0 || !isKnownChannel(channel)) return;
        CompoundTag segments = getSegments(player, channel);
        for (String segment : SEGMENTS) segments.putInt(segment, clamp(segments.getInt(segment) - amount, MAX_INTEGRITY));
        updateLegacyIntegrity(getChannels(player), channel, segments);
    }

    public static void restore(Player player, String channel, int amount) {
        if (amount <= 0 || !isKnownChannel(channel)) return;
        CompoundTag segments = getSegments(player, channel);
        for (String segment : SEGMENTS) segments.putInt(segment, clamp(segments.getInt(segment) + amount, MAX_INTEGRITY));
        updateLegacyIntegrity(getChannels(player), channel, segments);
    }

    public static void damageAll(Player player, int amount) {
        if (amount <= 0) return;
        for (String channel : CHANNELS) damage(player, channel, amount);
    }

    public static void restoreAll(Player player, int amount) {
        if (amount <= 0) return;
        for (String channel : CHANNELS) restore(player, channel, amount);
    }

    public static int getAverageIntegrity(Player player) {
        int total = 0;
        for (String channel : CHANNELS) total += getIntegrity(player, channel);
        return total / CHANNELS.length;
    }

    public static int getAverageBlockage(Player player) {
        int total = 0;
        int count = 0;
        for (String channel : CHANNELS) {
            for (String segment : SEGMENTS) {
                total += getSegmentBlockage(player, channel, segment);
                count++;
            }
        }
        return total / count;
    }

    /** Effective flow is reduced by both physical damage and internal blockages. */
    public static int getFlowEfficiencyPercent(Player player) {
        return getAverageIntegrity(player) * (100 - getAverageBlockage(player)) / 100;
    }

    public static boolean isDamaged(Player player) {
        return getAverageIntegrity(player) < MAX_INTEGRITY || getAverageBlockage(player) > 0;
    }

    private static boolean isKnownChannel(String channel) {
        for (String known : CHANNELS) if (known.equals(channel)) return true;
        return false;
    }

    private static boolean isKnownSegment(String segment) {
        for (String known : SEGMENTS) if (known.equals(segment)) return true;
        return false;
    }
}
