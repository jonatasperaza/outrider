package io.github.jonatasperaza.outrider.neoforge;

import io.github.jonatasperaza.outrider.core.Settings;
import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

/** The settings server owners are likely to touch. Everything else keeps the core's defaults. */
final class OutriderConfig {
    static final ModConfigSpec SPEC;
    static final int MAX_IDLE_RADIUS = 512;

    private static final ModConfigSpec.BooleanValue DRY_RUN;
    private static final ModConfigSpec.IntValue MAX_CHUNKS;
    private static final ModConfigSpec.DoubleValue SPEED_UP_BELOW;
    private static final ModConfigSpec.DoubleValue SLOW_DOWN_ABOVE;
    private static final ModConfigSpec.IntValue IDLE_RADIUS;
    private static final ModConfigSpec.IntValue MIN_FREE_DISK;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> SKIP_DIMENSIONS;

    static {
        Settings defaults = Settings.defaults();
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        DRY_RUN = builder.comment("Choose chunks and report them in /outrider status, but generate nothing.")
                .define("dryRun", false);
        MAX_CHUNKS = builder.comment("Most chunks generating at the same time.")
                .defineInRange("maxChunks", defaults.maxLimit(), 1, 256);
        SPEED_UP_BELOW = builder.comment("Generate faster while the average tick is below this many milliseconds.")
                .defineInRange("speedUpBelow", defaults.speedUpBelowMillis(), 1, 50);
        SLOW_DOWN_ABOVE = builder.comment("Generate slower while the average tick is above this many milliseconds.")
                .defineInRange("slowDownAbove", defaults.slowDownAboveMillis(), 1, 50);
        IDLE_RADIUS = builder.comment("While nobody travels, fill this many chunks around each player. 0 turns it off.",
                        "Each doubling takes four times the disk space: about 85 MB at 32, 340 MB at 64, 1.3 GB at 128.",
                        "Also set in game with /outrider idle <chunks>.")
                .defineInRange("idleRadius", defaults.idleRadius(), 0, MAX_IDLE_RADIUS);
        MIN_FREE_DISK = builder.comment("Stop when the world's disk has less than this many GB free.")
                .defineInRange("minFreeDiskGb", 10, 0, 10_000);
        SKIP_DIMENSIONS = builder.comment("Generate nothing in these dimensions, for example [\"minecraft:the_end\"].",
                        "Flat dimensions are always skipped.")
                .defineListAllowEmpty("skipDimensions", List.of("ae2:spatial_storage"), () -> "minecraft:the_end",
                        value -> value instanceof String);
        SPEC = builder.build();
    }

    private OutriderConfig() {
    }

    static Settings settings() {
        Settings defaults = Settings.defaults();
        return new Settings(defaults.startingLimit(), MAX_CHUNKS.get(), SPEED_UP_BELOW.get(), SLOW_DOWN_ABOVE.get(),
                defaults.freezeMillis(), defaults.freezePauseMillis(), defaults.heapPauseAbove(),
                defaults.heapResumeBelow(), defaults.maxUnsavedChunks(), defaults.travelSpeed(),
                defaults.lookAheadSeconds(), defaults.corridorHalfWidth(), IDLE_RADIUS.get(), defaults.minIdleLimit(), defaults.maxIdleLimit(),
                defaults.idleBelowMillis());
    }

    static int idleRadius() {
        return IDLE_RADIUS.get();
    }

    static void setIdleRadius(int chunks) {
        IDLE_RADIUS.set(chunks);
        IDLE_RADIUS.save();
    }

    static boolean dryRun() {
        return DRY_RUN.get();
    }

    static List<? extends String> skippedDimensions() {
        return SKIP_DIMENSIONS.get();
    }

    static int minFreeDiskGb() {
        return MIN_FREE_DISK.get();
    }

    static long minFreeDiskBytes() {
        return MIN_FREE_DISK.get() * 1_000_000_000L;
    }
}
