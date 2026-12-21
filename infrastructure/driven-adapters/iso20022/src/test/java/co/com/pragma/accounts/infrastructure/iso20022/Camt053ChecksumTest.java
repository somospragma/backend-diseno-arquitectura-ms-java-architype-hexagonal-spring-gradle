package co.com.pragma.accounts.infrastructure.iso20022;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Integridad de los XSD oficiales: el sha256 de cada archivo de contracts/iso20022 debe coincidir
 * con el declarado en contracts/iso20022/SOURCE, y el recurso empaquetado en el classpath debe
 * ser byte a byte el mismo archivo (el build lo copia, no lo regenera).
 */
class Camt053ChecksumTest {

    private static Path contractsDirectory() {
        Path dir = Path.of("").toAbsolutePath();
        while (dir != null) {
            if (Files.isRegularFile(dir.resolve("contracts/iso20022/SOURCE"))) {
                return dir.resolve("contracts/iso20022");
            }
            dir = dir.getParent();
        }
        throw new IllegalStateException("contracts/iso20022/SOURCE not found above " + Path.of("").toAbsolutePath());
    }

    /** Lee pares {@code local} -> {@code sha256} de la seccion files de SOURCE. */
    private static Map<String, String> declaredChecksums(Path source) throws IOException {
        Map<String, String> checksums = new java.util.LinkedHashMap<>();
        String local = null;
        for (String line : Files.readAllLines(source)) {
            String trimmed = line.trim();
            if (trimmed.startsWith("local:")) {
                local = trimmed.substring("local:".length()).trim();
            } else if (trimmed.startsWith("sha256:") && local != null) {
                checksums.put(local, trimmed.substring("sha256:".length()).trim());
                local = null;
            }
        }
        return checksums;
    }

    private static String sha256(byte[] content) throws NoSuchAlgorithmException {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
    }

    @Test
    void sourceShouldDeclareBothVersions() throws IOException {
        Map<String, String> declared = declaredChecksums(contractsDirectory().resolve("SOURCE"));
        List<String> expected = new ArrayList<>();
        for (Camt053Version version : Camt053Version.values()) {
            expected.add(version.messageId() + ".xsd");
        }
        assertTrue(declared.keySet().containsAll(expected), declared.keySet().toString());
        declared.values().forEach(sha -> assertTrue(sha.matches("[0-9a-f]{64}"), sha));
    }

    @Test
    void contractFilesShouldMatchTheDeclaredChecksum() throws Exception {
        Path directory = contractsDirectory();
        Map<String, String> declared = declaredChecksums(directory.resolve("SOURCE"));
        for (Map.Entry<String, String> entry : declared.entrySet()) {
            Path file = directory.resolve(entry.getKey());
            assertTrue(Files.isRegularFile(file), "Missing contract file " + file);
            assertEquals(entry.getValue(), sha256(Files.readAllBytes(file)), "sha256 mismatch for " + entry.getKey());
        }
    }

    @Test
    void bundledClasspathResourcesShouldBeTheVersionedContractFiles() throws Exception {
        Path directory = contractsDirectory();
        for (Camt053Version version : Camt053Version.values()) {
            URL bundled = Camt053ChecksumTest.class.getClassLoader().getResource(version.xsdResource());
            assertNotNull(bundled, "XSD not bundled in the classpath: " + version.xsdResource());
            byte[] onClasspath;
            try (InputStream in = bundled.openStream()) {
                onClasspath = in.readAllBytes();
            }
            byte[] versioned = Files.readAllBytes(directory.resolve(version.messageId() + ".xsd"));
            assertEquals(sha256(versioned), sha256(onClasspath), "Bundled XSD differs from contracts/: " + version);
        }
    }
}
