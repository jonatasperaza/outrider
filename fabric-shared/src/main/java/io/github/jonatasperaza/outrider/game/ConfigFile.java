package io.github.jonatasperaza.outrider.game;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.function.Predicate;
import org.slf4j.Logger;

/**
 * A commented properties file, since Fabric has no configuration of its own. Declare the settings, then {@link #load}.
 * A value that makes no sense counts as the default, and stays in the file for the owner to fix.
 */
final class ConfigFile {
    private static final Logger LOGGER = LogUtils.getLogger();

    private final Path file;
    private final Map<String, Setting> settings = new LinkedHashMap<>();
    private final Map<String, String> written = new LinkedHashMap<>();
    private final List<String> problems = new ArrayList<>();

    ConfigFile(Path file) {
        this.file = file;
    }

    ConfigFile integer(String key, int standard, int min, int max, String... comment) {
        return declare(key, String.valueOf(standard), text -> isBetween(Integer.parseInt(text), min, max),
                withRange(comment, min, max));
    }

    ConfigFile decimal(String key, double standard, double min, double max, String... comment) {
        return declare(key, String.valueOf(standard), text -> isBetween(Double.parseDouble(text), min, max),
                withRange(comment, min, max));
    }

    ConfigFile bool(String key, boolean standard, String... comment) {
        return declare(key, String.valueOf(standard),
                text -> text.equalsIgnoreCase("true") || text.equalsIgnoreCase("false"), List.of(comment));
    }

    /** Separated by commas. */
    ConfigFile list(String key, List<String> standard, String... comment) {
        return declare(key, String.join(", ", standard), text -> true, List.of(comment));
    }

    /** Creates the file, or adds the settings it does not have yet. */
    void load() {
        Properties found = new Properties();
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file)) {
                found.load(reader);
            } catch (IOException | IllegalArgumentException e) {
                // Saving now would wipe out whatever the owner wrote.
                LOGGER.error("Could not read {}. Using the default settings.", file, e);
                return;
            }
        }
        written.clear();
        problems.clear();
        settings.forEach((key, setting) -> {
            String text = found.getProperty(key, setting.standard()).trim();
            written.put(key, text);
            if (!setting.accepts(text)) {
                problems.add("%s=%s makes no sense, using %s".formatted(key, text, setting.standard()));
            }
        });
        problems.forEach(problem -> LOGGER.warn("{}: {}", file.getFileName(), problem));
        if (!found.stringPropertyNames().containsAll(settings.keySet())) {
            save();
        }
    }

    List<String> problems() {
        return List.copyOf(problems);
    }

    int integer(String key) {
        return Integer.parseInt(value(key));
    }

    double decimal(String key) {
        return Double.parseDouble(value(key));
    }

    boolean bool(String key) {
        return Boolean.parseBoolean(value(key));
    }

    List<String> list(String key) {
        return Arrays.stream(value(key).split(",")).map(String::trim).filter(item -> !item.isEmpty()).toList();
    }

    void set(String key, String value) {
        written.put(key, value);
        save();
    }

    private String value(String key) {
        Setting setting = settings.get(key);
        String text = written.getOrDefault(key, setting.standard());
        return setting.accepts(text) ? text : setting.standard();
    }

    private void save() {
        StringBuilder text = new StringBuilder();
        settings.forEach((key, setting) -> {
            setting.comment().forEach(line -> text.append("# ").append(line).append('\n'));
            text.append(key).append('=').append(written.getOrDefault(key, setting.standard())).append("\n\n");
        });
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, text);
        } catch (IOException e) {
            LOGGER.error("Could not save {}", file, e);
        }
    }

    private ConfigFile declare(String key, String standard, Predicate<String> valid, List<String> comment) {
        settings.put(key, new Setting(standard, valid, comment));
        return this;
    }

    private static boolean isBetween(double value, double min, double max) {
        return value >= min && value <= max;
    }

    private static List<String> withRange(String[] comment, Number min, Number max) {
        List<String> lines = new ArrayList<>(List.of(comment));
        lines.add("Range: %s to %s".formatted(min, max));
        return lines;
    }

    private record Setting(String standard, Predicate<String> valid, List<String> comment) {
        boolean accepts(String text) {
            try {
                return valid.test(text);
            } catch (NumberFormatException e) {
                return false;
            }
        }
    }
}
