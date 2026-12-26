package ui.utils;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/** Name and version of the application. */
public final class AppInfo {

    public static final String NAME = "iNstaller";

    private AppInfo() {
    }

    /** Version set in build.gradle.kts, or "dev" when it was not filled in by Gradle. */
    public static String version() {
        Properties properties = new Properties();
        try (InputStream in = AppInfo.class.getResourceAsStream("/version.properties")) {
            if (in != null) {
                properties.load(in);
            }
        } catch (IOException e) {
            return "dev";
        }
        String version = properties.getProperty("version", "dev");
        return version.startsWith("$") ? "dev" : version;
    }
}
