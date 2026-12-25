package domain;

import java.util.List;

public record GameMetadata (String name, int steamId, String exePath, List<String> args, String compression)  {}
