package compression;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.*;
import java.nio.charset.StandardCharsets;

import com.github.luben.zstd.ZstdInputStream;
import com.github.luben.zstd.ZstdOutputStream;

import org.junit.jupiter.api.Test;

public class ZSTDTest {
    @Test
    public void TestZSTD() throws IOException {
        ByteArrayOutputStream compressed = new ByteArrayOutputStream();
        try (OutputStream out = new ZstdOutputStream(compressed)) {
            out.write("ola".getBytes(StandardCharsets.UTF_8));
        }

        try (InputStream in = new ZstdInputStream(new ByteArrayInputStream(compressed.toByteArray()))) {
            assertEquals("ola", new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
    }
}
