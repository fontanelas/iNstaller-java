package store;

import java.io.IOException;

public interface Store<T> {
    T load() throws IOException;
    void save(T value) throws IOException;
}
