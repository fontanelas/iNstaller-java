package utils;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.nio.file.Path;

import domain.GameMetadata;
import tools.jackson.databind.ObjectMapper;

public class JsonParser {

    public static GameMetadata parseJson(Path file) {
        ObjectMapper mapper = new ObjectMapper();
        return mapper.readValue(file.toFile(), GameMetadata.class);
    }

    public static GameMetadata parseJson(InputStream json) {
        ObjectMapper mapper = new ObjectMapper();
        return mapper.readValue(json, GameMetadata.class);
    }
}
