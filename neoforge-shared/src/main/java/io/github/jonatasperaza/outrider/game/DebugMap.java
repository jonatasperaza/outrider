package io.github.jonatasperaza.outrider.game;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

/** The map item behind {@link ConeMap}. Locked, so the game does not draw terrain over it. */
record DebugMap(MapId id) {
    static DebugMap create(ServerLevel level) {
        return new DebugMap(level.getFreeMapId());
    }

    void give(ServerPlayer player, String name) {
        ServerLevel level = (ServerLevel) player.level();
        level.setMapData(id, MapItemSavedData.createForClient((byte) 0, true, level.dimension()));
        ItemStack stack = new ItemStack(Items.FILLED_MAP);
        stack.set(DataComponents.MAP_ID, id);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        player.getInventory().add(stack);
    }

    boolean is(ItemStack stack) {
        return id.equals(stack.get(DataComponents.MAP_ID));
    }

    MapItemSavedData data(ServerLevel level) {
        return level.getMapData(id);
    }
}
