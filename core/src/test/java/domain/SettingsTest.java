package domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;

class SettingsTest {

    private final Settings settings = new Settings(Path.of("D:/"), Path.of("E:/"));

    @Test
    void buildsDirectoriesFromDrives() {
        assertEquals(Path.of("D:/iNstaller/games"), settings.gamesDir());
        assertEquals(Path.of("D:/iNstaller/temp"), settings.tempDir());
        assertEquals(Path.of("E:/iNstaller/downloads"), settings.downloadsDir());
    }

    @Test
    void buildsGameDirectory() {
        assertEquals(Path.of("D:/iNstaller/games/Portal 2"), settings.gameDir("Portal 2"));
    }

    @Test
    void rejectsUnsafeGameNames() {
        for (String name : new String[] {"", " ", ".", "..", "../x", "a\\b", "C:\\Windows", "Portal: 2"}) {
            assertThrows(IllegalArgumentException.class, () -> settings.gameDir(name), name);
        }
    }
}
