package io.github.jonatasperaza.outrider.neoforge;

import com.mojang.logging.LogUtils;
import io.github.jonatasperaza.outrider.core.ChunkKey;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.visitors.CollectFields;
import net.minecraft.nbt.visitors.FieldSelector;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;

/** Generates chunks through the game's own chunk system, without ticking anything inside them. */
final class ChunkRequests {
    static final DeferredRegister<TicketType> TICKET_TYPES = DeferredRegister.create(Registries.TICKET_TYPE, OutriderMod.ID);
    private static final DeferredHolder<TicketType, TicketType> TICKET =
            TICKET_TYPES.register("ahead", () -> new TicketType(TicketType.NO_TIMEOUT, TicketType.FLAG_LOADING));
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String FULL_STATUS = "minecraft:full";

    private final MinecraftServer server;
    private final Consumer<ChunkKey> whenDone;
    private long generated;

    /** {@code whenDone} runs on the server thread, once for every started chunk, even when it fails. */
    ChunkRequests(MinecraftServer server, Consumer<ChunkKey> whenDone) {
        this.server = server;
        this.whenDone = whenDone;
    }

    /** Chunks that did not exist before. */
    long generated() {
        return generated;
    }

    void start(ServerLevel level, ChunkKey chunk) {
        ChunkPos position = new ChunkPos(chunk.x(), chunk.z());
        existsOnDisk(level, position)
                .thenComposeAsync(exists -> exists ? CompletableFuture.completedFuture(null) : generate(level, position), server)
                .whenCompleteAsync((result, error) -> {
                    if (error != null) {
                        LOGGER.warn("Could not generate chunk {} in {}", position, chunk.dimension(), error);
                    }
                    whenDone.accept(chunk);
                }, server);
    }

    private static CompletableFuture<Boolean> existsOnDisk(ServerLevel level, ChunkPos position) {
        CollectFields status = new CollectFields(new FieldSelector(StringTag.TYPE, "Status"));
        return level.getChunkSource().chunkScanner().scanChunk(position, status).thenApply(done ->
                status.getResult() instanceof CompoundTag tag && FULL_STATUS.equals(tag.getStringOr("Status", "")));
    }

    private CompletableFuture<?> generate(ServerLevel level, ChunkPos position) {
        ServerChunkCache chunks = level.getChunkSource();
        return chunks.addTicketAndLoadWithRadius(TICKET.get(), position, 0).whenCompleteAsync((result, error) -> {
            chunks.removeTicketWithRadius(TICKET.get(), position, 0);
            generated++;
        }, server);
    }
}
