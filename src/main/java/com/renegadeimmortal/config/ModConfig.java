package com.renegadeimmortal.config;

import net.minecraftforge.common.ForgeConfigSpec;

public final class ModConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.IntValue QI_PER_SECOND;
    public static final ForgeConfigSpec.LongValue MAX_QI;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("cultivation");
        QI_PER_SECOND = builder
                .comment("Количество Ци, получаемое за одну секунду медитации. Стартовое значение подобрано для короткого начального этапа.")
                .defineInRange("qiPerSecond", 5, 1, 100_000);
        MAX_QI = builder
                .comment("Временный предел Ци для начального этапа смертного; позднее будет заменён порогами стадий.")
                .defineInRange("maxQi", 600L, 1L, Long.MAX_VALUE);
        builder.pop();
        SPEC = builder.build();
    }

    private ModConfig() {
    }
}
