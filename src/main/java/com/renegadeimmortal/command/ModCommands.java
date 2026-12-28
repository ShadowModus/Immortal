package com.renegadeimmortal.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.renegadeimmortal.cultivation.CultivationInsightData;
import com.renegadeimmortal.cultivation.PlayerCultivationData;
import com.renegadeimmortal.cultivation.MeridianData;
import com.renegadeimmortal.cultivation.MeridianCleansing;
import com.renegadeimmortal.cultivation.PlayerCultivationData.BreakthroughResult;
import com.renegadeimmortal.network.NetworkHandler;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;

import java.util.Collection;

public final class ModCommands {
    private ModCommands() {
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("cultivation")
                        .executes(context -> showStatus(context.getSource().getPlayerOrException()))
                        .then(Commands.literal("meditate")
                                .executes(context -> toggleMeditation(context.getSource().getPlayerOrException())))
                        .then(Commands.literal("breakthrough")
                                .executes(context -> breakthrough(context.getSource().getPlayerOrException())))
                        .then(Commands.literal("testbreakthrough")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.literal("foundation")
                                        .executes(context -> testFoundationBreakthrough(
                                                context.getSource().getPlayerOrException())))
                                .then(Commands.literal("micro")
                                        .executes(context -> testMicroBreakthrough(
                                                context.getSource().getPlayerOrException())))
                                .then(Commands.literal("core")
                                        .executes(context -> testCoreFormation(
                                                context.getSource().getPlayerOrException())))
                                .then(Commands.literal("foundation3")
                                        .executes(context -> testFoundationThirdStage(
                                                context.getSource().getPlayerOrException()))))
                        .then(Commands.literal("insight")
                                .then(Commands.literal("status")
                                        .executes(context -> showInsight(context.getSource().getPlayerOrException())))
                                .then(Commands.literal("practice")
                                        .then(Commands.argument("principle", StringArgumentType.word())
                                                .executes(context -> beginInsightPractice(
                                                        context.getSource().getPlayerOrException(),
                                                        StringArgumentType.getString(context, "principle")))))
                                .then(Commands.literal("confirm")
                                        .then(Commands.argument("principle", StringArgumentType.word())
                                                .executes(context -> confirmInsight(
                                                        context.getSource().getPlayerOrException(),
                                                        StringArgumentType.getString(context, "principle"))))))
                        .then(Commands.literal("meridians")
                                .executes(context -> showMeridians(context.getSource().getPlayerOrException())))
                        .then(Commands.literal("cleanse")
                                .executes(context -> cleanseMeridians(context.getSource().getPlayerOrException())))
                        .then(Commands.literal("give")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.argument("amount", LongArgumentType.longArg(1))
                                        .executes(context -> giveQi(
                                                context.getSource().getPlayerOrException(),
                                                context.getSource().getPlayerOrException(),
                                                LongArgumentType.getLong(context, "amount"))))
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .then(Commands.argument("amount", LongArgumentType.longArg(1))
                                                .executes(context -> giveQi(
                                                        context.getSource().getPlayerOrException(),
                                                        EntityArgument.getPlayers(context, "targets"),
                                                        LongArgumentType.getLong(context, "amount"))))))
        );
    }

    private static int showStatus(ServerPlayer player) {
        player.sendSystemMessage(Component.literal(
                "§6Культивация§r | Стадия: §e" + PlayerCultivationData.getStage(player)
                        + "§r | Ци: §b" + PlayerCultivationData.getQi(player)
                        + " / " + PlayerCultivationData.getMaxQi(player)
                        + "§r | Подготовка основы: §6" + PlayerCultivationData.getBreakthroughPreparation(player) + "%"
                        + "§r | Травма культивации: §c" + PlayerCultivationData.getCultivationInjury(player) + "%"
        ));
        return Command.SINGLE_SUCCESS;
    }

    private static int toggleMeditation(ServerPlayer player) {
        if (!PlayerCultivationData.isMeditating(player)
                && !PlayerCultivationData.canStartMeditation(player)) {
            player.sendSystemMessage(Component.literal(
                    "§eСейчас нельзя начать медитацию. Остановитесь на безопасном месте."));
            return 0;
        }
        boolean meditating = PlayerCultivationData.toggleMeditation(player);
        NetworkHandler.sync(player);
        player.sendSystemMessage(Component.literal(meditating
                ? "§aВы погружаетесь в медитацию. Ци постепенно накапливается."
                : "§eВы завершили медитацию."));
        return Command.SINGLE_SUCCESS;
    }

    private static int breakthrough(ServerPlayer player) {
        BreakthroughResult result = PlayerCultivationData.attemptBreakthrough(player);
        switch (result) {
            case SUCCESS -> player.sendSystemMessage(Component.literal(
                    "§6Прорыв свершился! Новая ступень: §e" + PlayerCultivationData.getStage(player)));
            case FAILURE -> player.sendSystemMessage(Component.literal(
                    "§cПрорыв не удался! Вы потеряли часть Ци, получили повреждение культивации и травмы меридианов."));
            case CULTIVATION_LIMIT -> player.sendSystemMessage(Component.literal(
                    "§eДостигнут предел текущего этапа культивации. Дальнейшие ступени появятся в следующих этапах развития мода."));
            case INSUFFICIENT_MERIDIAN_QUALITY -> player.sendSystemMessage(Component.literal(
                    "§cОснова не выдержит переход. Требуется эффективность меридианов не ниже 70% и повреждение культивации не выше 25%."));
            case INSIGHT_REQUIRED -> player.sendSystemMessage(Component.literal(
                    "§dНеобходимо постичь принцип следующей сферы. Используйте §e/cultivation insight status§d."));
            case INSUFFICIENT_QI -> player.sendSystemMessage(Component.literal(
                    "§cДля прорыва необходимо накопить полный запас Ци."));
            case INSUFFICIENT_PREPARATION -> player.sendSystemMessage(Component.literal(
                    "§eОснова ещё не готова. Для обычного прорыва требуется 25%, для перехода к Созданию основы — 100%."));
        }
        NetworkHandler.sync(player);
        return Command.SINGLE_SUCCESS;
    }


    /** Developer-only visual test: forces the Qi Condensation -> Foundation Establishment transition. */
    private static int testFoundationBreakthrough(ServerPlayer player) {
        BreakthroughResult result = PlayerCultivationData.forceFoundationBreakthroughForTesting(player);
        if (result == BreakthroughResult.SUCCESS) {
            NetworkHandler.sync(player);
            player.sendSystemMessage(Component.literal(
                    "§dТестовый прорыв выполнен: §e" + PlayerCultivationData.getStage(player)
                            + "§d. Условия и расход Ци пропущены; проигрывается полный эффект перехода."));
            return Command.SINGLE_SUCCESS;
        }
        if (result == BreakthroughResult.BREAKTHROUGH_IN_PROGRESS) {
            player.sendSystemMessage(Component.literal("§eДождитесь завершения текущей анимации прорыва."));
            return 0;
        }
        return 0;
    }


    /** Developer-only setup: moves a Foundation Establishment cultivator to its third stage. */
    private static int testFoundationThirdStage(ServerPlayer player) {
        if (PlayerCultivationData.getRealmIndex(player) != 1) {
            player.sendSystemMessage(Component.literal("§eСначала перейдите в Создание основы."));
            return 0;
        }
        if (!PlayerCultivationData.forceFoundationThirdStageForTesting(player)) {
            player.sendSystemMessage(Component.literal("§eДождитесь завершения текущей анимации прорыва."));
            return 0;
        }
        NetworkHandler.sync(player);
        player.sendSystemMessage(Component.literal("§dТестовая ступень установлена: §e"
                + PlayerCultivationData.getStage(player)
                + "§d. Теперь можно проверить три фазы постижения и переход к Формированию ядра."));
        return Command.SINGLE_SUCCESS;
    }

    /** Developer-only test: skips straight to the first Core Formation stage. */
    private static int testCoreFormation(ServerPlayer player) {
        BreakthroughResult result = PlayerCultivationData.forceCoreFormationForTesting(player);
        if (result == BreakthroughResult.SUCCESS) {
            NetworkHandler.sync(player);
            player.sendSystemMessage(Component.literal(
                    "§dТестовый переход выполнен: §e" + PlayerCultivationData.getStage(player)
                            + "§d. Условия и постижение пропущены; проигрывается эффект перехода сферы."));
            return Command.SINGLE_SUCCESS;
        }
        if (result == BreakthroughResult.BREAKTHROUGH_IN_PROGRESS) {
            player.sendSystemMessage(Component.literal("§eДождитесь завершения текущей анимации прорыва."));
            return 0;
        }
        player.sendSystemMessage(Component.literal(
                "§eКоманда доступна только на поздней ступени Создания основы (3-я ступень)."));
        return 0;
    }

    /** Developer-only test: instantly advances one Qi Condensation micro-stage. */
    private static int testMicroBreakthrough(ServerPlayer player) {
        BreakthroughResult result = PlayerCultivationData.forceMicroBreakthroughForTesting(player);
        if (result == BreakthroughResult.SUCCESS) {
            NetworkHandler.sync(player);
            player.sendSystemMessage(Component.literal(
                    "§dТестовый микро-прорыв выполнен: §e" + PlayerCultivationData.getStage(player)
                            + "§d. Условия и расход Ци пропущены; проигрывается обычная анимация микро-прорыва."));
            return Command.SINGLE_SUCCESS;
        }
        if (result == BreakthroughResult.BREAKTHROUGH_IN_PROGRESS) {
            player.sendSystemMessage(Component.literal("§eДождитесь завершения текущей анимации прорыва."));
            return 0;
        }
        player.sendSystemMessage(Component.literal(
                "§eКоманда micro работает только на ступенях Сгущения Ци с 0-го по 14-й уровень. Для перехода на Создание основы используйте §d/cultivation testbreakthrough foundation§e."));
        return 0;
    }

    private static int showInsight(ServerPlayer player) {
        String id = CultivationInsightData.requiredFor(player);
        if (id.isEmpty()) {
            player.sendSystemMessage(Component.literal("§aНа текущей ступени отдельное постижение для следующего прорыва не требуется."));
            return Command.SINGLE_SUCCESS;
        }
        player.sendSystemMessage(Component.literal("§6Требуемое постижение: §e" + CultivationInsightData.title(id)));
        player.sendSystemMessage(Component.literal("§7" + CultivationInsightData.description(id)));
        player.sendSystemMessage(Component.literal("§bПрогресс практики: "
                + CultivationInsightData.getProgress(player, id) + "/" + CultivationInsightData.getRequiredProgress(id)));
        player.sendSystemMessage(Component.literal(CultivationInsightData.isComplete(player, id)
                ? "§aПостижение подтверждено."
                : "§eНачните: /cultivation insight practice " + id
                + " — затем медитируйте; после завершения: /cultivation insight confirm " + id));
        return Command.SINGLE_SUCCESS;
    }

    private static int beginInsightPractice(ServerPlayer player, String id) {
        if (!CultivationInsightData.isKnown(id)) {
            player.sendSystemMessage(Component.literal("§cНеизвестный принцип. Доступны: foundation_stability, core_compression."));
            return 0;
        }
        if (!CultivationInsightData.beginPractice(player, id)) {
            player.sendSystemMessage(Component.literal("§eЭтот принцип сейчас недоступен, уже освоен или не соответствует вашей ступени."));
            return 0;
        }
        player.sendSystemMessage(Component.literal("§aВы сосредоточились на постижении: §e"
                + CultivationInsightData.title(id) + "§a. Начните медитацию и сохраняйте покой."));
        return Command.SINGLE_SUCCESS;
    }

    private static int confirmInsight(ServerPlayer player, String id) {
        if (!CultivationInsightData.confirm(player, id)) {
            player.sendSystemMessage(Component.literal("§cПрактика ещё не завершена или принцип сейчас не требуется."));
            return 0;
        }
        player.sendSystemMessage(Component.literal("§6Постижение подтверждено: §e"
                + CultivationInsightData.title(id) + "§6. Теперь можно готовиться к прорыву."));
        NetworkHandler.sync(player);
        return Command.SINGLE_SUCCESS;
    }

    private static int showMeridians(ServerPlayer player) {
        player.sendSystemMessage(Component.literal("§6Состояние меридианов§r | Эффективность циркуляции Ци: §b"
                + MeridianData.getFlowEfficiencyPercent(player) + "%"));
        for (String channel : MeridianData.CHANNELS) {
            int integrity = MeridianData.getIntegrity(player, channel);
            String color = integrity >= 80 ? "§a" : integrity >= 50 ? "§e" : "§c";
            player.sendSystemMessage(Component.literal(color + channel + "§r: " + integrity
                    + "/" + MeridianData.MAX_INTEGRITY));
            for (String segment : MeridianData.SEGMENTS) {
                int segmentIntegrity = MeridianData.getSegmentIntegrity(player, channel, segment);
                String segmentColor = segmentIntegrity >= 80 ? "§a" : segmentIntegrity >= 50 ? "§e" : "§c";
                player.sendSystemMessage(Component.literal("  " + segmentColor + "• " + segment + "§r: "
                        + segmentIntegrity + "/" + MeridianData.MAX_INTEGRITY));
                int blockage = MeridianData.getSegmentBlockage(player, channel, segment);
                String blockageColor = blockage >= 60 ? "§c" : blockage >= 25 ? "§e" : "§a";
                player.sendSystemMessage(Component.literal("    §7Закупорка: " + blockageColor + blockage + "%"));
            }
        }
        return Command.SINGLE_SUCCESS;
    }

    private static int cleanseMeridians(ServerPlayer player) {
        return MeridianCleansing.cleanse(player) ? Command.SINGLE_SUCCESS : 0;
    }

    private static int giveQi(ServerPlayer source, ServerPlayer target, long amount) {
        long before = PlayerCultivationData.getQi(target);
        PlayerCultivationData.addQi(target, amount);
        long given = PlayerCultivationData.getQi(target) - before;
        NetworkHandler.sync(target);

        if (given <= 0L) {
            source.sendSystemMessage(Component.literal("§eУ игрока " + target.getGameProfile().getName()
                    + " уже максимальный запас Ци."));
            return 0;
        }

        source.sendSystemMessage(Component.literal("§aВы выдали " + target.getGameProfile().getName()
                + " §b" + given + " Ци§a."));
        if (source != target) {
            target.sendSystemMessage(Component.literal("§aВы получили §b" + given + " Ци§a."));
        }
        return Command.SINGLE_SUCCESS;
    }

    private static int giveQi(ServerPlayer source, Collection<ServerPlayer> targets, long amount) {
        int successes = 0;
        for (ServerPlayer target : targets) {
            if (giveQi(source, target, amount) == Command.SINGLE_SUCCESS) {
                successes++;
            }
        }
        return successes;
    }
}
