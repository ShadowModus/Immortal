package com.renegadeimmortal.item;

import com.renegadeimmortal.cultivation.PlayerCultivationData;
import com.renegadeimmortal.network.NetworkHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** A reusable spirit stone that transfers stored Qi gradually while held in use. */
public final class SpiritStoneItem extends Item {
    private static final String STORED_QI = "StoredQi";
    private final int capacity;
    private final int qiPerSecond;

    public SpiritStoneItem(int capacity, int qiPerSecond, Properties properties) {
        super(properties.stacksTo(1));
        this.capacity = capacity;
        this.qiPerSecond = qiPerSecond;
    }

    /** Доля израсходованной Ци (0 — полный, 1 — пустой). Не меняет NBT: вызывается при отрисовке. */
    public float getDepletion(ItemStack stack) {
        var tag = stack.getTag();
        if (tag == null || !tag.contains(STORED_QI)) return 0.0F;
        int stored = Math.max(0, Math.min(capacity, tag.getInt(STORED_QI)));
        return 1.0F - stored / (float) capacity;
    }

    private int getStoredQi(ItemStack stack) {
        if (!stack.getOrCreateTag().contains(STORED_QI)) {
            stack.getOrCreateTag().putInt(STORED_QI, capacity);
        }
        return Math.max(0, Math.min(capacity, stack.getOrCreateTag().getInt(STORED_QI)));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.consume(stack);
        if (getStoredQi(stack) <= 0) {
            player.sendSystemMessage(Component.literal("Камень духовной энергии истощён."));
            return InteractionResultHolder.fail(stack);
        }
        if (PlayerCultivationData.getQi(player) >= PlayerCultivationData.getMaxQi(player)) {
            player.sendSystemMessage(Component.literal("Запас Ци уже полон."));
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72_000;
    }

    @Override
    public void onUseTick(Level level, LivingEntity living, ItemStack stack, int remainingUseDuration) {
        if (level.isClientSide || !(living instanceof ServerPlayer player)) return;
        if (remainingUseDuration % 20 != 0) return;

        int stored = getStoredQi(stack);
        long missing = PlayerCultivationData.getMaxQi(player) - PlayerCultivationData.getQi(player);
        if (stored <= 0 || missing <= 0) {
            player.stopUsingItem();
            return;
        }

        int transferred = (int) Math.min(Math.min((long) qiPerSecond, missing), stored);
        if (transferred <= 0) {
            player.stopUsingItem();
            return;
        }
        stack.getOrCreateTag().putInt(STORED_QI, stored - transferred);
        PlayerCultivationData.addQi(player, transferred);
        NetworkHandler.sync(player);

        if (stored - transferred <= 0
                || PlayerCultivationData.getQi(player) >= PlayerCultivationData.getMaxQi(player)) {
            player.stopUsingItem();
        }
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return getStoredQi(stack) < capacity;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * getStoredQi(stack) / capacity);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x45D8C0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Запас Ци: " + getStoredQi(stack) + " / " + capacity)
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Поглощение: " + qiPerSecond + " Ци/сек.")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Зажмите ПКМ, чтобы поглощать Ци.")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
