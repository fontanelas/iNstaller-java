package services;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import utils.Hash;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Covers and background images of games, taken from SteamGridDB and kept on disk. Calls block, so run
 * them outside the interface thread.
 */
public class CoverService {

    private static final URI STEAMGRIDDB = URI.create("https://www.steamgriddb.com/api/v2/");
    // JavaFX cannot open WebP, so only PNG and JPEG are asked for
    private static final String FILTERS = "?dimensions=600x900&mimes=image/png,image/jpeg&types=static";
    private static final String HERO_FILTERS = "?dimensions=1920x620&mimes=image/png,image/jpeg&types=static";
    private static final Duration TIMEOUT = Duration.ofSeconds(20);
    // how long a game without cover is remembered before asking again
    private static final Duration RETRY_AFTER = Duration.ofDays(7);

    private final Path cacheFolder;
    private final String apiKey;
    private final URI api;
    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(TIMEOUT)
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    /**
     * @param cacheFolder where the images are kept
     * @param apiKey      personal SteamGridDB key; blank means only cached covers are used
     */
    public CoverService(Path cacheFolder, String apiKey) {
        this(cacheFolder, apiKey, STEAMGRIDDB);
    }

    CoverService(Path cacheFolder, String apiKey, URI api) {
        this.cacheFolder = cacheFolder;
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.api = api;
    }

    /** covers folder in the local application data folder. */
    public static Path defaultCacheFolder() {
        return Path.of(System.getenv("LOCALAPPDATA"), "iNstaller", "covers");
    }

    /** File where the user keeps the API key. */
    public static Path defaultKeyFile() {
        return Path.of(System.getenv("LOCALAPPDATA"), "iNstaller", "steamgriddb.key");
    }

    /** The key in the file, or an empty text if there is no file. */
    public static String readKey(Path file) throws IOException {
        return Files.exists(file) ? Files.readString(file).trim() : "";
    }

    /** Keeps the key in the file; a blank key removes it. */
    public static void saveKey(Path file, String key) throws IOException {
        if (key.isBlank()) {
            Files.deleteIfExists(file);
        } else {
            Files.createDirectories(file.toAbsolutePath().getParent());
            Files.writeString(file, key.trim());
        }
    }

    /**
     * The cover of a game, downloading it the first time.
     *
     * @param steamId Steam application id, or 0 to search by name
     * @return the image file; empty if there is no cover or no API key
     * @throws IOException if SteamGridDB cannot be reached or rejects the key
     */
    public Optional<Path> cover(int steamId, String name) throws IOException, InterruptedException {
        return image("grids", FILTERS, cacheName(steamId, name), steamId, name);
    }

    /**
     * The wide background image of a game ("hero"), downloading it the first time.
     * Same parameters and result as cover.
     */
    public Optional<Path> hero(int steamId, String name) throws IOException, InterruptedException {
        return image("heroes", HERO_FILTERS, "hero-" + cacheName(steamId, name), steamId, name);
    }

    private Optional<Path> image(String kind, String filters, String cached, int steamId, String name)
            throws IOException, InterruptedException {
        Path file = cacheFolder.resolve(cached);
        if (Files.exists(file)) {
            return Optional.of(file);
        }
        Path missing = cacheFolder.resolve(cached + ".none");
        if (apiKey.isEmpty() || isRecent(missing)) {
            return Optional.empty();
        }

        String images;
        if (steamId > 0) {
            images = kind + "/steam/" + steamId;
        } else {
            String term = URLEncoder.encode(name, StandardCharsets.UTF_8).replace("+", "%20");
            int id = firstResult("search/autocomplete/" + term).path("id").asInt(0);
            if (id == 0) {
                return remember(missing);
            }
            images = kind + "/game/" + id;
        }

        String url = firstResult(images + filters).path("url").asString("");
        if (url.isEmpty()) {
            return remember(missing);
        }
        download(URI.create(url), file);
        return Optional.of(file);
    }

    private static boolean isRecent(Path marker) throws IOException {
        return Files.exists(marker)
                && Files.getLastModifiedTime(marker).toInstant().isAfter(Instant.now().minus(RETRY_AFTER));
    }

    // An empty file records that SteamGridDB has nothing for this game
    private Optional<Path> remember(Path marker) throws IOException {
        Files.createDirectories(cacheFolder);
        Files.write(marker, new byte[0]);
        return Optional.empty();
    }

    // The first element of "data", or a missing node if nothing was found
    private JsonNode firstResult(String path) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(api.resolve(path))
                .timeout(TIMEOUT)
                .header("Authorization", "Bearer " + apiKey)
                .build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        int status = response.statusCode();
        if (status == 401 || status == 403) {
            throw new IOException("SteamGridDB rejected the API key");
        }
        if (status != 404 && status != 200) {
            throw new IOException("SteamGridDB answered with status " + status);
        }
        return mapper.readTree(status == 200 ? response.body() : "{}").path("data").path(0);
    }

    // The image is on another server, so the API key is not sent here
    private void download(URI image, Path file) throws IOException, InterruptedException {
        if (!api.getScheme().equalsIgnoreCase(image.getScheme())) {
            throw new IOException("Unexpected image address: " + image);
        }
        Files.createDirectories(cacheFolder);
        Path partial = Files.createTempFile(cacheFolder, "download-", ".part");
        try {
            HttpRequest request = HttpRequest.newBuilder(image).timeout(TIMEOUT).build();
            HttpResponse<Path> response = http.send(request, HttpResponse.BodyHandlers.ofFile(partial));
            if (response.statusCode() != 200) {
                throw new IOException("Could not download the cover, status " + response.statusCode());
            }
            Files.move(partial, file, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(partial);
        }
    }

    // The name comes from a pack, so it is hashed instead of used as a file name
    private static String cacheName(int steamId, String name) throws IOException {
        if (steamId > 0) {
            return "steam-" + steamId;
        }
        byte[] bytes = name.toLowerCase().getBytes(StandardCharsets.UTF_8);
        return "name-" + Hash.sha256(new ByteArrayInputStream(bytes));
    }
}
