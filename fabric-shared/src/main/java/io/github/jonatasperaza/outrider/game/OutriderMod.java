package io.github.jonatasperaza.outrider.game;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;

/** Wires the pieces together. One {@link OutriderSession} lives for as long as a server runs. */
public final class OutriderMod implements ModInitializer {
    public static final String ID = "outrider";

    private OutriderSession session;

    @Override
    public void onInitialize() {
        OutriderConfig.load(FabricLoader.getInstance().getConfigDir().resolve(ID + ".properties"));
        ServerLifecycleEvents.SERVER_STARTED.register(server -> session = new OutriderSession(server));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> session = null);
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (session != null) {
                session.tick();
            }
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) ->
                OutriderCommand.register(dispatcher, () -> session));
    }

    static boolean isLoaded(String mod) {
        return FabricLoader.getInstance().isModLoaded(mod);
    }
}
