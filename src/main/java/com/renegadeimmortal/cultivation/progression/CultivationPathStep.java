package com.renegadeimmortal.cultivation.progression;

/**
 * Большие Шаги духовной культивации в «Противостоянии святого».
 * Это классификация пути, а не уровень силы персонажа.
 */
public enum CultivationPathStep {
    FIRST("Первый шаг"),
    SECOND("Второй шаг"),
    THIRD("Третий шаг"),
    FOURTH("Четвёртый шаг");

    private final String displayName;

    CultivationPathStep(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
