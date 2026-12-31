package io.github.jonatasperaza.outrider.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class ChoiceTest {
    private final Simulation server = new Simulation().unlimited();

    @Test
    void aTravellerGetsTheChunksAhead() {
        Simulation.Walker walker = server.player(20, 0);
        server.run(10);
        server.requested.clear();
        server.run(10);
        assertFalse(server.requested.isEmpty());
        int behind = walker.chunkX() - 13;
        assertTrue(server.requested.stream().allMatch(chunk -> chunk.x() > behind + Simulation.VIEW), "asked for chunks behind");
    }

    @Test
    void looksThirtySecondsPastTheViewDistance() {
        Simulation.Walker walker = server.player(20, 0);
        server.run(60);
        int farthest = server.requested.stream().mapToInt(ChunkKey::x).max().orElseThrow();
        assertEquals(walker.chunkX() + Simulation.VIEW + 20 * 30 / 16, farthest, 2);
    }

    @Test
    void theConeFollowsADiagonal() {
        Simulation.Walker walker = server.player(-15, 15);
        server.run(60);
        int ahead = 20;
        assertTrue(server.generated.contains(
                new ChunkKey(Simulation.OVERWORLD, walker.chunkX() - ahead, walker.chunkZ() + ahead)));
    }

    @Test
    void theConeNarrowsWithDistance() {
        Simulation.Walker walker = server.player(20, 0);
        server.run(12);
        int far = walker.chunkX() + Simulation.VIEW + 34;
        int widest = server.requested.stream().filter(chunk -> chunk.x() >= far)
                .mapToInt(chunk -> Math.abs(chunk.z() - walker.chunkZ())).max().orElseThrow();
        assertTrue(widest <= 5, "far end is " + widest + " chunks to the side");
    }

    @Test
    void walkingInCirclesIsNotTravelling() {
        Simulation.Walker walker = server.player(0, 0);
        walker.wobble = seconds -> 12 * Math.sin(seconds * 2 * Math.PI / 2.5);
        server.run(30);
        assertTrue(server.requested.stream().allMatch(chunk -> distance(chunk, walker) <= Settings.defaults().idleRadius()));
    }

    @Test
    void aTeleportIsNotTravelling() {
        Simulation.Walker walker = server.player(0, 0);
        server.tickMillis = 32;
        server.run(10);
        walker.x += 3000;
        server.run(10);
        assertTrue(server.requested.isEmpty());
    }

    @Test
    void neverAsksTwiceForTheSameChunk() {
        server.player(20, 0);
        server.player(20, 0);
        server.generatorSpeed = 5;
        server.run(60);
        assertFalse(server.requested.isEmpty());
        assertEquals(new HashSet<>(server.requested).size(), server.requested.size());
    }

    /** Finished chunks reach the disk later, so the world may still report them as missing. */
    @Test
    void remembersFinishedChunksTheWorldDoesNotShowYet() {
        Outrider outrider = new Outrider(Settings.defaults(), chunk -> true);
        List<ChunkKey> requested = new ArrayList<>();
        for (int tick = 0; tick < 200; tick++) {
            List<ChunkKey> next = outrider.next(new ServerView(tick * 50L, 20, 20, 0.5, 0,
                    List.of(new PlayerView(new UUID(0, 0), Simulation.OVERWORLD, tick, 0, Simulation.VIEW, true))));
            next.forEach(outrider::finished);
            requested.addAll(next);
        }
        assertFalse(requested.isEmpty());
        assertEquals(new HashSet<>(requested).size(), requested.size());
    }

    @Test
    void idleServersFillTheAreaAroundPlayersNearestFirst() {
        Simulation.Walker walker = server.player(0, 0);
        server.run(20);
        assertFalse(server.requested.isEmpty());
        List<Integer> rings = server.requested.stream().map(chunk -> distance(chunk, walker)).toList();
        List<Integer> closeUp = rings.stream().takeWhile(ring -> ring < 20).toList();
        assertEquals(closeUp.stream().sorted().toList(), closeUp);
        assertEquals(19, closeUp.getLast());
        assertEquals(Simulation.VIEW + 1, rings.getFirst());
        int farthest = 0;
        for (int ring : rings) {
            farthest = Math.max(farthest, ring);
            assertTrue(ring > farthest - 4, "ring " + ring + " after " + farthest);
        }
    }

    /**
     * A chunk needs its neighbours half done. The game puts those away after a few seconds and has to read them back
     * when the next one needs them, which took a sixth of the generator's time around a large area.
     */
    @Test
    void idleWorkComesBackBeforeItsNeighboursArePutAway() {
        server.player(0, 0);
        server.outrider.use(Settings.defaults().withIdleRadius(48));
        server.run(600);
        int chunksInFiveSeconds = 180;
        Map<ChunkKey, Integer> lastUse = new HashMap<>();
        int readBack = 0;
        for (int i = 0; i < server.requested.size(); i++) {
            ChunkKey chunk = server.requested.get(i);
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    Integer before = lastUse.put(new ChunkKey(chunk.dimension(), chunk.x() + x, chunk.z() + z), i);
                    readBack += before != null && i - before > chunksInFiveSeconds ? 1 : 0;
                }
            }
        }
        double perChunk = readBack / (double) server.requested.size();
        assertTrue(perChunk < 0.5, "neighbours read back per chunk: " + perChunk);
    }

    @Test
    void idleWorkStopsAtItsRadius() {
        Simulation.Walker walker = server.player(0, 0);
        server.run(400);
        int side = 2 * 32 + 1;
        int viewSide = 2 * Simulation.VIEW + 1;
        assertEquals(side * side - viewSide * viewSide, server.requested.size());
        assertTrue(server.requested.stream().allMatch(chunk -> distance(chunk, walker) <= 32));
    }

    /** Someone who stops on the way usually goes on in the same direction. */
    @Test
    void idleWorkReachesFurtherAlongTheRouteThatLedThere() {
        Simulation.Walker walker = arrivesFromTheWest();
        server.run(180);
        assertTrue(reach(walker, 1) >= reach(walker, -1) + 5, reach(walker, 1) + " ahead, " + reach(walker, -1) + " behind");
        assertTrue(reach(walker, -1) > Simulation.VIEW, "never leaves the way back bare");
    }

    @Test
    void walkingAroundAHomeKeepsIdleWorkEven() {
        server.generatorSpeed = 5;
        Simulation.Walker walker = server.player(3, 0);
        walker.turnRate = 0.5;
        server.run(180);
        assertEquals(reach(walker, 1), reach(walker, -1), 2);
    }

    @Test
    void idleWorkStillFillsTheWholeRadiusAfterATrip() {
        Simulation.Walker walker = arrivesFromTheWest();
        server.generatorSpeed = 1000;
        server.run(400);
        int west = walker.chunkX() - 32;
        for (int x = west; x <= west + 64; x++) {
            for (int z = walker.chunkZ() - 32; z <= walker.chunkZ() + 32; z++) {
                boolean inView = distance(new ChunkKey(Simulation.OVERWORLD, x, z), walker) <= Simulation.VIEW;
                assertTrue(inView || server.generated.contains(new ChunkKey(Simulation.OVERWORLD, x, z)));
            }
        }
    }

    private Simulation.Walker arrivesFromTheWest() {
        Simulation.Walker walker = server.player(10, 0);
        server.heap = 0.95;
        server.run(90);
        walker.speedX = 0;
        server.run(10);
        assertTrue(server.requested.isEmpty(), "a full heap keeps the trip itself from generating anything");
        server.heap = 0.5;
        server.generatorSpeed = 5;
        return walker;
    }

    /** How many chunks idle work got to on one side, straight along x. */
    private int reach(Simulation.Walker walker, int side) {
        return server.requested.stream().filter(chunk -> Math.abs(chunk.z() - walker.chunkZ()) <= 2)
                .mapToInt(chunk -> (chunk.x() - walker.chunkX()) * side).max().orElseThrow();
    }

    @Test
    void theIdleRadiusCanChangeWhileRunning() {
        Simulation.Walker walker = server.player(0, 0);
        server.outrider.use(Settings.defaults().withIdleRadius(10));
        server.run(60);
        assertEquals(10, server.requested.stream().mapToInt(chunk -> distance(chunk, walker)).max().orElseThrow());
        server.requested.clear();
        server.outrider.use(Settings.defaults().withIdleRadius(12));
        server.run(60);
        assertEquals(Set.of(11, 12), server.requested.stream().map(chunk -> distance(chunk, walker))
                .collect(Collectors.toSet()));
    }

    @Test
    void anIdleRadiusOfZeroTurnsIdleWorkOff() {
        server.player(0, 0);
        server.outrider.use(Settings.defaults().withIdleRadius(0));
        server.run(20);
        assertTrue(server.requested.isEmpty());
    }

    @Test
    void idleWorkUsesFewChunksAtOnce() {
        server.generatorSpeed = 0;
        server.player(0, 0);
        server.run(60);
        assertEquals(4, server.inFlight());
    }

    @Test
    void idleWorkTakesMoreChunksAtOnceOnAFastGenerator() {
        server.player(0, 0);
        server.generatorSpeed = 60;
        server.run(30);
        assertEquals(16, inFlightOnceTheGeneratorStops());
    }

    /** Someone may set off at any time, and whatever is in flight then delays the chunks they need. */
    @Test
    void idleWorkStaysSmallOnASlowGenerator() {
        server.player(0, 0);
        server.generatorSpeed = 5;
        server.run(30);
        assertEquals(4, inFlightOnceTheGeneratorStops());
    }

    @Test
    void idleWorkShrinksWhenTheGeneratorSlowsDown() {
        server.player(0, 0);
        server.generatorSpeed = 60;
        server.run(20);
        server.generatorSpeed = 5;
        server.run(20);
        assertEquals(4, inFlightOnceTheGeneratorStops());
    }

    private int inFlightOnceTheGeneratorStops() {
        server.generatorSpeed = 0;
        server.run(0.1);
        return server.inFlight();
    }

    @Test
    void idleWorkNeedsARelaxedServer() {
        server.tickMillis = 32;
        server.player(0, 0);
        server.run(30);
        assertTrue(server.requested.isEmpty());
    }

    @Test
    void travellersComeBeforeIdlePlayers() {
        Simulation.Walker idle = server.player(0, 0);
        idle.z = 100_000;
        server.player(20, 0);
        server.run(10);
        server.requested.clear();
        server.run(20);
        assertFalse(server.requested.isEmpty());
        assertTrue(server.requested.stream().allMatch(chunk -> chunk.z() < 1000));
    }

    @Test
    void travellersShareTheGenerator() {
        server.generatorSpeed = 10;
        server.player(33, 0);
        server.player(5, 0).z = 100_000;
        server.run(40);
        long far = server.requested.stream().filter(chunk -> chunk.z() > 1000).count();
        assertEquals(0.5, far / (double) server.requested.size(), 0.1);
    }

    @Test
    void travellersShareChunksAskedForInTheSameTick() {
        server.generatorSpeed = 0;
        server.tickMillis = 32;
        server.player(20, 0);
        server.player(20, 0).z = 100_000;
        server.run(5.05);
        long far = server.requested.stream().filter(chunk -> chunk.z() > 1000).count();
        assertTrue(server.requested.size() >= 4);
        assertEquals(server.requested.size() / 2.0, far, 0.5);
    }

    @Test
    void eachDimensionIsSeparate() {
        server.player(20, 0).dimension = "minecraft:the_nether";
        server.run(20);
        assertFalse(server.requested.isEmpty());
        assertTrue(server.requested.stream().allMatch(chunk -> chunk.dimension().equals("minecraft:the_nether")));
    }

    private static int distance(ChunkKey chunk, Simulation.Walker walker) {
        return Math.max(Math.abs(chunk.x() - walker.chunkX()), Math.abs(chunk.z() - walker.chunkZ()));
    }
}
