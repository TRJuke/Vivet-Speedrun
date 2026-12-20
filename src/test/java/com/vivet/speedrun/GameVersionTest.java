package com.vivet.speedrun;

import net.minecraft.SharedConstants;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameVersionTest {
    @BeforeAll
    static void detect() {
        SharedConstants.tryDetectVersion();
    }

    @Test
    void builtForTheGameOnTheClasspath() {
        assertEquals(SharedConstants.getCurrentVersion().name(), GameVersion.BUILT_FOR);
        assertEquals(SharedConstants.getCurrentVersion().protocolVersion(), GameVersion.BUILT_PROTOCOL);
        assertTrue(GameVersion.onLine(GameVersion.BUILT_PROTOCOL));
        assertFalse(GameVersion.bridged());
        assertEquals(GameVersion.BUILT_FOR, GameVersion.name());
    }

    @Test
    void builtForWhatGradleSays() throws IOException {
        Properties gradle = new Properties();
        try (InputStream in = new java.io.FileInputStream("gradle.properties")) {
            gradle.load(in);
        }
        assertEquals(gradle.getProperty("minecraft_version"), GameVersion.BUILT_FOR);
    }

    @Test
    void theLineReadsItself() {
        assertTrue(GameVersion.sameWire(778, 779));
        assertTrue(GameVersion.sameWire(779, 779));
        assertFalse(GameVersion.sameWire(775, 779));
        assertTrue(GameVersion.sameWire(775, 775));
    }
}
