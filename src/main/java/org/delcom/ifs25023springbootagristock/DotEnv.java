package org.delcom.ifs25023springbootagristock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.CodeSource;
import java.util.ArrayList;
import java.util.List;

/**
 * Membaca file {@code .env} dan menaruh isinya ke system properties
 * agar bisa dipakai di {@code application.yaml} (mis. {@code ${APP_PORT:8080}}).
 * Dicari di working directory dan di folder JAR aplikasi, karena platform deploy
 * bisa menjalankan JAR dari folder lain. Environment variable asli dan system
 * property yang sudah ada tidak ditimpa.
 */
final class DotEnv {

    private static final Logger LOG = LoggerFactory.getLogger(DotEnv.class);
    private static final String ENV_FILE = ".env";

    private DotEnv() {
    }

    static void load() throws IOException {
        for (Path path : defaultPaths()) {
            load(path);
        }
    }

    /** Urutan pencarian: {@code .env} di working directory, lalu di folder JAR. */
    static List<Path> defaultPaths() {
        return defaultPaths(appDirectory());
    }

    static List<Path> defaultPaths(Path appDir) {
        List<Path> paths = new ArrayList<>();
        paths.add(Path.of(ENV_FILE));
        if (appDir != null) {
            paths.add(appDir.resolve(ENV_FILE));
        }
        return paths;
    }

    static Path appDirectory() {
        return directoryOf(DotEnv.class.getProtectionDomain().getCodeSource());
    }

    static Path directoryOf(CodeSource codeSource) {
        if (codeSource == null) {
            return null;
        }
        URL location = codeSource.getLocation();
        if (location == null) {
            return null;
        }
        try {
            return jarDirectory(Path.of(location.toURI()));
        } catch (URISyntaxException | IllegalArgumentException ex) {
            LOG.debug("Lokasi JAR tidak dapat dibaca: {}", location, ex);
            return null;
        }
    }

    static Path jarDirectory(Path location) {
        return Files.isDirectory(location) ? location : location.getParent();
    }

    static void load(Path path) throws IOException {
        if (!Files.isRegularFile(path)) {
            return;
        }
        List<String> lines = Files.readAllLines(path);
        for (String raw : lines) {
            applyLine(raw);
        }
    }

    static void applyLine(String raw) {
        String line = raw.trim();
        if (line.isEmpty() || line.startsWith("#")) {
            return;
        }
        int eq = line.indexOf('=');
        if (eq <= 0) {
            return;
        }
        String key = line.substring(0, eq).trim();
        String value = stripQuotes(line.substring(eq + 1).trim());
        if (System.getenv(key) != null || System.getProperty(key) != null) {
            return;
        }
        System.setProperty(key, value);
    }

    private static String stripQuotes(String value) {
        if (value.length() >= 2) {
            char first = value.charAt(0);
            char last = value.charAt(value.length() - 1);
            if ((first == '"' && last == '"') || (first == '\'' && last == '\'')) {
                return value.substring(1, value.length() - 1);
            }
        }
        return value;
    }
}
