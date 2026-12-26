package com.renegadeimmortal.client;

public final class ClientCultivationData {
    private static long qi;
    private static long maxQi = 1L;
    private static String stage = "Смертный";
    private static boolean meditating;

    private ClientCultivationData() {
    }

    public static void update(long newQi, long newMaxQi, String newStage, boolean newMeditating) {
        qi = Math.max(0L, newQi);
        maxQi = Math.max(1L, newMaxQi);
        stage = newStage == null || newStage.isBlank() ? "Смертный" : newStage;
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

    public static boolean isMeditating() {
        return meditating;
    }
}
