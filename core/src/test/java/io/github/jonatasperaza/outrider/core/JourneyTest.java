package io.github.jonatasperaza.outrider.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** What players see, with Outrider and the game sharing one generator. */
class JourneyTest {
    @Test
    void aRunnerFindsTheTerrainReady() {
        assertTrue(readyOnArrival(5.6, 15) >= 0.95);
    }

    @Test
    void anElytraFlightFindsTheTerrainReadyWhenTheGeneratorCanKeepUp() {
        assertTrue(readyOnArrival(33, 60) >= 0.95);
    }

    /** The view needs about 35 chunks per second, so there is nothing to spare for chunks further away. */
    @Test
    void anOverloadedGeneratorOnlyWorksOnWhatPlayersSee() {
        assertEquals(visible(false, 1, 15), visible(true, 1, 15), 0.01);
        assertEquals(visible(false, 4, 36), visible(true, 4, 36), 0.01);
    }

    /** Someone's half-loaded view matters more than terrain ahead of somebody else. */
    @Test
    void waitsForEveryView() {
        Simulation server = new Simulation();
        server.player(20, 0);
        server.player(0, 0).viewLoaded = false;
        server.run(10);
        assertTrue(server.requested.isEmpty());
    }

    /** Average share of the players' views that is loaded during an elytra flight. */
    private static double visible(boolean outrider, int players, double chunksPerSecond) {
        Simulation server = server(outrider, chunksPerSecond);
        for (int i = 0; i < players; i++) {
            server.player(33, 0).z = i * 10_000;
        }
        double[] missing = {0, 0};
        server.run(60, () -> server.walkers.forEach(walker -> {
            missing[0] += server.missing(walker).size();
            missing[1]++;
        }));
        int side = 2 * Simulation.VIEW + 1;
        return 1 - missing[0] / missing[1] / (side * side);
    }

    /** Share of the chunks that existed when they came into view. */
    private static double readyOnArrival(double speed, double chunksPerSecond) {
        Simulation server = server(true, chunksPerSecond);
        Simulation.Walker walker = server.player(speed, 0);
        server.run(60);
        Set<ChunkKey> seen = new HashSet<>();
        int[] ready = {0};
        server.run(60, () -> {
            for (int side = -Simulation.VIEW; side <= Simulation.VIEW; side++) {
                ChunkKey chunk = new ChunkKey(Simulation.OVERWORLD, walker.chunkX() + Simulation.VIEW,
                        walker.chunkZ() + side);
                if (seen.add(chunk) && server.generated.contains(chunk)) {
                    ready[0]++;
                }
            }
        });
        return ready[0] / (double) seen.size();
    }

    private static Simulation server(boolean outrider, double chunksPerSecond) {
        Simulation server = new Simulation();
        server.outriderEnabled = outrider;
        server.gameLoadsViews = true;
        server.generatorSpeed = chunksPerSecond;
        return server;
    }
}
