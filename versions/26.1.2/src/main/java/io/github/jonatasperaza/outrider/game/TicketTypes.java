package io.github.jonatasperaza.outrider.game;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.TicketType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

final class TicketTypes {
    private static final DeferredRegister<TicketType> TICKET_TYPES =
            DeferredRegister.create(Registries.TICKET_TYPE, OutriderMod.ID);
    static final DeferredHolder<TicketType, TicketType> AHEAD =
            TICKET_TYPES.register("ahead", () -> new TicketType(TicketType.NO_TIMEOUT, TicketType.FLAG_LOADING));

    private TicketTypes() {
    }

    static void register(IEventBus modBus) {
        TICKET_TYPES.register(modBus);
    }
}
