package utils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/** Deletion of folders. */
public class Delete {
    /**
     * Deletes a folder and everything in it. It stops at the first file that cannot
     * be deleted, leaving the rest in place.
     *
     * @param folder folder to delete
     * @throws IOException if the folder does not exist or something cannot be deleted
     */
    public static void deleteRecursively(Path folder) throws IOException {
        List<Path> paths;
        try (Stream<Path> walk = Files.walk(folder)) {
            // children before their parents
            paths = walk.sorted(Comparator.reverseOrder()).toList();
        }
        for (Path path : paths) {
            Files.delete(path);
        }
    }
}
