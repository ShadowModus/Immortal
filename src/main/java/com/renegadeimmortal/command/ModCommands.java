package com.renegadeimmortal.command;

import com.mojang.brigadier.Command;
import com.renegadeimmortal.cultivation.PlayerCultivationData;
import com.renegadeimmortal.network.NetworkHandler;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;

public final class ModCommands {
    private ModCommands() {
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("cultivation")
                        .executes(context -> showStatus(context.getSource().getPlayerOrException()))
                        .then(Commands.literal("meditate")
                                .executes(context -> toggleMeditation(context.getSource().getPlayerOrException())))
        );
    }

    private static int showStatus(ServerPlayer player) {
        player.sendSystemMessage(Component.literal(
                "§6Культивация§r | Стадия: §e" + PlayerCultivationData.getStage(player)
                        + "§r | Ци: §b" + PlayerCultivationData.getQi(player)
        ));
        return Command.SINGLE_SUCCESS;
    }

    private static int toggleMeditation(ServerPlayer player) {
        boolean meditating = PlayerCultivationData.toggleMeditation(player);
        NetworkHandler.sync(player);
        player.sendSystemMessage(Component.literal(meditating
                ? "§aВы погружаетесь в медитацию. Ци постепенно накапливается."
                : "§eВы завершили медитацию."));
        return Command.SINGLE_SUCCESS;
    }
}
