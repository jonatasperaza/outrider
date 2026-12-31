package io.github.jonatasperaza.outrider.game;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

/** The map item behind {@link ConeMap}. Locked, so the game does not draw terrain over it. */
record DebugMap(int id) {
    private static final String ID_TAG = "map";

    static DebugMap create(ServerLevel level) {
        return new DebugMap(level.getFreeMapId());
    }

    void give(ServerPlayer player, String name) {
        ServerLevel level = (ServerLevel) player.level();
        level.setMapData(MapItem.makeKey(id), MapItemSavedData.createForClient((byte) 0, true, level.dimension()));
        ItemStack stack = new ItemStack(Items.FILLED_MAP);
        stack.getOrCreateTag().putInt(ID_TAG, id);
        stack.setHoverName(Component.literal(name));
        player.getInventory().add(stack);
    }

    boolean is(ItemStack stack) {
        return stack.is(Items.FILLED_MAP) && Integer.valueOf(id).equals(MapItem.getMapId(stack));
    }

    MapItemSavedData data(ServerLevel level) {
        return level.getMapData(MapItem.makeKey(id));
    }
}
