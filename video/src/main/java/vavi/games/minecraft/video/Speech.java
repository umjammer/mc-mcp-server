/*
 * Copyright (c) 2026 by Naohide Sano, All rights reserved.
 *
 * Programmed by Naohide Sano
 */

package vavi.games.minecraft.video;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import vavi.games.minecraft.video.VideoScript.Line;
import vavi.games.minecraft.video.VideoScript.Performer;


/**
 * Voices of the lines as 48 kHz mono wav files, only files are written, nothing is played.
 *
 * @author <a href="mailto:umjammer@gmail.com">Naohide Sano</a> (nsano)
 * @version 0.00 2026-12-24 nsano initial version <br>
 */
class Speech {

    static final int RATE = 48000;

    private final Config config;
    private final Path cache;

    Speech(Config config) {
        this.config = config;
        this.cache = config.work().resolve("voice");
    }

    /** @return a wav file for each line */
    List<Path> synthesize(VideoScript script) throws IOException, InterruptedException {
        Files.createDirectories(cache);
        List<Path> result = new ArrayList<>();
        Map<Path, String> raw = new LinkedHashMap<>(); // to be synthesized
        Map<Path, Path> convert = new LinkedHashMap<>();
        Map<Path, Performer> performers = new LinkedHashMap<>();
        for (Line line : script.lines()) {
            Performer p = script.cast().get(line.who());
            String text = readable(line.yomi() != null ? line.yomi() : line.text());
            Path rawFile = cache.resolve(hash(p.voice() + "\t" + text) + ".raw.wav");
            Path file = cache.resolve(hash(p.voice() + "\t" + text + "\t" + p.pitch() + "\t" + p.tempo()) + ".wav");
            result.add(file);
            if (Files.exists(file)) continue;
            if (!Files.exists(rawFile)) raw.put(rawFile, p.voice() + "\t" + rawFile + "\t" + text);
            convert.put(file, rawFile);
            performers.put(file, p);
        }
        if (!raw.isEmpty()) {
            Path list = cache.resolve("list.tsv");
            Files.write(list, raw.values(), StandardCharsets.UTF_8);
            Processes.run("speech", config.speechHome(), config.work().resolve("speech.log"), 300,
                    config.intelJava().toString(), "--enable-native-access=ALL-UNNAMED",
                    "-cp", config.speechJar() + ":" + config.speechDictionary(),
                    "vavi.games.minecraft.speech.TextToWave", list.toString());
        }
        for (Map.Entry<Path, Path> e : convert.entrySet()) {
            Performer p = performers.get(e.getKey());
            // pitch without changing the length, then speed
            String filter = "aresample=%d,asetrate=%d*%s,aresample=%d,atempo=%s".formatted(RATE, RATE, p.pitch(), RATE, p.tempo() / p.pitch());
            Path tmp = e.getKey().resolveSibling("converting.wav");
            Processes.run("ffmpeg", config.work(), config.work().resolve("ffmpeg.log"), 60,
                    config.ffmpeg(), "-y", "-v", "error", "-i", e.getValue().toString(), "-af", filter, "-ac", "1", "-c:a", "pcm_s16le", tmp.toString());
            Files.move(tmp, e.getKey(), StandardCopyOption.REPLACE_EXISTING);
        }
        return result;
    }

    /** AquesTalk refuses symbols it can't pronounce */
    static String readable(String text) {
        return text.replaceAll("[「」『』【】（）()\"]", "").replaceAll("[…‥・\t\r\n]+", "、").replaceAll("、+([。！？])", "$1").replaceAll("、+", "、");
    }

    private static String hash(String s) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)), 0, 10);
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
