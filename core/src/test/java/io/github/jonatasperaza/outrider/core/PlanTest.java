package io.github.jonatasperaza.outrider.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PlanTest {
    private final Simulation server = new Simulation();

    @Test
    void keepsShowingTheWholeConeWhileItIsBeingGenerated() {
        Simulation.Walker walker = server.unlimited().player(20, 0);
        server.run(20);
        Plan plan = server.outrider.planFor(walker.id);
        assertEquals(20, plan.speed(), 0.1);
        assertTrue(plan.ahead().size() > 200);
        assertEquals(Progress.FINISHED, server.outrider.progress(plan.ahead().get(plan.ahead().size() / 2)));
    }

    @Test
    void startsRightWhereTheViewEnds() {
        Simulation.Walker walker = server.unlimited().player(20, 0);
        server.run(20);
        int nearest = server.outrider.planFor(walker.id).ahead().stream().mapToInt(ChunkKey::x).min().orElseThrow();
        assertTrue(nearest - walker.chunkX() <= Simulation.VIEW + 1);
    }

    /** Real trails bend gently. Two and a half degrees per second is a wide elytra turn. */
    @Test
    void bendsWithTheRoute() {
        Simulation.Walker walker = server.unlimited().player(33, 0);
        walker.turnRate = Math.toRadians(2.5);
        server.run(20);
        Set<ChunkKey> plan = Set.copyOf(server.outrider.planFor(walker.id).ahead());
        server.run(10);
        assertTrue(plan.contains(new ChunkKey(Simulation.OVERWORLD, walker.chunkX(), walker.chunkZ())));
        double angle = Math.atan2(walker.speedZ, walker.speedX);
        ChunkKey ahead = new ChunkKey(Simulation.OVERWORLD, walker.chunkX() + (int) Math.round(8 * Math.cos(angle)),
                walker.chunkZ() + (int) Math.round(8 * Math.sin(angle)));
        assertTrue(plan.contains(ahead));
    }

    /** A bend leads into the sides, so close ones matter more than a corridor that may never be used. */
    @Test
    void theSidesNearbyComeBeforeTheFarCorridor() {
        Simulation.Walker walker = server.unlimited().player(20, 0);
        server.run(20);
        List<ChunkKey> plan = server.outrider.planFor(walker.id).ahead();
        ChunkKey nearSide = new ChunkKey(Simulation.OVERWORLD, walker.chunkX() + Simulation.VIEW + 3, walker.chunkZ() + 6);
        ChunkKey farAhead = new ChunkKey(Simulation.OVERWORLD, walker.chunkX() + Simulation.VIEW + 25, walker.chunkZ());
        assertTrue(plan.contains(nearSide) && plan.contains(farAhead));
        assertTrue(plan.indexOf(nearSide) < plan.indexOf(farAhead));
    }

    @Test
    void tellsChunksInFlightFromTheRest() {
        Simulation.Walker walker = server.player(20, 0);
        server.tickMillis = 40;
        server.run(8);
        Plan plan = server.outrider.planFor(walker.id);
        assertEquals(Progress.IN_FLIGHT, server.outrider.progress(server.requested.getFirst()));
        assertEquals(Progress.NOT_ASKED, server.outrider.progress(plan.ahead().getLast()));
    }

    @Test
    void isEmptyForPlayersWhoStayOrLeft() {
        Simulation.Walker walker = server.player(0, 0);
        server.run(10);
        assertTrue(server.outrider.planFor(walker.id).ahead().isEmpty());
        assertTrue(server.outrider.planFor(new UUID(9, 9)).ahead().isEmpty());
    }
}
