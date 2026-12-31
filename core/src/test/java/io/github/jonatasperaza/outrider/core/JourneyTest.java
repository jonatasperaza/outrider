package io.github.jonatasperaza.outrider.core;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The targets from the design, with generator speeds measured on the real server. */
class JourneyTest {
    @Test
    void aRunnerFindsTheTerrainReady() {
        assertTrue(readyOnArrival(1, 5.6, 15, Simulation.VIEW) >= 0.95);
    }

    @Test
    void anElytraFlightHasAFiveChunkCorridorReady() {
        assertTrue(readyOnArrival(1, 33, 22, 2) >= 0.99);
    }

    /** Four corridors need about 41 chunks per second. Falling behind must cost some chunks, not all of them. */
    @Test
    void anOverloadedGeneratorStillKeepsMostOfFourCorridorsReady() {
        assertTrue(readyOnArrival(4, 33, 36, 2) >= 0.75);
    }

    /** Share of the chunks within {@code halfWidth} of each path that existed when they came into view. */
    private static double readyOnArrival(int players, double speed, double chunksPerSecond, int halfWidth) {
        Simulation server = new Simulation();
        server.generatorSpeed = chunksPerSecond;
        for (int i = 0; i < players; i++) {
            server.player(speed, 0).z = i * 10_000;
        }
        server.run(60);
        Set<ChunkKey> seen = new HashSet<>();
        int[] ready = {0};
        server.run(180, () -> {
            for (Simulation.Walker walker : server.walkers) {
                for (int side = -halfWidth; side <= halfWidth; side++) {
                    ChunkKey chunk = new ChunkKey(Simulation.OVERWORLD, walker.chunkX() + Simulation.VIEW,
                            walker.chunkZ() + side);
                    if (seen.add(chunk) && server.generated.contains(chunk)) {
                        ready[0]++;
                    }
                }
            }
        });
        return ready[0] / (double) seen.size();
    }
}
