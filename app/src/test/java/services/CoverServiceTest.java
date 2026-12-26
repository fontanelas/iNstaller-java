package services;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.sun.net.httpserver.HttpServer;

// A local server stands in for SteamGridDB: nothing leaves the computer
class CoverServiceTest {

    private static final byte[] IMAGE = {1, 2, 3, 4};

    @TempDir
    Path dir;

    private HttpServer server;
    private URI api;
    private final List<String> requests = new ArrayList<>();

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        String base = "http://127.0.0.1:" + server.getAddress().getPort();
        api = URI.create(base + "/api/v2/");
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getRawPath();
            String key = exchange.getRequestHeaders().getFirst("Authorization");
            requests.add(path + " " + key);

            int status = 200;
            byte[] body = IMAGE;
            if (path.startsWith("/api/") && !"Bearer good-key".equals(key)) {
                status = 401;
            } else if (path.startsWith("/api/v2/grids/steam/404")) {
                status = 404;
            } else if (path.startsWith("/api/v2/search/")) {
                body = json("{\"success\":true,\"data\":[{\"id\":7,\"name\":\"Some Game\"}]}");
            } else if (path.startsWith("/api/v2/grids/") || path.startsWith("/api/v2/heroes/")) {
                body = json("{\"success\":true,\"data\":[{\"url\":\"" + base + "/image.png\"}]}");
            }
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void downloadsOnceAndThenUsesTheCache() throws Exception {
        CoverService service = new CoverService(dir, "good-key", api);

        Path cover = service.cover(620, "Portal 2").orElseThrow();
        service.cover(620, "Portal 2");

        assertArrayEquals(IMAGE, Files.readAllBytes(cover));
        assertEquals(List.of("/api/v2/grids/steam/620 Bearer good-key", "/image.png null"), requests);
    }

    @Test
    void keepsTheHeroApartFromTheCover() throws Exception {
        CoverService service = new CoverService(dir, "good-key", api);

        Path cover = service.cover(620, "Portal 2").orElseThrow();
        Path hero = service.hero(620, "Portal 2").orElseThrow();

        assertNotEquals(cover, hero);
        assertEquals("/api/v2/heroes/steam/620 Bearer good-key", requests.get(2));
    }

    @Test
    void searchesByNameWithoutSteamId() throws Exception {
        new CoverService(dir, "good-key", api).cover(0, "Some Game/..").orElseThrow();

        assertEquals("/api/v2/search/autocomplete/Some%20Game%2F.. Bearer good-key", requests.get(0));
        assertEquals("/api/v2/grids/game/7 Bearer good-key", requests.get(1));
    }

    @Test
    void emptyWhenThereIsNoCoverOrNoKey() throws Exception {
        assertTrue(new CoverService(dir, "good-key", api).cover(404, "Unknown").isEmpty());
        requests.clear();

        assertTrue(new CoverService(dir, " ", api).cover(620, "Portal 2").isEmpty());
        assertTrue(requests.isEmpty());
    }

    @Test
    void asksAgainForAMissingCoverOnlyAfterAWhile() throws Exception {
        CoverService service = new CoverService(dir, "good-key", api);
        service.cover(404, "Unknown");
        service.cover(404, "Unknown");
        assertEquals(1, requests.size());

        Files.setLastModifiedTime(dir.resolve("steam-404.none"),
                FileTime.from(Instant.now().minus(Duration.ofDays(8))));
        service.cover(404, "Unknown");
        assertEquals(2, requests.size());
    }

    @Test
    void savesReadsAndRemovesTheKey() throws IOException {
        Path file = dir.resolve("sub").resolve("steamgriddb.key");

        CoverService.saveKey(file, " abc ");
        assertEquals("abc", CoverService.readKey(file));

        CoverService.saveKey(file, "  ");
        assertEquals("", CoverService.readKey(file));
    }

    @Test
    void reportsARejectedKey() {
        CoverService service = new CoverService(dir, "bad-key", api);

        assertThrows(IOException.class, () -> service.cover(620, "Portal 2"));
    }

    private static byte[] json(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }
}
