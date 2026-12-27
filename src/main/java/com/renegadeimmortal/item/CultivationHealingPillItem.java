package com.renegadeimmortal.item;

import com.renegadeimmortal.cultivation.PlayerCultivationData;
import com.renegadeimmortal.network.NetworkHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A consumable alchemical pill that repairs cultivation backlash, not meridian blockages. */
public final class CultivationHealingPillItem extends Item {
    private final int healing;

    public CultivationHealingPillItem(int healing, Properties properties) {
        super(properties);
        this.healing = Math.max(1, Math.min(100, healing));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            int currentInjury = PlayerCultivationData.getCultivationInjury(player);
            if (currentInjury <= 0) {
                player.sendSystemMessage(Component.literal("§aКультивационная травма уже полностью исцелена."));
                return InteractionResultHolder.fail(stack);
            }

            int restored = Math.min(healing, currentInjury);
            PlayerCultivationData.healCultivation(player, restored);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            player.sendSystemMessage(Component.literal("§aПилюля исцелила культивационную травму на "
                    + restored + "%. Осталось: " + PlayerCultivationData.getCultivationInjury(player) + "%."));
            if (player instanceof ServerPlayer serverPlayer) {
                NetworkHandler.sync(serverPlayer);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
