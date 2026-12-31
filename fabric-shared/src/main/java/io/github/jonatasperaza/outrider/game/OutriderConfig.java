package io.github.jonatasperaza.outrider.game;

import io.github.jonatasperaza.outrider.core.Settings;
import java.nio.file.Path;
import java.util.List;

/** The settings server owners are likely to touch. Everything else keeps the core's defaults. */
final class OutriderConfig {
    static final int MAX_IDLE_RADIUS = 512;

    private static ConfigFile file;

    private OutriderConfig() {
    }

    static void load(Path path) {
        Settings defaults = Settings.defaults();
        file = new ConfigFile(path)
                .bool("dryRun", false, "Choose chunks and report them in /outrider status, but generate nothing.")
                .integer("maxChunks", defaults.maxLimit(), 1, 256, "Most chunks generating at the same time.")
                .decimal("speedUpBelow", defaults.speedUpBelowMillis(), 1, 50,
                        "Generate faster while the average tick is below this many milliseconds.")
                .decimal("slowDownAbove", defaults.slowDownAboveMillis(), 1, 50,
                        "Generate slower while the average tick is above this many milliseconds.")
                .integer("idleRadius", defaults.idleRadius(), 0, MAX_IDLE_RADIUS,
                        "While nobody travels, fill this many chunks around each player. 0 turns it off.",
                        "Each doubling takes four times the disk space: about 85 MB at 32, 340 MB at 64, 1.3 GB at 128.",
                        "Also set in game with /outrider idle <chunks>.")
                .integer("minFreeDiskGb", 10, 0, 10_000, "Stop when the world's disk has less than this many GB free.")
                .list("skipDimensions", List.of("ae2:spatial_storage"),
                        "Generate nothing in these dimensions, separated by commas, for example minecraft:the_end.",
                        "Flat dimensions are always skipped.");
        file.load();
    }

    static Settings settings() {
        Settings defaults = Settings.defaults();
        return new Settings(defaults.startingLimit(), file.integer("maxChunks"), file.decimal("speedUpBelow"),
                file.decimal("slowDownAbove"), defaults.freezeMillis(), defaults.freezePauseMillis(),
                defaults.heapPauseAbove(), defaults.heapResumeBelow(), defaults.maxUnsavedChunks(),
                defaults.travelSpeed(), defaults.lookAheadSeconds(), defaults.corridorHalfWidth(), idleRadius(),
                defaults.minIdleLimit(), defaults.maxIdleLimit(), defaults.idleBelowMillis());
    }

    static int idleRadius() {
        return file.integer("idleRadius");
    }

    static void setIdleRadius(int chunks) {
        file.set("idleRadius", String.valueOf(chunks));
    }

    static boolean dryRun() {
        return file.bool("dryRun");
    }

    static List<String> skippedDimensions() {
        return file.list("skipDimensions");
    }

    static int minFreeDiskGb() {
        return file.integer("minFreeDiskGb");
    }

    static long minFreeDiskBytes() {
        return minFreeDiskGb() * 1_000_000_000L;
    }
}
