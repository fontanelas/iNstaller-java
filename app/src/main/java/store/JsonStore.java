package store;

import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Supplier;

/** Keeps one value in a JSON file. */
public class JsonStore<T> implements Store<T> {

    private final Path file;
    private final Class<T> type;
    private final Supplier<T> defaults;
    private final ObjectMapper mapper = new ObjectMapper();

    /**
     * @param file     JSON file
     * @param type     class of the stored value
     * @param defaults value returned while the file does not exist
     */
    public JsonStore(Path file, Class<T> type, Supplier<T> defaults) {
        this.file = file;
        this.type = type;
        this.defaults = defaults;
    }

    @Override
    public T load() throws IOException {
        if (Files.notExists(file)) {
            return defaults.get();
        }
        return mapper.readValue(file.toFile(), type);
    }

    @Override
    public void save(T value) throws IOException {
        Files.createDirectories(file.toAbsolutePath().getParent());
        mapper.writeValue(file.toFile(), value);
    }
}
