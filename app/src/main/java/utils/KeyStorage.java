package utils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;

/** The Ed25519 key pair used to sign packs. The private key is stored unencrypted. */
public class KeyStorage {

    private static final String ALGORITHM = "Ed25519";

    /** keys folder in the local application data folder. */
    public static Path defaultFolder() {
        return Path.of(System.getenv("LOCALAPPDATA"), "iNstaller", "keys");
    }

    /**
     * Reads the key pair from the folder, creating it the first time.
     * Existing keys are never overwritten.
     */
    public static KeyPair loadOrCreate(Path folder) throws IOException, GeneralSecurityException {
        Path privateFile = folder.resolve("private.key");
        Path publicFile = folder.resolve("public.key");

        boolean hasPrivate = Files.exists(privateFile);
        boolean hasPublic = Files.exists(publicFile);

        if (hasPrivate && hasPublic) {
            return load(privateFile, publicFile);
        }
        if (hasPrivate || hasPublic) {
            throw new IOException("Incomplete key pair in " + folder);
        }

        KeyPair keys = KeyPairGenerator.getInstance(ALGORITHM).generateKeyPair();
        Files.createDirectories(folder);
        Files.write(privateFile, keys.getPrivate().getEncoded());
        Files.write(publicFile, keys.getPublic().getEncoded());
        return keys;
    }

    private static KeyPair load(Path privateFile, Path publicFile)
            throws IOException, GeneralSecurityException {
        KeyFactory factory = KeyFactory.getInstance(ALGORITHM);
        PrivateKey privateKey = factory.generatePrivate(new PKCS8EncodedKeySpec(Files.readAllBytes(privateFile)));
        PublicKey publicKey = factory.generatePublic(new X509EncodedKeySpec(Files.readAllBytes(publicFile)));
        return new KeyPair(publicKey, privateKey);
    }
}
