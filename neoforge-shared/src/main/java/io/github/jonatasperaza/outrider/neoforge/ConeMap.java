package io.github.jonatasperaza.outrider.neoforge;

import io.github.jonatasperaza.outrider.core.ChunkKey;
import io.github.jonatasperaza.outrider.core.Outrider;
import io.github.jonatasperaza.outrider.core.Plan;
import io.github.jonatasperaza.outrider.core.Progress;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.SectionPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.MapColor.Brightness;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

/**
 * Debug view: a map item, north up, that shows what Outrider is doing around its holder. The cone lies past the view
 * distance, so it cannot be drawn in the world itself. Works on vanilla clients.
 */
final class ConeMap {
    private static final int SIZE = 128;
    private static final int REDRAW_TICKS = 10;
    private static final int IDLE_REACH = 31;
    private static final int REMEMBERED_CHUNKS = 20_000;
    private static final int MAX_PIXELS_PER_CHUNK = 4;

    private static final byte BACKGROUND = MapColor.COLOR_BLACK.getPackedId(Brightness.LOWEST);
    private static final byte IN_VIEW = MapColor.COLOR_LIGHT_GRAY.getPackedId(Brightness.LOW);
    private static final byte MISSING_IN_VIEW = MapColor.COLOR_BLUE.getPackedId(Brightness.NORMAL);
    private static final byte PLANNED = MapColor.COLOR_YELLOW.getPackedId(Brightness.HIGH);
    private static final byte IN_FLIGHT = MapColor.COLOR_RED.getPackedId(Brightness.HIGH);
    private static final byte FINISHED = MapColor.COLOR_LIGHT_GREEN.getPackedId(Brightness.NORMAL);
    private static final byte PLAYER = MapColor.SNOW.getPackedId(Brightness.HIGH);

    private final MinecraftServer server;
    private final Outrider outrider;
    private final Map<UUID, MapId> maps = new HashMap<>();
    private final LinkedHashSet<ChunkKey> seen = new LinkedHashSet<>();
    private int ticks;

    ConeMap(MinecraftServer server, Outrider outrider) {
        this.server = server;
        this.outrider = outrider;
    }

    void give(ServerPlayer player) {
        ServerLevel level = (ServerLevel) player.level();
        MapId id = maps.computeIfAbsent(player.getUUID(), uuid -> level.getFreeMapId());
        // Locked, so the game does not draw terrain over it.
        level.setMapData(id, MapItemSavedData.createForClient((byte) 0, true, level.dimension()));
        ItemStack stack = new ItemStack(Items.FILLED_MAP);
        stack.set(DataComponents.MAP_ID, id);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Outrider"));
        player.getInventory().add(stack);
    }

    void tick(String status) {
        if (maps.isEmpty() || ticks++ % REDRAW_TICKS != 0) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            MapId id = maps.get(player.getUUID());
            if (id != null && (isMap(player.getMainHandItem(), id) || isMap(player.getOffhandItem(), id))) {
                Plan plan = outrider.planFor(player.getUUID());
                draw(((ServerLevel) player.level()).getMapData(id), player, plan);
                String cone = plan.ahead().isEmpty() ? ""
                        : "%.0f m/s, %d chunks ahead. ".formatted(plan.speed(), plan.ahead().size());
                GameVersion.showAboveHotbar(player, Component.literal(cone + status));
            }
        }
    }

    private static boolean isMap(ItemStack stack, MapId id) {
        return id.equals(stack.get(DataComponents.MAP_ID));
    }

    private void draw(MapItemSavedData map, ServerPlayer player, Plan plan) {
        String dimension = GameVersion.dimensionOf(player.level());
        int playerX = SectionPos.blockToSectionCoord(player.getBlockX());
        int playerZ = SectionPos.blockToSectionCoord(player.getBlockZ());
        int view = server.getPlayerList().getViewDistance();
        Frame frame = Frame.around(playerX, playerZ, plan.ahead().isEmpty() ? IDLE_REACH : view, plan);
        Set<ChunkKey> planned = new HashSet<>(plan.ahead());
        ServerChunkCache chunks = ((ServerLevel) player.level()).getChunkSource();
        rememberLoaded(dimension, playerX, playerZ, view + 2, chunks);
        for (int pixelX = 0; pixelX < SIZE; pixelX++) {
            for (int pixelZ = 0; pixelZ < SIZE; pixelZ++) {
                ChunkKey chunk = new ChunkKey(dimension, frame.chunkX(pixelX), frame.chunkZ(pixelZ));
                int distance = Math.max(Math.abs(chunk.x() - playerX), Math.abs(chunk.z() - playerZ));
                map.updateColor(pixelX, pixelZ, color(chunk, distance, view, planned, chunks));
            }
        }
    }

    /** The game generates what players see, and a little around it, by itself. Outrider never hears about those chunks. */
    private void rememberLoaded(String dimension, int playerX, int playerZ, int radius, ServerChunkCache chunks) {
        for (int x = playerX - radius; x <= playerX + radius; x++) {
            for (int z = playerZ - radius; z <= playerZ + radius; z++) {
                if (chunks.hasChunk(x, z)) {
                    seen.add(new ChunkKey(dimension, x, z));
                }
            }
        }
        while (seen.size() > REMEMBERED_CHUNKS) {
            seen.removeFirst();
        }
    }

    private byte color(ChunkKey chunk, int distance, int view, Set<ChunkKey> planned, ServerChunkCache chunks) {
        if (distance == 0) {
            return PLAYER;
        }
        Progress progress = outrider.progress(chunk);
        if (progress == Progress.IN_FLIGHT) {
            return IN_FLIGHT;
        }
        if (distance <= view) {
            return chunks.hasChunk(chunk.x(), chunk.z()) ? IN_VIEW : MISSING_IN_VIEW;
        }
        if (progress == Progress.FINISHED || seen.contains(chunk)) {
            return FINISHED;
        }
        return planned.contains(chunk) ? PLANNED : BACKGROUND;
    }

    /** The part of the world on the map, zoomed to fit the player's surroundings and their whole cone. */
    private record Frame(int centerX, int centerZ, int pixelsPerChunk) {
        static Frame around(int playerX, int playerZ, int reach, Plan plan) {
            int minX = playerX - reach;
            int maxX = playerX + reach;
            int minZ = playerZ - reach;
            int maxZ = playerZ + reach;
            for (ChunkKey chunk : plan.ahead()) {
                minX = Math.min(minX, chunk.x());
                maxX = Math.max(maxX, chunk.x());
                minZ = Math.min(minZ, chunk.z());
                maxZ = Math.max(maxZ, chunk.z());
            }
            int side = Math.max(maxX - minX, maxZ - minZ) + 2;
            return new Frame((minX + maxX) / 2, (minZ + maxZ) / 2, Math.clamp(SIZE / side, 1, MAX_PIXELS_PER_CHUNK));
        }

        int chunkX(int pixel) {
            return centerX + Math.floorDiv(pixel - SIZE / 2, pixelsPerChunk);
        }

        int chunkZ(int pixel) {
            return centerZ + Math.floorDiv(pixel - SIZE / 2, pixelsPerChunk);
        }
    }
}
