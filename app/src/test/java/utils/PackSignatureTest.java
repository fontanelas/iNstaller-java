package utils;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;

public class PackSignatureTest {
    @Test
    public void TestPackSignature() throws Exception{
        KeyPairGenerator pair = KeyPairGenerator.getInstance("Ed25519");
        KeyPair keyPair = pair.generateKeyPair();

        PublicKey publicKey = keyPair.getPublic();
        PrivateKey privateKey = keyPair.getPrivate();

        String example = "olá";

        byte[] signed = PackSignature.sign(example.getBytes(), privateKey);

        assertTrue(PackSignature.verify(example.getBytes(), signed, publicKey));
        assertFalse(PackSignature.verify("ola".getBytes(), signed, publicKey));
    }
}
