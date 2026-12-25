package domain;

import utils.Hash;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.security.PublicKey;
import java.util.Set;
import java.util.TreeSet;

/** Fingerprints of the keys the user has accepted. */
public record TrustedKeys(Set<String> fingerprints) {

    public TrustedKeys {
        fingerprints = fingerprints == null ? new TreeSet<>() : new TreeSet<>(fingerprints);
    }

    /** SHA-256 of the public key: short enough to show to the user. */
    public static String fingerprint(PublicKey key) {
        try {
            return Hash.sha256(new ByteArrayInputStream(key.getEncoded()));
        } catch (IOException e) {
            throw new UncheckedIOException(e); // cannot happen when reading from memory
        }
    }

    /** Whether the user has already accepted this key. */
    public boolean trusts(PublicKey key) {
        return fingerprints.contains(fingerprint(key));
    }

    /** Remembers this key as trusted. */
    public void trust(PublicKey key) {
        fingerprints.add(fingerprint(key));
    }
}
