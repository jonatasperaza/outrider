package io.github.jonatasperaza.outrider.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigFileTest {
    @TempDir
    Path folder;
    private Path file;

    @BeforeEach
    void inAFolderThatDoesNotExistYet() {
        file = folder.resolve("config/outrider.properties");
    }

    @Test
    void createsTheFileWithDefaultsAndComments() throws IOException {
        ConfigFile config = open();
        assertEquals(32, config.integer("idleRadius"));
        String text = Files.readString(file);
        assertTrue(text.contains("# Chunks around idle players.\n# Range: 0 to 512\nidleRadius=32\n"), text);
        assertTrue(text.contains("dryRun=false\n"), text);
    }

    @Test
    void readsWhatTheOwnerWrote() throws IOException {
        write("idleRadius = 20\ndryRun=TRUE\nspeedUpBelow=12.5\nskipDimensions=minecraft:the_end, ae2:spatial_storage\n");
        ConfigFile config = open();
        assertEquals(20, config.integer("idleRadius"));
        assertTrue(config.bool("dryRun"));
        assertEquals(12.5, config.decimal("speedUpBelow"));
        assertEquals(List.of("minecraft:the_end", "ae2:spatial_storage"), config.list("skipDimensions"));
    }

    @Test
    void anEmptyListSkipsNothing() throws IOException {
        write("skipDimensions=\n");
        assertEquals(List.of(), open().list("skipDimensions"));
    }

    @Test
    void goesBackToTheDefaultWhenAValueMakesNoSense() throws IOException {
        write("idleRadius=lots\nspeedUpBelow=900\ndryRun=maybe\n");
        ConfigFile config = open();
        assertEquals(32, config.integer("idleRadius"));
        assertEquals(35, config.decimal("speedUpBelow"));
        assertFalse(config.bool("dryRun"));
        assertEquals(3, config.problems().size());
    }

    @Test
    void addsNewSettingsAndKeepsTheOldOnes() throws IOException {
        write("idleRadius=20\n");
        open();
        String text = Files.readString(file);
        assertTrue(text.contains("idleRadius=20\n"), text);
        assertTrue(text.contains("speedUpBelow=35.0\n"), text);
    }

    @Test
    void remembersAChangeMadeInGame() throws IOException {
        open().set("idleRadius", "48");
        assertEquals(48, open().integer("idleRadius"));
    }

    private void write(String text) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }

    private ConfigFile open() {
        ConfigFile config = new ConfigFile(file)
                .integer("idleRadius", 32, 0, 512, "Chunks around idle players.")
                .decimal("speedUpBelow", 35, 1, 50, "Milliseconds.")
                .bool("dryRun", false, "Generate nothing.")
                .list("skipDimensions", List.of("ae2:spatial_storage"), "Skipped.");
        config.load();
        return config;
    }
}
