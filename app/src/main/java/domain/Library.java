package domain;

import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * The installed games, by name. Names ignore case, as Windows folders do.
 *
 * @param games games by name; null means an empty library
 */
public record Library(Map<String, InstalledGame> games) {

    public Library {
        TreeMap<String, InstalledGame> copy = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        if (games != null) {
            copy.putAll(games);
        }
        games = copy;
    }

    /**
     * Adds a game.
     *
     * @throws IllegalArgumentException if a game with the same name exists
     */
    public void add(InstalledGame game) {
        if (games.containsKey(game.name())) {
            throw new IllegalArgumentException("Game already exists: " + game.name());
        }
        games.put(game.name(), game);
    }

    /** Looks a game up by name, ignoring case. */
    public Optional<InstalledGame> find(String name) {
        return Optional.ofNullable(games.get(name));
    }

    /**
     * Removes a game from the library. Its files are not deleted.
     *
     * @throws IllegalArgumentException if there is no game with that name
     */
    public void remove(String name) {
        if (games.remove(name) == null) {
            throw new IllegalArgumentException("Game does not exist: " + name);
        }
    }
}
