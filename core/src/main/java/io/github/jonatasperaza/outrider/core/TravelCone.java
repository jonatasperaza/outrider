package io.github.jonatasperaza.outrider.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The chunks a travelling player is about to see. As wide as their view up close, a narrow corridor at the far end.
 * The corridor comes first, so when the generator falls behind the sides are what gets dropped.
 */
final class TravelCone {
    private static final int BLOCKS_PER_CHUNK = 16;
    private static final double MAX_LENGTH = 96;
    /** Chunks coming into view sooner than this would arrive late anyway, and chasing them delays all the others. */
    private static final double MIN_LEAD_SECONDS = 2;

    private TravelCone() {
    }

    static List<ChunkKey> chunksAhead(PlayerView player, Motion motion, Settings settings) {
        double speed = motion.speed();
        double forwardX = motion.velocityX() / speed;
        double forwardZ = motion.velocityZ() / speed;
        int playerX = (int) Math.floor(player.x() / BLOCKS_PER_CHUNK);
        int playerZ = (int) Math.floor(player.z() / BLOCKS_PER_CHUNK);
        int view = player.viewDistance();
        double length = Math.min(speed * settings.lookAheadSeconds() / BLOCKS_PER_CHUNK, MAX_LENGTH);
        double reach = view + length;
        double nearest = view + Math.min(speed * MIN_LEAD_SECONDS / BLOCKS_PER_CHUNK, length / 2);

        List<Candidate> candidates = new ArrayList<>();
        int range = (int) Math.ceil(reach);
        for (int offsetX = -range; offsetX <= range; offsetX++) {
            for (int offsetZ = -range; offsetZ <= range; offsetZ++) {
                double ahead = offsetX * forwardX + offsetZ * forwardZ;
                double aside = Math.abs(offsetX * forwardZ - offsetZ * forwardX);
                double progress = Math.clamp((ahead - nearest) / (reach - nearest), 0, 1);
                double halfWidth = view + 0.5 - (view - settings.corridorHalfWidth()) * progress;
                if (ahead > nearest && ahead <= reach && aside <= halfWidth) {
                    boolean corridor = aside <= settings.corridorHalfWidth() + 0.5;
                    ChunkKey chunk = new ChunkKey(player.dimension(), playerX + offsetX, playerZ + offsetZ);
                    candidates.add(new Candidate(chunk, corridor, ahead));
                }
            }
        }
        candidates.sort(Comparator.comparing(Candidate::corridor).reversed().thenComparingDouble(Candidate::ahead));
        return candidates.stream().map(Candidate::chunk).toList();
    }

    private record Candidate(ChunkKey chunk, boolean corridor, double ahead) {
    }
}
