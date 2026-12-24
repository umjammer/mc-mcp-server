/*
 * Copyright (c) 2026 by Naohide Sano, All rights reserved.
 *
 * Programmed by Naohide Sano
 */

package vavi.games.minecraft.speech;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.speech.AudioSegment;
import javax.speech.Engine;
import javax.speech.EngineManager;
import javax.speech.synthesis.SynthesizerMode;
import javax.speech.synthesis.Voice;

import vavi.speech.aquestalk10.jsapi2.AquesTalk10Synthesizer;
import vavi.speech.aquestalk10.jsapi2.AquesTalk10SynthesizerMode;


/**
 * Batch text to wav files by AquesTalk10 (vavi-speech2), never makes a sound.
 * <p>
 * Needs an x86_64 jvm. The working directory must have {@code local.properties} with {@code aquesTalk10DevKey},
 * the classpath must have {@code sudachi/system_full.dic}.
 *
 * @author <a href="mailto:umjammer@gmail.com">Naohide Sano</a> (nsano)
 * @version 0.00 2026-12-24 nsano initial version <br>
 */
public class TextToWave {

    /** @param args 0: list file, each line is "voice \t wav file \t text" */
    public static void main(String[] args) {
        try {
            run(Path.of(args[0]));
            System.exit(0); // the engine leaves a non daemon thread
        } catch (Throwable t) {
            t.printStackTrace();
            System.exit(1);
        }
    }

    private static void run(Path list) throws Exception {
        AquesTalk10Synthesizer synthesizer = (AquesTalk10Synthesizer) EngineManager.createEngine(new AquesTalk10SynthesizerMode());
        // synthesized directly, nothing goes through the speech queue. the null stream is for safety: no audio line is opened
        synthesizer.getAudioManager().setMediaLocator(
                "playback://audio?encoding=pcm&rate=16000&bits=16&channels=1&signed=true&endian=little", OutputStream.nullOutputStream());
        synthesizer.allocate();
        synthesizer.waitEngineState(Engine.ALLOCATED);

        List<String> failures = new ArrayList<>();
        for (String line : Files.readAllLines(list, StandardCharsets.UTF_8)) {
            if (line.isBlank()) continue;
            String[] f = line.split("\t", 3);
            Voice voice = Arrays.stream(((SynthesizerMode) synthesizer.getEngineMode()).getVoices())
                    .filter(v -> v.getName().equals(f[0])).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("no voice " + f[0]));
            synthesizer.getSynthesizerProperties().setVoice(voice);
            // properties are committed asynchronously
            for (int i = 0; i < 100 && !voice.getName().equals(name(synthesizer.getSynthesizerProperties().getVoice())); i++) Thread.sleep(10);

            AudioSegment segment;
            try {
                segment = synthesizer.handleSpeak(0, f[2]);
            } catch (IllegalArgumentException e) { // tell all of them at once
                failures.add(f[2] + "\n" + e.getMessage());
                continue;
            }
            try (InputStream is = segment.openInputStream()) {
                AudioInputStream ais = (AudioInputStream) is;
                byte[] pcm = ais.readAllBytes();
                AudioSystem.write(new AudioInputStream(new ByteArrayInputStream(pcm), ais.getFormat(), pcm.length / ais.getFormat().getFrameSize()),
                        AudioFileFormat.Type.WAVE, Path.of(f[1]).toFile());
            }
            System.out.println("WAVE\t" + f[1]);
        }
        if (!failures.isEmpty()) throw new IllegalArgumentException("not readable:\n" + String.join("\n", failures));
    }

    private static String name(Voice voice) {
        return voice == null ? null : voice.getName();
    }
}
