package com.renegadeimmortal.client;

import com.renegadeimmortal.RenegadeImmortal;
import com.renegadeimmortal.item.ModItems;
import com.renegadeimmortal.item.SpiritStoneItem;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import java.util.List;

/** Свойство "depleted": по нему модели духовных камней переключают три стадии наполненности. */
@Mod.EventBusSubscriber(modid = RenegadeImmortal.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientItemProperties {
    private ClientItemProperties() {
    }

    @SubscribeEvent
    public static void register(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            for (Item item : List.of(ModItems.LOW_GRADE_SPIRIT_STONE.get(), ModItems.MID_GRADE_SPIRIT_STONE.get(),
                    ModItems.HIGH_GRADE_SPIRIT_STONE.get(), ModItems.SUPREME_SPIRIT_STONE.get())) {
                ItemProperties.register(item, new ResourceLocation(RenegadeImmortal.MOD_ID, "depleted"),
                        (stack, level, entity, seed) -> ((SpiritStoneItem) stack.getItem()).getDepletion(stack));
            }
        });
    }
}
