package utils;

import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

import domain.GameMetadata;
import org.junit.jupiter.api.Test;

import java.net.URISyntaxException;
import java.nio.file.Path;


public class JsonParserTest {

    @Test
    void readValidJson() throws URISyntaxException {
        Path file = Path.of(getClass().getResource("/examples/example.json").toURI());
        GameMetadata example = new GameMetadata("Portal 2", 620, "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", "bin/portal2.exe", List.of("-novid", "-windowed"), "ZSTD");
        assertEquals(example, JsonParser.parseJson(file));
    }
}
