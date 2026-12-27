package com.renegadeimmortal;

import com.renegadeimmortal.command.ModCommands;
import com.renegadeimmortal.config.ModConfig;
import com.renegadeimmortal.event.PlayerCultivationEvents;
import com.renegadeimmortal.item.ModItems;
import com.renegadeimmortal.network.NetworkHandler;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig.Type;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(RenegadeImmortal.MOD_ID)
public final class RenegadeImmortal {
    public static final String MOD_ID = "renegadeimmortal";

    public RenegadeImmortal() {
        ModLoadingContext.get().registerConfig(Type.COMMON, ModConfig.SPEC);
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.register(modBus);
        NetworkHandler.register();
        IEventBus forgeBus = MinecraftForge.EVENT_BUS;
        forgeBus.register(new PlayerCultivationEvents());
        forgeBus.addListener(ModCommands::register);
    }
}
