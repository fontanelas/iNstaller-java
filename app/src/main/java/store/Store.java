package store;

import java.io.IOException;

/** Persistence of a single value. */
public interface Store<T> {
    /** Reads the value. */
    T load() throws IOException;
    /** Writes the value, replacing the previous one. */
    void save(T value) throws IOException;
}
