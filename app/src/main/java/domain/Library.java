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
     * Replaces a game, which may get a new name.
     *
     * @param name current name of the game
     * @throws IllegalArgumentException if there is no game with that name, or the new
     *                                  name belongs to another game
     */
    public void update(String name, InstalledGame game) {
        InstalledGame current = games.get(name);
        if (current == null) {
            throw new IllegalArgumentException("Game does not exist: " + name);
        }
        InstalledGame other = games.get(game.name());
        if (other != null && other != current) {
            throw new IllegalArgumentException("Game already exists: " + game.name());
        }
        games.remove(name); // otherwise a change of case would keep the old key
        games.put(game.name(), game);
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
