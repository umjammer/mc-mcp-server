/*
 * Copyright (c) 2026 by Naohide Sano, All rights reserved.
 *
 * Programmed by Naohide Sano
 */

package vavi.games.minecraft.video;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;


/**
 * When each line starts and ends, decided by the length of the voices.
 *
 * @param duration [ms]
 *
 * @author <a href="mailto:umjammer@gmail.com">Naohide Sano</a> (nsano)
 * @version 0.00 2026-12-24 nsano initial version <br>
 */
record Timeline(VideoScript script, List<Cue> cues, int duration) {

    private static final int LEAD_IN = 1500, PAUSE = 300, TAIL = 3000;

    /** @param start [ms], @param end [ms] end of the voice */
    record Cue(VideoScript.Line line, Path voice, int start, int end) {}

    static Timeline of(VideoScript script, List<Path> voices) throws IOException {
        List<Cue> cues = new ArrayList<>();
        int time = LEAD_IN;
        for (int i = 0; i < voices.size(); i++) {
            VideoScript.Line line = script.lines().get(i);
            int length = length(voices.get(i));
            cues.add(new Cue(line, voices.get(i), time, time + length));
            time += length + (line.pause() != null ? line.pause() : PAUSE);
        }
        return new Timeline(script, cues, time + TAIL);
    }

    private static int length(Path wav) throws IOException {
        try {
            AudioFileFormat f = AudioSystem.getAudioFileFormat(wav.toFile());
            return (int) (f.getFrameLength() * 1000L / f.getFormat().getFrameRate());
        } catch (UnsupportedAudioFileException e) {
            throw new IOException(wav.toString(), e);
        }
    }

    /** start of the i-th line, the first shot starts at 0 */
    int shotStart(int i) {
        return i == 0 ? 0 : cues.get(i).start();
    }

    /** camera keyframes, consecutive lines on the same camera are one shot */
    List<Shot> shots() {
        List<Shot> shots = new ArrayList<>();
        int i = 0;
        while (i < cues.size()) {
            String camera = cues.get(i).line().camera();
            int next = i + 1;
            while (next < cues.size() && cues.get(next).line().camera() == null) next++;
            VideoScript.Camera c = script.cameras().get(camera);
            int from = shotStart(i), to = next < cues.size() ? shotStart(next) - 1 : duration;
            shots.add(Shot.of(from, c.from(), c.look()));
            shots.add(Shot.of(to, c.to() != null ? c.to() : c.from(), c.lookTo() != null ? c.lookTo() : c.look()));
            i = next;
        }
        return shots;
    }

    /** @see "vavi.games.minecraft.director.Job.Shot" */
    record Shot(int time, double x, double y, double z, float yaw, float pitch) {

        static Shot of(int time, double[] eye, double[] target) {
            double dx = target[0] - eye[0], dy = target[1] - eye[1], dz = target[2] - eye[2];
            return new Shot(time, eye[0], eye[1], eye[2],
                    (float) ((Math.toDegrees(Math.atan2(-dx, dz)) + 360) % 360), // north is 180, continuous around it
                    (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
        }
    }
}
