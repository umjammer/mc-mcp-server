/*
 * Copyright (c) 2026 by Naohide Sano, All rights reserved.
 *
 * Programmed by Naohide Sano
 */

package vavi.games.minecraft.video;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;


/**
 * Where the tools are, {@code video.properties} overrides the defaults.
 *
 * @author <a href="mailto:umjammer@gmail.com">Naohide Sano</a> (nsano)
 * @version 0.00 2026-12-24 nsano initial version <br>
 */
class Config {

    private final Properties properties = new Properties();
    private final Path base;

    /** @param file may not exist, relative paths in it are relative to its directory */
    Config(Path file) throws IOException {
        base = file.toAbsolutePath().getParent();
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file)) {
                properties.load(reader);
            }
        }
    }

    String get(String key, String defaultValue) {
        return properties.getProperty(key, defaultValue);
    }

    private Path path(String key, String defaultValue) {
        String value = get(key, defaultValue);
        return value.startsWith("~/") ? Path.of(System.getProperty("user.home"), value.substring(2)) : base.resolve(value);
    }

    private Path existing(String key, String defaultValue) {
        Path path = path(key, defaultValue);
        if (!Files.exists(path)) throw new IllegalStateException(path + " doesn't exist, set '" + key + "' in video.properties");
        return path;
    }

    /** server and client directories live here */
    Path work() { return path("work", "tmp/video"); }

    /** x86_64 java for AquesTalk */
    Path intelJava() { return existing("speech.java", "~/Library/Java/JavaVirtualMachines/jdk-25.0.2+10-ms.jdk/Contents/Home/bin/java"); }

    Path speechJar() { return existing("speech.jar", "target/mc-mcp-speech-all.jar"); }

    /** has local.properties with the key for AquesTalk10 */
    Path speechHome() { return existing("speech.home", "~/src/vavi/vavi-speech2"); }

    /** has sudachi/system_full.dic */
    Path speechDictionary() { return existing("speech.dictionary", "~/src/vavi/vavi-speech2/src/test/resources"); }

    /** libraries, assets and meta of minecraft are taken from here */
    Path prism() { return existing("prism", "~/Library/Application Support/PrismLauncher"); }

    Path java() { return existing("java", "~/Library/Application Support/PrismLauncher/java/java-runtime-epsilon/jre.bundle/Contents/Home/bin/java"); }

    Path directorJar() { return existing("director.jar", "director/build/libs/mc-mcp-director-0.0.1+26.3.jar"); }

    String minecraft() { return get("minecraft", "26.3"); }

    String fabricLoader() { return get("fabric.loader", "0.20.1"); }

    String ffmpeg() { return get("ffmpeg", "/opt/homebrew/bin/ffmpeg"); }

    int port() { return Integer.parseInt(get("port", "25670")); }

    int antiAliasing() { return Integer.parseInt(get("antialiasing", "2")); }

    /** integrated loudness of the video [LUFS] */
    String loudness() { return get("loudness", "-20"); }
}
