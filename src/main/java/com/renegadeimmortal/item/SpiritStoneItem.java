package com.renegadeimmortal.item;

import com.renegadeimmortal.cultivation.PlayerCultivationData;
import com.renegadeimmortal.network.NetworkHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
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
        if (remainingUseDuration % 2 == 0) spawnQiFlow(player, getStoredQi(stack));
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

    /** Частицы Ци летят от камня в руке к даньтяню игрока. */
    private void spawnQiFlow(ServerPlayer player, int stored) {
        if (stored <= 0 || PlayerCultivationData.getQi(player) >= PlayerCultivationData.getMaxQi(player)) return;
        boolean rightSide = (player.getUsedItemHand() == InteractionHand.MAIN_HAND)
                == (player.getMainArm() == HumanoidArm.RIGHT);
        Vec3 look = Vec3.directionFromRotation(0.0F, player.getYRot());
        Vec3 side = new Vec3(-look.z, 0.0D, look.x).scale(rightSide ? 0.45D : -0.45D);
        Vec3 core = player.position().add(0.0D, player.getBbHeight() * 0.55D, 0.0D);
        Vec3 hand = core.add(look.scale(0.9D)).add(side).add(0.0D, 0.15D, 0.0D);
        ServerLevel level = player.serverLevel();
        for (int i = 0; i < 3; i++) {
            // При count = 0 dx/dy/dz задают скорость: рождаем частицу у камня
            // и направляем её к даньтяню, а не от тела обратно к камню.
            Vec3 toCore = core.subtract(hand).normalize()
                    .add((player.getRandom().nextDouble() - 0.5D) * 0.12D,
                            (player.getRandom().nextDouble() - 0.5D) * 0.12D,
                            (player.getRandom().nextDouble() - 0.5D) * 0.12D);
            level.sendParticles(ParticleTypes.ENCHANT, hand.x, hand.y, hand.z,
                    0, toCore.x, toCore.y, toCore.z, 0.22D);
        }
        level.sendParticles(new DustParticleOptions(auraColor(), 0.6F), hand.x, hand.y, hand.z,
                2, 0.12D, 0.12D, 0.12D, 0.0D);
    }

    private Vector3f auraColor() {
        if (capacity >= 12_000) return new Vector3f(1.0F, 0.82F, 0.3F);
        if (capacity >= 4_500) return new Vector3f(0.7F, 0.45F, 1.0F);
        if (capacity >= 1_500) return new Vector3f(0.35F, 0.65F, 1.0F);
        return new Vector3f(0.75F, 0.95F, 0.95F);
    }

    /** Изменение запаса Ци в NBT не должно дёргать руку при поглощении. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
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
