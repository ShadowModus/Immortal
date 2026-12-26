package com.renegadeimmortal.client;

import com.renegadeimmortal.RenegadeImmortal;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = RenegadeImmortal.MOD_ID, value = Dist.CLIENT)
public final class CultivationClientEvents {
    private CultivationClientEvents() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || Minecraft.getInstance().player == null) {
            return;
        }
        if (CultivationKeyMappings.OPEN_CULTIVATION.consumeClick()) {
            Minecraft.getInstance().setScreen(new CultivationScreen());
        }
    }
}
