/*
 * Copyright (c) 2026 by Naohide Sano, All rights reserved.
 *
 * Programmed by Naohide Sano
 */

package vavi.games.minecraft.video;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;


/** external programs */
final class Processes {

    private Processes() {}

    static Process start(Path directory, Path log, Map<String, String> environment, List<String> command, ProcessBuilder.Redirect input) throws IOException {
        ProcessBuilder builder = new ProcessBuilder(command).directory(directory.toFile())
                .redirectErrorStream(true).redirectOutput(log.toFile()).redirectInput(input);
        builder.environment().putAll(environment);
        Process process = builder.start();
        Runtime.getRuntime().addShutdownHook(new Thread(process::destroy));
        return process;
    }

    /** waits for the end, @throws IllegalStateException failed */
    static void run(String name, Path directory, Path log, int seconds, String... command) throws IOException, InterruptedException {
        Process process = start(directory, log, Map.of(), List.of(command), ProcessBuilder.Redirect.from(new java.io.File("/dev/null")));
        if (!process.waitFor(seconds, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            throw new IllegalStateException(name + " didn't finish in " + seconds + " s, see " + log);
        }
        if (process.exitValue() != 0) {
            throw new IllegalStateException(name + " failed (" + process.exitValue() + "), see " + log + "\n" + tail(log, 8));
        }
    }

    static String tail(Path log, int lines) throws IOException {
        List<String> all = new String(Files.readAllBytes(log), java.nio.charset.StandardCharsets.UTF_8).lines().toList();
        return String.join("\n", all.subList(Math.max(0, all.size() - lines), all.size()));
    }
}
