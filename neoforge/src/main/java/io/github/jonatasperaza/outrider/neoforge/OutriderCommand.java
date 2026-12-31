package io.github.jonatasperaza.outrider.neoforge;

import static com.mojang.brigadier.arguments.IntegerArgumentType.getInteger;
import static com.mojang.brigadier.arguments.IntegerArgumentType.integer;
import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

final class OutriderCommand {
    private static final String MAP_LEGEND = "Hold the map. White: you. Gray: your view. Yellow: planned. "
            + "Red: generating. Green: ready.";

    private OutriderCommand() {
    }

    static void register(CommandDispatcher<CommandSourceStack> dispatcher, Supplier<OutriderSession> session) {
        dispatcher.register(literal("outrider")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(literal("status").executes(reply(session, OutriderSession::describe)))
                .then(literal("pause").executes(reply(session, running -> {
                    running.setPaused(true);
                    return "Outrider paused.";
                })))
                .then(literal("resume").executes(reply(session, running -> {
                    running.setPaused(false);
                    return "Outrider resumed.";
                })))
                .then(literal("idle").then(argument("chunks", integer(0, OutriderConfig.MAX_IDLE_RADIUS)).executes(context -> {
                    int chunks = getInteger(context, "chunks");
                    session.get().setIdleRadius(chunks);
                    context.getSource().sendSuccess(() -> Component.literal(chunks == 0
                            ? "Outrider no longer fills around idle players."
                            : "Outrider now fills %d chunks around idle players.".formatted(chunks)), true);
                    return Command.SINGLE_SUCCESS;
                })))
                .then(literal("map").executes(context -> {
                    session.get().giveMap(context.getSource().getPlayerOrException());
                    context.getSource().sendSuccess(() -> Component.literal(MAP_LEGEND), false);
                    return Command.SINGLE_SUCCESS;
                })));
    }

    private static Command<CommandSourceStack> reply(Supplier<OutriderSession> session,
                                                     Function<OutriderSession, String> action) {
        return context -> {
            String message = action.apply(session.get());
            context.getSource().sendSuccess(() -> Component.literal(message), false);
            return Command.SINGLE_SUCCESS;
        };
    }
}
