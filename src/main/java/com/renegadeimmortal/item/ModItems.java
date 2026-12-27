package com.renegadeimmortal.item;

import com.renegadeimmortal.RenegadeImmortal;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    private static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, RenegadeImmortal.MOD_ID);

    public static final RegistryObject<Item> LESSER_HEALING_PILL = ITEMS.register(
            "lesser_healing_pill",
            () -> new CultivationHealingPillItem(10, new Item.Properties()));
    public static final RegistryObject<Item> HEALING_PILL = ITEMS.register(
            "healing_pill",
            () -> new CultivationHealingPillItem(25, new Item.Properties()));
    public static final RegistryObject<Item> SUPERIOR_HEALING_PILL = ITEMS.register(
            "superior_healing_pill",
            () -> new CultivationHealingPillItem(50, new Item.Properties()));

    private ModItems() {
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
        modEventBus.addListener(ModItems::addToCreativeTab);
    }

    private static void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(LESSER_HEALING_PILL);
            event.accept(HEALING_PILL);
            event.accept(SUPERIOR_HEALING_PILL);
        }
    }
}
