package torrent;

import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;
import org.libtorrent4j.LibTorrent;

class NativeLibraryTest {

    @Test
    void loadsLibtorrent() {
        assertFalse(LibTorrent.version().isBlank());
    }
}
