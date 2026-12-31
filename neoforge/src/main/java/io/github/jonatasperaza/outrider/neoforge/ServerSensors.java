package io.github.jonatasperaza.outrider.neoforge;

import io.github.jonatasperaza.outrider.core.PlayerView;
import io.github.jonatasperaza.outrider.core.ServerView;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryPoolMXBean;
import java.lang.management.MemoryType;
import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Reads tick times, memory and player positions. */
final class ServerSensors {
    private static final double NANOS_PER_MILLI = 1_000_000;

    private final MinecraftServer server;
    private final List<MemoryPoolMXBean> heapPools = ManagementFactory.getMemoryPoolMXBeans().stream()
            .filter(pool -> pool.getType() == MemoryType.HEAP && pool.getCollectionUsage() != null)
            .toList();
    private long lastTick = System.nanoTime();

    ServerSensors(MinecraftServer server) {
        this.server = server;
    }

    /** Call once per tick: the gap since the previous call is how freezes are noticed, including collector pauses. */
    ServerView read() {
        long now = System.nanoTime();
        double gap = (now - lastTick) / NANOS_PER_MILLI;
        lastTick = now;
        int viewDistance = server.getPlayerList().getViewDistance();
        List<PlayerView> players = server.getPlayerList().getPlayers().stream()
                .filter(player -> !player.isSpectator())
                .map(player -> view(player, viewDistance))
                .toList();
        return new ServerView((long) (now / NANOS_PER_MILLI), server.getAverageTickTimeNanos() / NANOS_PER_MILLI, gap,
                heapAfterGc(), players);
    }

    private static PlayerView view(ServerPlayer player, int viewDistance) {
        String dimension = player.level().dimension().identifier().toString();
        return new PlayerView(player.getUUID(), dimension, player.getX(), player.getZ(), viewDistance);
    }

    private double heapAfterGc() {
        long used = heapPools.stream().mapToLong(pool -> pool.getCollectionUsage().getUsed()).sum();
        return used / (double) Runtime.getRuntime().maxMemory();
    }
}
