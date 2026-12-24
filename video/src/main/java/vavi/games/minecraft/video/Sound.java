/*
 * Copyright (c) 2026 by Naohide Sano, All rights reserved.
 *
 * Programmed by Naohide Sano
 */

package vavi.games.minecraft.video;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Path;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;


/**
 * Makes the sound tracks, only files are written, nothing is played.
 *
 * @author <a href="mailto:umjammer@gmail.com">Naohide Sano</a> (nsano)
 * @version 0.00 2026-12-24 nsano initial version <br>
 */
class Sound {

    private static final int RATE = Speech.RATE;

    private Sound() {}

    /** voices at their start time */
    static void mix(Timeline timeline, Path wav) throws IOException {
        float[] track = new float[samples(timeline.duration())];
        for (Timeline.Cue cue : timeline.cues()) {
            try (AudioInputStream in = AudioSystem.getAudioInputStream(cue.voice().toFile())) {
                var voice = ByteBuffer.wrap(in.readAllBytes()).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
                int offset = samples(cue.start());
                for (int i = 0; voice.hasRemaining() && offset + i < track.length; i++) track[offset + i] += voice.get() / 32768f;
            } catch (UnsupportedAudioFileException e) {
                throw new IOException(cue.voice().toString(), e);
            }
        }
        write(track, wav);
    }

    // a simple original loop, note numbers of 8 bars of 8 eighth notes, 0 is a rest

    private static final int[][] CHORDS = {{57, 60, 64}, {53, 57, 60}, {55, 59, 62}, {52, 55, 59}, {53, 57, 60}, {55, 59, 62}, {57, 60, 64}, {57, 60, 64}};
    private static final int[] MELODY = {
            76, 0, 74, 72, 74, 0, 69, 0, 72, 0, 69, 67, 69, 0, 0, 0,
            74, 0, 71, 74, 76, 0, 74, 0, 71, 0, 67, 0, 71, 0, 0, 0,
            72, 0, 69, 72, 77, 0, 76, 0, 74, 0, 71, 74, 79, 0, 76, 0,
            76, 0, 72, 0, 69, 0, 72, 0, 69, 0, 0, 0, 0, 0, 0, 0};

    /** quiet background music */
    static void music(int duration, Path wav) throws IOException {
        float[] track = new float[samples(duration)];
        int eighth = RATE * 60 / 104 / 2;
        for (int n = 0; (long) n * eighth < track.length; n++) {
            int bar = n / 8 % 8;
            int[] chord = CHORDS[bar];
            pluck(track, n * eighth, chord[n % 4 == 3 ? 1 : n % 4], 0.018f, 0.5f);
            if (n % 4 == 0) pluck(track, n * eighth, chord[0] - 12, 0.03f, 0.9f);
            int note = MELODY[n % MELODY.length];
            if (note > 0 && n / 64 % 2 == 1) pluck(track, n * eighth, note, 0.016f, 0.8f); // every other loop
        }
        write(track, wav);
    }

    /** a decaying triangle like tone */
    private static void pluck(float[] track, int offset, int note, float volume, float seconds) {
        double w = 2 * Math.PI * 440 * Math.pow(2, (note - 69) / 12.0) / RATE;
        int length = (int) (RATE * seconds);
        for (int i = 0; i < length && offset + i < track.length; i++) {
            double envelope = Math.min(1, i / 240.0) * Math.exp(-4.0 * i / length) * Math.min(1, (length - i) / 480.0);
            track[offset + i] += (float) (volume * envelope * (Math.sin(w * i) + Math.sin(3 * w * i) / 9 + Math.sin(5 * w * i) / 25));
        }
    }

    private static int samples(int ms) {
        return (int) ((long) ms * RATE / 1000);
    }

    private static void write(float[] track, Path wav) throws IOException {
        ByteBuffer pcm = ByteBuffer.allocate(track.length * 2).order(ByteOrder.LITTLE_ENDIAN);
        for (float f : track) pcm.putShort((short) (Math.clamp(f, -1f, 1f) * 32767));
        AudioSystem.write(new AudioInputStream(new ByteArrayInputStream(pcm.array()), new AudioFormat(RATE, 16, 1, true, false), track.length),
                AudioFileFormat.Type.WAVE, wav.toFile());
    }
}
