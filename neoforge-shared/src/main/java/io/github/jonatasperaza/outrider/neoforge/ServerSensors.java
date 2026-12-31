package io.github.jonatasperaza.outrider.neoforge;

import io.github.jonatasperaza.outrider.core.PlayerView;
import io.github.jonatasperaza.outrider.core.ServerView;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryPoolMXBean;
import java.lang.management.MemoryType;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.SectionPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.chunk.storage.IOWorker;

/** Reads tick times, memory, unsaved chunks and player positions. */
final class ServerSensors {
    private static final double NANOS_PER_MILLI = 1_000_000;
    /** Looking at every chunk around every player adds up on big servers. */
    private static final int VIEW_CHECK_TICKS = 4;

    private final MinecraftServer server;
    private final List<MemoryPoolMXBean> heapPools = ManagementFactory.getMemoryPoolMXBeans().stream()
            .filter(pool -> pool.getType() == MemoryType.HEAP && pool.getCollectionUsage() != null)
            .toList();
    private final Set<UUID> waitingForChunks = new HashSet<>();
    private long lastTick = System.nanoTime();
    private int ticks;

    ServerSensors(MinecraftServer server) {
        this.server = server;
    }

    /** Call once per tick: the gap since the previous call is how freezes are noticed, including collector pauses. */
    ServerView read() {
        long now = System.nanoTime();
        double gap = (now - lastTick) / NANOS_PER_MILLI;
        lastTick = now;
        int viewDistance = server.getPlayerList().getViewDistance();
        if (ticks++ % VIEW_CHECK_TICKS == 0) {
            checkViews(viewDistance);
        }
        List<PlayerView> players = server.getPlayerList().getPlayers().stream()
                .filter(player -> !player.isSpectator())
                .map(player -> view(player, viewDistance))
                .toList();
        return new ServerView((long) (now / NANOS_PER_MILLI), server.getAverageTickTimeNanos() / NANOS_PER_MILLI, gap,
                heapAfterGc(), unsavedChunks(), players);
    }

    private void checkViews(int viewDistance) {
        waitingForChunks.clear();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!isViewLoaded(player, viewDistance)) {
                waitingForChunks.add(player.getUUID());
            }
        }
    }

    private static boolean isViewLoaded(ServerPlayer player, int viewDistance) {
        ServerChunkCache chunks = ((ServerLevel) player.level()).getChunkSource();
        int centerX = SectionPos.blockToSectionCoord(player.getBlockX());
        int centerZ = SectionPos.blockToSectionCoord(player.getBlockZ());
        for (int x = centerX - viewDistance; x <= centerX + viewDistance; x++) {
            for (int z = centerZ - viewDistance; z <= centerZ + viewDistance; z++) {
                if (!chunks.hasChunk(x, z)) {
                    return false;
                }
            }
        }
        return true;
    }

    private PlayerView view(ServerPlayer player, int viewDistance) {
        String dimension = GameVersion.dimensionOf(player.level());
        return new PlayerView(player.getUUID(), dimension, player.getX(), player.getZ(), viewDistance,
                !waitingForChunks.contains(player.getUUID()));
    }

    private double heapAfterGc() {
        long used = heapPools.stream().mapToLong(pool -> pool.getCollectionUsage().getUsed()).sum();
        return used / (double) Runtime.getRuntime().maxMemory();
    }

    /** Mods that replace the game's chunk storage bring their own way of keeping up, so they count as zero. */
    private int unsavedChunks() {
        int most = 0;
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getChunkSource().chunkScanner() instanceof IOWorker storage && storage.pendingWrites != null) {
                most = Math.max(most, storage.pendingWrites.size());
            }
        }
        return most;
    }
}
