package io.github.jonatasperaza.outrider.neoforge;

import com.mojang.logging.LogUtils;
import io.github.jonatasperaza.outrider.core.ChunkKey;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.visitors.CollectFields;
import net.minecraft.nbt.visitors.FieldSelector;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import org.slf4j.Logger;

/** Generates chunks through the game's own chunk system, without ticking anything inside them. */
final class ChunkRequests {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String STATUS = "Status";
    private static final StringTag FULL = StringTag.valueOf("minecraft:full");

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
        CollectFields fields = new CollectFields(new FieldSelector(StringTag.TYPE, STATUS));
        return level.getChunkSource().chunkScanner().scanChunk(position, fields).thenApply(done ->
                fields.getResult() instanceof CompoundTag tag && FULL.equals(tag.get(STATUS)));
    }

    private CompletableFuture<?> generate(ServerLevel level, ChunkPos position) {
        return GameVersion.holdAndLoad(level, position).whenCompleteAsync((result, error) -> {
            GameVersion.release(level, position);
            generated++;
        }, server);
    }
}
