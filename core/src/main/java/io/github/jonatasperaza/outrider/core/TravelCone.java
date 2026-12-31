package io.github.jonatasperaza.outrider.core;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The chunks a travelling player is about to see. As wide as their view up close, a narrow corridor at the far end, and
 * bent along their {@link Route}. The next few seconds come first, then the far end. Within each the corridor goes
 * before the sides, so when the generator falls behind the sides are what gets dropped.
 *
 * <p>Leaves out the chunks that come into view within {@code leadSeconds}.
 */
final class TravelCone {
    private static final int BLOCKS_PER_CHUNK = 16;
    private static final double MAX_LENGTH = 96;
    /** Further ahead than this a route is mostly a guess. */
    private static final double SURE_SECONDS = 8;
    /** In chunks. Small enough to touch every chunk of a slanted or bent strip. */
    private static final double STEP = 0.5;

    private TravelCone() {
    }

    static List<ChunkKey> chunksAhead(PlayerView player, Route route, Settings settings, double leadSeconds) {
        int view = player.viewDistance();
        double length = Math.min(route.speed() * settings.lookAheadSeconds() / BLOCKS_PER_CHUNK, MAX_LENGTH);
        double reach = view + length;
        double nearest = view + Math.min(route.speed() * leadSeconds / BLOCKS_PER_CHUNK, length / 2);

        double sure = view + route.speed() * SURE_SECONDS / BLOCKS_PER_CHUNK;

        Set<ChunkKey> corridor = new LinkedHashSet<>();
        Set<ChunkKey> sides = new LinkedHashSet<>();
        Set<ChunkKey> chunks = new LinkedHashSet<>();
        double x = player.x() / BLOCKS_PER_CHUNK;
        double z = player.z() / BLOCKS_PER_CHUNK;
        for (double ahead = STEP; ahead <= reach; ahead += STEP) {
            double angle = route.angleAfter(ahead * BLOCKS_PER_CHUNK);
            double forwardX = Math.cos(angle);
            double forwardZ = Math.sin(angle);
            x += forwardX * STEP;
            z += forwardZ * STEP;
            if (ahead <= nearest) {
                continue;
            }
            if (ahead > sure && chunks.isEmpty()) {
                chunks.addAll(corridor);
                chunks.addAll(sides);
                corridor.clear();
                sides.clear();
            }
            double progress = (ahead - nearest) / (reach - nearest);
            double halfWidth = view - (view - settings.corridorHalfWidth()) * progress;
            for (double aside = 0; aside <= halfWidth; aside += STEP) {
                Set<ChunkKey> strip = aside <= settings.corridorHalfWidth() ? corridor : sides;
                addUnseen(strip, player, x - forwardZ * aside, z + forwardX * aside);
                addUnseen(strip, player, x + forwardZ * aside, z - forwardX * aside);
            }
        }
        chunks.addAll(corridor);
        chunks.addAll(sides);
        return List.copyOf(chunks);
    }

    private static void addUnseen(Set<ChunkKey> strip, PlayerView player, double x, double z) {
        int chunkX = (int) Math.floor(x);
        int chunkZ = (int) Math.floor(z);
        int distanceX = Math.abs(chunkX - (int) Math.floor(player.x() / BLOCKS_PER_CHUNK));
        int distanceZ = Math.abs(chunkZ - (int) Math.floor(player.z() / BLOCKS_PER_CHUNK));
        if (Math.max(distanceX, distanceZ) > player.viewDistance()) {
            strip.add(new ChunkKey(player.dimension(), chunkX, chunkZ));
        }
    }
}
