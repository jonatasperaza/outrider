package io.github.jonatasperaza.outrider.neoforge;

import io.github.jonatasperaza.outrider.core.ChunkKey;
import io.github.jonatasperaza.outrider.core.Outrider;
import io.github.jonatasperaza.outrider.core.ServerView;
import io.github.jonatasperaza.outrider.core.Status;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.storage.LevelResource;

/** Runs the core against a live server. */
final class OutriderSession {
    private static final int DISK_CHECK_TICKS = 200;
    private static final int CHUNKY_CHECK_TICKS = 20;

    private final MinecraftServer server;
    private final ServerSensors sensors;
    private final ChunkRequests requests;
    private final Outrider outrider;
    private final ConeMap coneMap;
    private final ChunkyWatch chunky = new ChunkyWatch();
    private final Path worldFolder;
    private final Map<String, ServerLevel> levels = new HashMap<>();
    private int ticks;
    private boolean diskFull;
    private boolean chunkyRunning;
    private boolean paused;

    OutriderSession(MinecraftServer server) {
        this.server = server;
        this.sensors = new ServerSensors(server);
        this.outrider = new Outrider(OutriderConfig.settings(), this::needsGeneration);
        this.requests = new ChunkRequests(server, outrider::finished);
        this.coneMap = new ConeMap(server, outrider);
        this.worldFolder = server.getWorldPath(LevelResource.ROOT);
    }

    void tick() {
        ServerView view = sensors.read();
        if (ticks++ % DISK_CHECK_TICKS == 0) {
            diskFull = worldFolder.toFile().getUsableSpace() < OutriderConfig.minFreeDiskBytes();
            levels.clear();
            server.getAllLevels().forEach(level -> levels.put(GameVersion.dimensionOf(level), level));
        }
        if (ticks % CHUNKY_CHECK_TICKS == 0) {
            chunkyRunning = chunky.isGenerating(levels.keySet());
        }
        coneMap.tick(describe());
        if (paused || diskFull || chunkyRunning) {
            return;
        }
        for (ChunkKey chunk : outrider.next(view)) {
            if (OutriderConfig.dryRun()) {
                outrider.finished(chunk);
            } else {
                requests.start(levels.get(chunk.dimension()), chunk);
            }
        }
    }

    void giveMap(ServerPlayer player) {
        coneMap.give(player);
    }

    void setIdleRadius(int chunks) {
        OutriderConfig.setIdleRadius(chunks);
        outrider.use(OutriderConfig.settings());
    }

    void setPaused(boolean paused) {
        this.paused = paused;
    }

    String describe() {
        Status status = outrider.status();
        String state = paused ? "paused" : diskFull ? "stopped, disk almost full"
                : chunkyRunning ? "waiting for Chunky to finish" : switch (status.brake()) {
            case NONE -> "running";
            case LONG_TICKS -> "slowing down, ticks are long";
            case FREEZE -> "waiting after a freeze";
            case MEMORY -> "waiting for memory";
        };
        String mode = OutriderConfig.dryRun() ? " (dry run)" : "";
        String trips = Double.isNaN(status.fullViewShare()) ? ""
                : " Travellers saw everything loaded %.0f%% of the time.".formatted(100 * status.fullViewShare());
        return "Outrider%s: %s. %d of %d chunks in progress, %d checked, %d generated, %d travelling. Idle radius: %d chunks.%s".formatted(mode,
                state, status.inFlight(), status.limit(), status.finished(), requests.generated(), status.travellers(),
                OutriderConfig.idleRadius(), trips);
    }

    private boolean needsGeneration(ChunkKey chunk) {
        ServerLevel level = levels.get(chunk.dimension());
        return level != null && !level.getChunkSource().hasChunk(chunk.x(), chunk.z())
                && level.getWorldBorder().isWithinBounds(new ChunkPos(chunk.x(), chunk.z()));
    }
}
