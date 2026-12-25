package domain;

import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

public record Library(Map<String, InstalledGame> games) {

    // O Windows não distingue maiúsculas, por isso o mapa também não
    public Library {
        TreeMap<String, InstalledGame> copy = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        if (games != null) {
            copy.putAll(games);
        }
        games = copy;
    }

    public void add(InstalledGame game) {
        if (games.containsKey(game.name())) {
            throw new IllegalArgumentException("Game already exists: " + game.name());
        }
        games.put(game.name(), game);
    }

    public Optional<InstalledGame> find(String name) {
        return Optional.ofNullable(games.get(name));
    }

    public void remove(String name) {
        if (games.remove(name) == null) {
            throw new IllegalArgumentException("Game does not exist: " + name);
        }
    }
}
