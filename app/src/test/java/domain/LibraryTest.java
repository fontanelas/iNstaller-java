package domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class LibraryTest {

    private static final InstalledGame PORTAL =
            new InstalledGame("Portal 2", 620, Path.of("Portal 2"), "bin/portal2.exe", List.of());

    @Test
    void findsAddedGameIgnoringCase() {
        Library library = new Library(Map.of());

        library.add(PORTAL);

        assertEquals(PORTAL, library.find("portal 2").orElseThrow());
    }

    @Test
    void rejectsDuplicateGame() {
        Library library = new Library(Map.of("Portal 2", PORTAL));

        assertThrows(IllegalArgumentException.class, () -> library.add(PORTAL));
    }

    @Test
    void removesGame() {
        Library library = new Library(Map.of("Portal 2", PORTAL));

        library.remove("PORTAL 2");

        assertTrue(library.find("Portal 2").isEmpty());
        assertThrows(IllegalArgumentException.class, () -> library.remove("Portal 2"));
    }

    @Test
    void librariesDoNotShareGames() {
        new Library(Map.of()).add(PORTAL);

        assertTrue(new Library(null).games().isEmpty());
    }
}
