package com.renegadeimmortal.network;

import com.renegadeimmortal.cultivation.CultivationInsightData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client request for the currently required insight practice; all validation stays server-side. */
public record InsightActionPacket(boolean confirm) {
    public static void encode(InsightActionPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBoolean(packet.confirm);
    }

    public static InsightActionPacket decode(FriendlyByteBuf buffer) {
        return new InsightActionPacket(buffer.readBoolean());
    }

    public static void handle(InsightActionPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null) return;

            String id = CultivationInsightData.requiredFor(player);
            if (id.isEmpty()) {
                player.sendSystemMessage(Component.literal("§aНа этой ступени отдельное постижение не требуется."));
                return;
            }

            if (packet.confirm) {
                if (CultivationInsightData.confirm(player, id)) {
                    player.sendSystemMessage(Component.literal("§6Постижение подтверждено: §e"
                            + CultivationInsightData.title(id) + "§6."));
                } else {
                    player.sendSystemMessage(Component.literal("§eПрактика ещё не завершена. Продолжайте медитацию."));
                }
            } else {
                if (CultivationInsightData.beginPractice(player, id)) {
                    player.sendSystemMessage(Component.literal("§aВы сосредоточились на постижении: §e"
                            + CultivationInsightData.title(id) + "§a. Начните медитацию."));
                } else {
                    player.sendSystemMessage(Component.literal("§eЭта практика уже идёт, завершена или недоступна."));
                }
            }
            NetworkHandler.sync(player);
        });
        context.setPacketHandled(true);
    }
}
