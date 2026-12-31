package io.github.jonatasperaza.outrider.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StatusTest {
    private final Simulation server = new Simulation();

    @Test
    void reportsWorkInProgress() {
        server.player(20, 0);
        server.player(0, 0);
        server.run(10);
        server.generatorSpeed = 1;
        server.run(5);
        Status status = server.outrider.status();
        assertEquals(1, status.travellers());
        assertEquals(server.inFlight(), status.inFlight());
        assertEquals(server.generated.size(), status.finished());
        assertEquals(Status.Brake.NONE, status.brake());
    }

    @Test
    void tellsHowOftenTravellersSeeEverything() {
        Simulation.Walker walker = server.player(20, 0);
        server.player(0, 0).viewLoaded = false;
        server.run(4);
        assertTrue(Double.isNaN(server.outrider.status().fullViewShare()), "nobody has travelled yet");
        server.run(4);
        double before = server.outrider.status().fullViewShare();
        assertEquals(1, before, "people who stay in one place don't count");
        walker.viewLoaded = false;
        server.run(20);
        walker.viewLoaded = true;
        server.run(17);
        assertEquals(0.5, server.outrider.status().fullViewShare(), 0.03);
    }

    @Test
    void namesTheBrake() {
        server.tickMillis = 48;
        server.run(1);
        assertEquals(Status.Brake.LONG_TICKS, server.outrider.status().brake());
        server.worstTickMillis = 3000;
        server.run(0.05);
        assertEquals(Status.Brake.FREEZE, server.outrider.status().brake());
        assertEquals(0, server.outrider.status().limit());
        server.heap = 0.95;
        server.run(0.05);
        assertEquals(Status.Brake.MEMORY, server.outrider.status().brake());
    }

    @Test
    void saysWhenItWaitsForChunksInSomeonesView() {
        Simulation.Walker walker = server.player(0, 0);
        server.run(5);
        assertEquals(Status.Brake.NONE, server.outrider.status().brake());
        walker.viewLoaded = false;
        server.run(1);
        assertEquals(Status.Brake.VIEW, server.outrider.status().brake());
        walker.viewLoaded = true;
        server.run(1);
        assertEquals(Status.Brake.NONE, server.outrider.status().brake());
    }

    @Test
    void saysWhenItWaitsForTheDisk() {
        server.player(0, 0);
        server.unsavedChunks = 500;
        server.run(1);
        assertEquals(Status.Brake.DISK, server.outrider.status().brake());
        assertEquals(0, server.outrider.status().limit());
    }

    @Test
    void aMemoryShortageMattersMoreThanAMissingView() {
        server.player(0, 0).viewLoaded = false;
        server.heap = 0.95;
        server.run(5);
        assertEquals(Status.Brake.MEMORY, server.outrider.status().brake());
    }
}
