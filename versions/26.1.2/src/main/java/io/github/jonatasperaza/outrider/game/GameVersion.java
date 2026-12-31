package io.github.jonatasperaza.outrider.game;

import java.util.concurrent.CompletableFuture;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The parts of the game that differ between supported versions. */
final class GameVersion {
    private static final DeferredRegister<TicketType> TICKET_TYPES =
            DeferredRegister.create(Registries.TICKET_TYPE, OutriderMod.ID);
    private static final DeferredHolder<TicketType, TicketType> TICKET =
            TICKET_TYPES.register("ahead", () -> new TicketType(TicketType.NO_TIMEOUT, TicketType.FLAG_LOADING));

    private GameVersion() {
    }

    static void register(IEventBus modBus) {
        TICKET_TYPES.register(modBus);
    }

    /** Call from the server thread, and {@link #release} the chunk once the future is done. */
    static CompletableFuture<?> holdAndLoad(ServerLevel level, ChunkPos position) {
        return level.getChunkSource().addTicketAndLoadWithRadius(TICKET.get(), position, 0);
    }

    static void release(ServerLevel level, ChunkPos position) {
        level.getChunkSource().removeTicketWithRadius(TICKET.get(), position, 0);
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
