package utils;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.nio.file.Path;

import domain.GameMetadata;
import tools.jackson.databind.ObjectMapper;

/** Reads pack metadata from JSON. */
public class JsonParser {

    /** Reads the metadata from a file. */
    public static GameMetadata parseJson(Path file) {
        ObjectMapper mapper = new ObjectMapper();
        return mapper.readValue(file.toFile(), GameMetadata.class);
    }

    /** Reads the metadata from a stream. */
    public static GameMetadata parseJson(InputStream json) {
        ObjectMapper mapper = new ObjectMapper();
        return mapper.readValue(json, GameMetadata.class);
    }
}
