package io.github.jonatasperaza.outrider.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Chooses which chunks to generate before players reach them, and how many at a time.
 *
 * <p>Works only on what the game leaves over. While any player still waits for a chunk within their view it returns
 * nothing: both share one generator, so a chunk further away would delay one that is missing in front of somebody.
 *
 * <p>Call {@link #next} once per tick, start every chunk it returns and report each one to {@link #finished}, whether
 * it worked or not. Not thread-safe: use it from the server thread.
 */
public final class Outrider {
    /** Keeps a long walk over explored land from turning into thousands of lookups in one tick. */
    private static final int LOOKUPS_PER_TICK = 256;
    private static final int REMEMBERED_CHUNKS = 50_000;
    /** Idle work in flight. Whoever sets off meanwhile waits this long for the generator, so it stays short. */
    private static final double IDLE_BACKLOG_SECONDS = 0.5;

    private Settings settings;
    private final Terrain terrain;
    private Throttle throttle;
    private final Pace pace = new Pace();
    private final Map<UUID, Scout> scouts = new LinkedHashMap<>();
    private final Set<ChunkKey> inFlight = new HashSet<>();
    private final LinkedHashSet<ChunkKey> finished = new LinkedHashSet<>();
    private long finishedCount;
    private long travelTicks;
    private long fullViewTicks;
    private int limit;
    private boolean viewsLoaded = true;
    private int turn;

    public Outrider(Settings settings, Terrain terrain) {
        this.terrain = terrain;
        use(settings);
    }

    /** Takes effect on the next tick. Work already in flight goes on. */
    public void use(Settings settings) {
        this.settings = settings;
        throttle = new Throttle(settings);
        scouts.clear();
    }

    /** The chunks to start generating now, most urgent first. */
    public List<ChunkKey> next(ServerView server) {
        followPlayers(server);
        limit = throttle.limit(server);
        viewsLoaded = server.players().stream().allMatch(PlayerView::viewLoaded);
        if (!viewsLoaded) {
            return List.of();
        }
        List<Scout> travelling = scouts.values().stream().filter(Scout::isTravelling).toList();
        if (!travelling.isEmpty()) {
            return pick(travelling, limit);
        }
        if (server.averageTickMillis() < settings.idleBelowMillis()) {
            return pick(List.copyOf(scouts.values()), Math.min(limit, idleLimit(server.timeMillis())));
        }
        return List.of();
    }

    private int idleLimit(long now) {
        long backlog = Math.round(pace.chunksPerSecond(now) * IDLE_BACKLOG_SECONDS);
        return (int) Math.max(settings.minIdleLimit(), Math.min(backlog, settings.maxIdleLimit()));
    }

    public void finished(ChunkKey chunk) {
        pace.finishedOne();
        inFlight.remove(chunk);
        finishedCount++;
        finished.add(chunk);
        if (finished.size() > REMEMBERED_CHUNKS) {
            finished.remove(finished.iterator().next());
        }
    }

    public Status status() {
        int travellers = (int) scouts.values().stream().filter(Scout::isTravelling).count();
        return new Status(brake(), limit, inFlight.size(), finishedCount, travellers,
                travelTicks == 0 ? Double.NaN : fullViewTicks / (double) travelTicks);
    }

    private Status.Brake brake() {
        Status.Brake brake = throttle.brake();
        boolean running = brake == Status.Brake.NONE || brake == Status.Brake.LONG_TICKS;
        return running && !viewsLoaded ? Status.Brake.VIEW : brake;
    }

    public Plan planFor(UUID player) {
        Scout scout = scouts.get(player);
        return scout == null ? Plan.NONE : scout.plan();
    }

    public Progress progress(ChunkKey chunk) {
        if (inFlight.contains(chunk)) {
            return Progress.IN_FLIGHT;
        }
        return finished.contains(chunk) ? Progress.FINISHED : Progress.NOT_ASKED;
    }

    private void followPlayers(ServerView server) {
        scouts.keySet().retainAll(server.players().stream().map(PlayerView::id).collect(Collectors.toSet()));
        for (PlayerView player : server.players()) {
            Scout scout = scouts.computeIfAbsent(player.id(), id -> new Scout(settings));
            scout.follow(player, server.timeMillis());
            if (scout.isTravelling()) {
                travelTicks++;
                fullViewTicks += player.viewLoaded() ? 1 : 0;
            }
        }
    }

    /** Takes one chunk per scout in turns, so a fast player cannot use up everyone's share. */
    private List<ChunkKey> pick(List<Scout> candidates, int limit) {
        List<ChunkKey> picked = new ArrayList<>();
        Deque<Scout> queue = new ArrayDeque<>(candidates);
        for (int skipped = queue.isEmpty() ? 0 : turn % queue.size(); skipped > 0; skipped--) {
            queue.addLast(queue.removeFirst());
        }
        for (int lookups = 0; lookups < LOOKUPS_PER_TICK && inFlight.size() < limit && !queue.isEmpty(); lookups++) {
            Scout scout = queue.removeFirst();
            ChunkKey chunk = scout.next();
            if (chunk == null) {
                continue;
            }
            if (isWanted(chunk)) {
                inFlight.add(chunk);
                picked.add(chunk);
                turn++;
                queue.addLast(scout);
            } else {
                queue.addFirst(scout);
            }
        }
        return picked;
    }

    private boolean isWanted(ChunkKey chunk) {
        return !inFlight.contains(chunk) && !finished.contains(chunk) && terrain.needsGeneration(chunk);
    }
}
