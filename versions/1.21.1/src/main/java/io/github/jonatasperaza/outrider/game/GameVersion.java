package io.github.jonatasperaza.outrider.game;

import java.util.Comparator;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.neoforged.bus.api.IEventBus;

/** The parts of the game that differ between supported versions. */
final class GameVersion {
    private static final TicketType<ChunkPos> TICKET =
            TicketType.create(OutriderMod.ID + ":ahead", Comparator.comparingLong(ChunkPos::toLong));

    private GameVersion() {
    }

    static void register(IEventBus modBus) {
        // Ticket types are not in a registry in this version.
    }

    /** Call from the server thread, and {@link #release} the chunk once the future is done. */
    static CompletableFuture<?> holdAndLoad(ServerLevel level, ChunkPos position) {
        ServerChunkCache chunks = level.getChunkSource();
        chunks.addRegionTicket(TICKET, position, 0, position);
        // getChunkFuture blocks when called from the server thread, so it is called from another one.
        return CompletableFuture.supplyAsync(() -> chunks.getChunkFuture(position.x, position.z, ChunkStatus.FULL, true))
                .thenCompose(Function.identity());
    }

    static void release(ServerLevel level, ChunkPos position) {
        level.getChunkSource().removeRegionTicket(TICKET, position, 0, position);
    }

    static double averageTickMillis(MinecraftServer server) {
        return server.getAverageTickTimeNanos() / 1_000_000.0;
    }

    static String dimensionOf(Level level) {
        return level.dimension().location().toString();
    }

    static boolean isOperator(CommandSourceStack source) {
        return source.hasPermission(Commands.LEVEL_GAMEMASTERS);
    }

    static void showAboveHotbar(ServerPlayer player, Component message) {
        player.displayClientMessage(message, true);
    }
}
