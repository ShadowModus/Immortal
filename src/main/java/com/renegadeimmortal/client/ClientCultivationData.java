package com.renegadeimmortal.client;

public final class ClientCultivationData {
    private static long qi;
    private static long maxQi = 600L;
    private static String stage = "Смертный";
    private static int level;
    private static boolean meditating;

    private ClientCultivationData() {
    }

    public static void update(long newQi, long newMaxQi, String newStage, int newLevel, boolean newMeditating) {
        qi = Math.max(0L, newQi);
        maxQi = Math.max(1L, newMaxQi);
        stage = newStage == null || newStage.isBlank() ? "Смертный" : newStage;
        level = Math.max(0, Math.min(15, newLevel));
        meditating = newMeditating;
    }

    public static long getQi() {
        return qi;
    }

    public static long getMaxQi() {
        return maxQi;
    }

    public static String getStage() {
        return stage;
    }

    public static int getLevel() {
        return level;
    }

    public static boolean isMeditating() {
        return meditating;
    }

    public static boolean canBreakthrough() {
        return qi >= maxQi && level < 15;
    }
}
