package com.renegadeimmortal.client;

import com.renegadeimmortal.cultivation.MeridianData;

/** Client-side read-only snapshot of the server-authoritative meridian state. */
public final class ClientMeridianData {
    private static final int[][] INTEGRITY = new int[MeridianData.CHANNELS.length][MeridianData.SEGMENTS.length];
    private static final int[][] BLOCKAGE = new int[MeridianData.CHANNELS.length][MeridianData.SEGMENTS.length];
    private static int flowEfficiency;

    private ClientMeridianData() {
    }

    public static void update(int[] integrity, int[] blockage, int efficiency) {
        if (integrity == null || blockage == null
                || integrity.length != MeridianData.CHANNELS.length * MeridianData.SEGMENTS.length
                || blockage.length != MeridianData.CHANNELS.length * MeridianData.SEGMENTS.length) return;
        for (int channel = 0; channel < MeridianData.CHANNELS.length; channel++) {
            for (int segment = 0; segment < MeridianData.SEGMENTS.length; segment++) {
                int index = channel * MeridianData.SEGMENTS.length + segment;
                INTEGRITY[channel][segment] = clamp(integrity[index]);
                BLOCKAGE[channel][segment] = clamp(blockage[index]);
            }
        }
        flowEfficiency = clamp(efficiency);
    }

    public static int getIntegrity(int channel, int segment) {
        return INTEGRITY[channel][segment];
    }

    public static int getBlockage(int channel, int segment) {
        return BLOCKAGE[channel][segment];
    }

    public static int getFlowEfficiency() {
        return flowEfficiency;
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(100, value));
    }
}
