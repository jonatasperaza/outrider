package io.github.jonatasperaza.outrider.game;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;

/** Wires the pieces together. One {@link OutriderSession} lives for as long as a server runs. */
@Mod(OutriderMod.ID)
public final class OutriderMod {
    public static final String ID = "outrider";

    private OutriderSession session;

    public OutriderMod() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, OutriderConfig.SPEC);
        MinecraftForge.EVENT_BUS.addListener(this::onStarted);
        MinecraftForge.EVENT_BUS.addListener(this::onStopping);
        MinecraftForge.EVENT_BUS.addListener(this::onTick);
        MinecraftForge.EVENT_BUS.addListener(this::onRegisterCommands);
    }

    static boolean isLoaded(String mod) {
        return ModList.get().isLoaded(mod);
    }

    private void onStarted(ServerStartedEvent event) {
        session = new OutriderSession(event.getServer());
    }

    private void onStopping(ServerStoppingEvent event) {
        session = null;
    }

    private void onTick(TickEvent.ServerTickEvent event) {
        if (session != null && event.phase == TickEvent.Phase.END) {
            session.tick();
        }
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        OutriderCommand.register(event.getDispatcher(), () -> session);
    }
}
