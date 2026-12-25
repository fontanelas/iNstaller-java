package utils;

import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.function.LongConsumer;

public class Hash {

    public static String sha256(InputStream in) throws IOException {
        return sha256(in, bytesRead -> { });
    }

    public static String sha256(InputStream in, LongConsumer onProgress) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[64 * 1024];
            int read;
            long total = 0;
            while ((read = in.read(buffer)) != -1) {
                digest.update(buffer, 0, read);
                total += read;
                onProgress.accept(total);
            }
            return HexFormat.of().formatHex(digest.digest());
        }
        catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    public static boolean check(String hash, InputStream in) throws IOException {
        return sha256(in).equalsIgnoreCase(hash);
    }

    public static boolean check(String hash, InputStream in, LongConsumer onProgress) throws IOException {
        return sha256(in, onProgress).equalsIgnoreCase(hash);
    }
}
