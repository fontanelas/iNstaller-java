package domain;

import java.util.List;

/**
 * Contents of metadata.json inside a pack.
 *
 * @param name        game name
 * @param steamId     Steam application id
 * @param hash        SHA-256 of game.content, in hexadecimal
 * @param exePath     executable, relative to the game folder
 * @param args        launch arguments
 * @param compression compression of game.content, for example ZSTD
 */
public record GameMetadata (String name, int steamId, String hash, String exePath, List<String> args, String compression)  {}
