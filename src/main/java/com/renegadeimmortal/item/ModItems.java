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

    public static final RegistryObject<Item> LOW_GRADE_SPIRIT_STONE = ITEMS.register(
            "low_grade_spirit_stone",
            () -> new SpiritStoneItem(500, 5, new Item.Properties()));
    public static final RegistryObject<Item> MID_GRADE_SPIRIT_STONE = ITEMS.register(
            "mid_grade_spirit_stone",
            () -> new SpiritStoneItem(1_500, 15, new Item.Properties()));
    public static final RegistryObject<Item> HIGH_GRADE_SPIRIT_STONE = ITEMS.register(
            "high_grade_spirit_stone",
            () -> new SpiritStoneItem(4_500, 30, new Item.Properties()));
    public static final RegistryObject<Item> SUPREME_SPIRIT_STONE = ITEMS.register(
            "supreme_spirit_stone",
            () -> new SpiritStoneItem(12_000, 60, new Item.Properties()));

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
            event.accept(LOW_GRADE_SPIRIT_STONE);
            event.accept(MID_GRADE_SPIRIT_STONE);
            event.accept(HIGH_GRADE_SPIRIT_STONE);
            event.accept(SUPREME_SPIRIT_STONE);
        }
    }
}
