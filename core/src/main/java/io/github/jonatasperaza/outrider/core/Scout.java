package io.github.jonatasperaza.outrider.core;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/** Suggests chunks for one player: the way ahead while they travel, their surroundings otherwise. */
final class Scout {
    private static final long REPLAN_MILLIS = 1000;
    /** Chunks coming into view sooner than this would arrive late anyway, and chasing them delays all the others. */
    private static final double MIN_LEAD_SECONDS = 2;

    private final Settings settings;
    private final Motion motion = new Motion();
    private final Heading heading = new Heading();
    private final IdleArea surroundings;
    /** Where the player was when {@link #ahead} was last worked out. Null while they are not travelling. */
    private PlayerView planned;
    private Route route;
    private Deque<ChunkKey> ahead = new ArrayDeque<>();
    private long nextPlan = Long.MIN_VALUE;

    Scout(Settings settings) {
        this.settings = settings;
        this.surroundings = new IdleArea(settings.idleRadius());
    }

    void follow(PlayerView player, long now) {
        motion.moveTo(now, player.dimension(), player.x(), player.z());
        heading.follow(player);
        if (!isTravelling()) {
            planned = null;
            ahead.clear();
            nextPlan = now;
            surroundings.follow(player, heading);
        } else if (now >= nextPlan) {
            nextPlan = now + REPLAN_MILLIS;
            planned = player;
            route = Route.of(motion);
            ahead = new ArrayDeque<>(TravelCone.chunksAhead(player, route, settings, MIN_LEAD_SECONDS));
        }
    }

    boolean isTravelling() {
        return motion.speed() >= settings.travelSpeed();
    }

    Plan plan() {
        return new Plan(motion.speed(),
                planned == null ? List.of() : TravelCone.chunksAhead(planned, route, settings, 0));
    }

    /** Null when there is nothing left to suggest for now. */
    ChunkKey next() {
        return isTravelling() ? ahead.poll() : surroundings.next();
    }
}
