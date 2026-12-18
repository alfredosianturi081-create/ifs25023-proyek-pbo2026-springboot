package org.delcom.ifs25023springbootagristock;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Constructor;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.CodeSource;
import java.security.cert.Certificate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DotEnvTest {

    private static final String ENV_FILE = ".env";
    private static final String KEY = "APP_PORT_TEST_AGRISTOCK";
    private static final String QUOTED = "APP_PORT_QUOTED_AGRISTOCK";
    private static final String SINGLE = "APP_PORT_SINGLE_AGRISTOCK";

    @AfterEach
    void clearProperties() {
        System.clearProperty(KEY);
        System.clearProperty(QUOTED);
        System.clearProperty(SINGLE);
    }

    @Test
    void loadReadsEnvFile(@TempDir Path tempDir) throws Exception {
        Path env = tempDir.resolve(ENV_FILE);
        Files.writeString(env, """
                # komentar
                %s=9090

                %s="7070"
                %s='6060'
                =invalid
                NOEQUALS
                """.formatted(KEY, QUOTED, SINGLE));

        DotEnv.load(env);

        assertEquals("9090", System.getProperty(KEY));
        assertEquals("7070", System.getProperty(QUOTED));
        assertEquals("6060", System.getProperty(SINGLE));
    }

    @Test
    void loadIgnoresMissingFileAndExistingProperty(@TempDir Path tempDir) throws Exception {
        DotEnv.load(tempDir.resolve("tidak-ada.env"));
        assertNull(System.getProperty(KEY));

        System.setProperty(KEY, "1111");
        Path env = tempDir.resolve(ENV_FILE);
        Files.writeString(env, KEY + "=2222\n");
        DotEnv.load(env);

        assertEquals("1111", System.getProperty(KEY));
    }

    @Test
    void loadWithoutArgumentUsesWorkingDirectory() throws Exception {
        DotEnv.load();
    }

    @Test
    void quoteStrippingOnlyAppliesToMatchingPairs() {
        DotEnv.applyLine(KEY + "=\"abc'");
        assertEquals("\"abc'", System.getProperty(KEY));
        System.clearProperty(KEY);
        DotEnv.applyLine(KEY + "=x");
        assertEquals("x", System.getProperty(KEY));
        System.clearProperty(KEY);
        DotEnv.applyLine(KEY + "='abc\"");
        assertEquals("'abc\"", System.getProperty(KEY));
    }

    @Test
    void environmentVariableTakesPrecedenceOverEnvFile() {
        DotEnv.applyLine("PATH=/tidak/dipakai");
        assertNotEquals("/tidak/dipakai", System.getProperty("PATH"));
    }

    @Test
    void defaultPathsIncludeWorkingDirectoryAndJarDirectory(@TempDir Path tempDir) {
        List<Path> paths = DotEnv.defaultPaths(tempDir);
        assertEquals(List.of(Path.of(ENV_FILE), tempDir.resolve(ENV_FILE)), paths);

        assertEquals(List.of(Path.of(ENV_FILE)), DotEnv.defaultPaths(null));
        assertTrue(DotEnv.defaultPaths().contains(Path.of(ENV_FILE)));
    }

    @Test
    void directoryOfHandlesNullMissingLocationAndInvalidUri(@TempDir Path tempDir) throws Exception {
        assertNull(DotEnv.directoryOf(null));
        assertNull(DotEnv.directoryOf(new CodeSource((URL) null, (Certificate[]) null)));
        assertNull(DotEnv.directoryOf(
                new CodeSource(new URL("file", "", "folder dengan spasi"), (Certificate[]) null)));
        assertEquals(tempDir, DotEnv.directoryOf(
                new CodeSource(tempDir.toUri().toURL(), (Certificate[]) null)));
    }

    @Test
    void jarDirectoryUsesFolderOrParent(@TempDir Path tempDir) throws Exception {
        assertEquals(tempDir, DotEnv.jarDirectory(tempDir));
        Path jar = tempDir.resolve("app.jar");
        Files.writeString(jar, "x");
        assertEquals(tempDir, DotEnv.jarDirectory(jar));
    }

    @Test
    void privateConstructorIsReachableOnlyByReflection() throws Exception {
        Constructor<DotEnv> constructor = DotEnv.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        constructor.newInstance();
    }
}
