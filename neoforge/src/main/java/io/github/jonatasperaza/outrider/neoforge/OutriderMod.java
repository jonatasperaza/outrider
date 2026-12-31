package io.github.jonatasperaza.outrider.neoforge;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Wires the pieces together. One {@link OutriderSession} lives for as long as a server runs. */
@Mod(OutriderMod.ID)
public final class OutriderMod {
    public static final String ID = "outrider";

    private OutriderSession session;

    public OutriderMod(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, OutriderConfig.SPEC);
        ChunkRequests.TICKET_TYPES.register(modBus);
        NeoForge.EVENT_BUS.addListener(this::onStarted);
        NeoForge.EVENT_BUS.addListener(this::onStopping);
        NeoForge.EVENT_BUS.addListener(this::onTick);
        NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);
    }

    private void onStarted(ServerStartedEvent event) {
        session = new OutriderSession(event.getServer());
    }

    private void onStopping(ServerStoppingEvent event) {
        session = null;
    }

    private void onTick(ServerTickEvent.Post event) {
        if (session != null) {
            session.tick();
        }
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        OutriderCommand.register(event.getDispatcher(), () -> session);
    }
}
