package io.github.jonatasperaza.outrider.game;

import java.util.concurrent.CompletableFuture;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

/** The parts of the game that differ between supported versions. */
final class GameVersion {
    private GameVersion() {
    }

    /** Call from the server thread, and {@link #release} the chunk once the future is done. */
    static CompletableFuture<?> holdAndLoad(ServerLevel level, ChunkPos position) {
        return level.getChunkSource().addTicketAndLoadWithRadius(TicketTypes.AHEAD.get(), position, 0);
    }

    static void release(ServerLevel level, ChunkPos position) {
        level.getChunkSource().removeTicketWithRadius(TicketTypes.AHEAD.get(), position, 0);
    }

    static double averageTickMillis(MinecraftServer server) {
        return server.getAverageTickTimeNanos() / 1_000_000.0;
    }

    static String dimensionOf(Level level) {
        return level.dimension().identifier().toString();
    }

    static boolean isOperator(CommandSourceStack source) {
        return Commands.hasPermission(Commands.LEVEL_GAMEMASTERS).test(source);
    }

    static void showAboveHotbar(ServerPlayer player, Component message) {
        player.sendOverlayMessage(message);
    }
}
