/*
 * Copyright (c) 2026 by Naohide Sano, All rights reserved.
 *
 * Programmed by Naohide Sano
 */

package vavi.games.minecraft.video;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;


/**
 * Puts subtitles and voices on the rendered picture by ffmpeg.
 *
 * @author <a href="mailto:umjammer@gmail.com">Naohide Sano</a> (nsano)
 * @version 0.00 2026-12-24 nsano initial version <br>
 */
class Editor {

    private final Config config;

    Editor(Config config) {
        this.config = config;
    }

    void edit(Timeline timeline, Path picture, Path output) throws IOException, InterruptedException {
        VideoScript script = timeline.script();
        Path directory = Files.createDirectories(config.work().resolve("edit"));

        // subtitles as a slide show
        Path empty = directory.resolve("empty.png");
        Painter.subtitle(null, null, script.width(), script.height(), empty);
        StringBuilder list = new StringBuilder("ffconcat version 1.0\n");
        int time = 0;
        List<Timeline.Cue> cues = timeline.cues();
        for (int i = 0; i < cues.size(); i++) {
            Timeline.Cue cue = cues.get(i);
            Path png = directory.resolve("subtitle%03d.png".formatted(i));
            Painter.subtitle(cue.line().text(), script.cast().get(cue.line().who()).color(), script.width(), script.height(), png);
            time = show(list, empty, time, cue.start());
            // stays until the next one unless there's a long pause
            int next = i + 1 < cues.size() ? cues.get(i + 1).start() : timeline.duration();
            time = show(list, png, time, next - cue.end() <= 600 ? next : cue.end() + 300);
        }
        show(list, empty, time, timeline.duration());
        list.append("file '").append(empty).append("'\n"); // the last duration is ignored without this
        Path subtitles = directory.resolve("subtitles.ffconcat");
        Files.writeString(subtitles, list);

        Path voices = directory.resolve("voices.wav");
        Sound.mix(timeline, voices);
        Path music = directory.resolve("music.wav");
        Sound.music(timeline.duration(), music);

        String seconds = String.format(Locale.ROOT, "%.3f", timeline.duration() / 1000.0);
        String fade = String.format(Locale.ROOT, "%.3f", timeline.duration() / 1000.0 - 2);
        String filter = "[1:v]fps=%d,format=rgba[s];[0:v][s]overlay=0:H-h:format=auto,fade=t=in:d=0.7,fade=t=out:st=%s:d=1.5,format=yuv420p[v];".formatted(script.fps(), fade)
                + "[2:a]volume=-3dB[voice];[3:a]afade=t=out:st=" + fade + ":d=1.8[music];"
                + "[voice][music]amix=inputs=2:normalize=0,loudnorm=I=" + config.loudness() + ":TP=-3:LRA=11,aresample=48000[a]";
        Processes.run("ffmpeg", directory, directory.resolve("ffmpeg.log"), 900,
                config.ffmpeg(), "-y", "-v", "warning", "-i", picture.toString(), "-f", "concat", "-safe", "0", "-i", subtitles.toString(),
                "-i", voices.toString(), "-i", music.toString(),
                "-filter_complex", filter, "-map", "[v]", "-map", "[a]", "-t", seconds,
                "-c:v", "libx264", "-preset", "medium", "-crf", "18", "-c:a", "aac", "-b:a", "192k", "-ac", "2",
                "-metadata", "title=" + script.title(), "-movflags", "+faststart", output.toString());
    }

    private static int show(StringBuilder list, Path png, int from, int to) {
        if (to <= from) return from;
        list.append("file '").append(png).append("'\nduration ").append(String.format(Locale.ROOT, "%.3f", (to - from) / 1000.0)).append('\n');
        return to;
    }
}
