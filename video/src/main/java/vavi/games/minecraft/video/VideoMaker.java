/*
 * Copyright (c) 2026 by Naohide Sano, All rights reserved.
 *
 * Programmed by Naohide Sano
 */

package vavi.games.minecraft.video;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import com.google.gson.Gson;

import static java.lang.System.getLogger;


/**
 * Script to mp4: voice, take, render, edit.
 *
 * @author <a href="mailto:umjammer@gmail.com">Naohide Sano</a> (nsano)
 * @version 0.00 2026-12-24 nsano initial version <br>
 */
public class VideoMaker {

    private static final Logger logger = getLogger(VideoMaker.class.getName());

    private final Config config;
    private final Consumer<String> progress;

    VideoMaker(Config config, Consumer<String> progress) {
        this.config = config;
        this.progress = progress;
    }

    /**
     * @param from step to start from, the results of the former steps are reused: voice, render, edit
     * @return problems in the take
     */
    List<String> make(Path scriptFile, Path output, String from) throws Exception {
        if (!List.of("voice", "render", "edit").contains(from)) throw new IllegalArgumentException("unknown step: " + from);
        scriptFile = scriptFile.toAbsolutePath();
        VideoScript script = VideoScript.load(scriptFile);
        Files.createDirectories(output.toAbsolutePath().getParent());

        progress.accept("voice");
        Timeline timeline = Timeline.of(script, new Speech(config).synthesize(script));
        logger.log(Level.INFO, script.lines().size() + " lines, " + timeline.duration() / 1000 + " s");

        GameLauncher launcher = new GameLauncher(config);
        Path takeFile = config.work().resolve("take.json"), picture = config.work().resolve("picture.mp4");
        List<String> problems = List.of();
        record SavedTake(String replay, int start) {}

        if (!from.equals("edit")) {
            launcher.prepare(script, scriptFile.getParent());
            if (from.equals("voice")) {
                progress.accept("take (" + timeline.duration() / 1000 + " s + start up)");
                Stage stage = new Stage(config, launcher);
                Stage.Take take = stage.record(timeline);
                problems = stage.problems();
                Files.writeString(takeFile, new Gson().toJson(new SavedTake(take.replay().toString(), take.start())));
            }
            SavedTake take = new Gson().fromJson(Files.readString(takeFile), SavedTake.class);

            progress.accept("render");
            Files.deleteIfExists(picture);
            Process client = launcher.launch(script, Map.ofEntries(
                    Map.entry("replay", take.replay()), Map.entry("output", picture.toString()),
                    Map.entry("ffmpeg", config.ffmpeg()),
                    Map.entry("ffmpegArguments", "-y -f rawvideo -pix_fmt bgra -s %WIDTH%x%HEIGHT% -r %FPS% -i - %FILTERS% -an -c:v libx264 -preset veryfast -crf 14 -pix_fmt yuv420p \"%FILENAME%\""),
                    Map.entry("width", script.width()), Map.entry("height", script.height()), Map.entry("fps", script.fps()),
                    Map.entry("antiAliasing", config.antiAliasing()),
                    Map.entry("start", take.start()), Map.entry("duration", timeline.duration()), Map.entry("shots", timeline.shots())), null);
            try {
                if (!client.waitFor(90 + timeline.duration() / 1000 * 10L, TimeUnit.SECONDS)) throw new IllegalStateException("rendering didn't finish, see " + launcher.log());
                if (client.exitValue() != 0 || !Files.exists(picture)) {
                    throw new IllegalStateException("rendering failed, see " + launcher.log() + "\n" + Processes.tail(launcher.log(), 8));
                }
            } finally {
                client.destroy();
            }
        }

        progress.accept("edit");
        new Editor(config).edit(timeline, picture, output.toAbsolutePath());
        return problems;
    }

    /** @param args 0: script, 1: output mp4, 2: step to start from (default: voice), 3: video.properties */
    public static void main(String[] args) throws Exception {
        try {
            Config config = new Config(Path.of(args.length > 3 ? args[3] : "video.properties"));
            long start = System.currentTimeMillis();
            List<String> problems = new VideoMaker(config, step -> System.err.printf("%5.1f s: %s%n", (System.currentTimeMillis() - start) / 1000.0, step))
                    .make(Path.of(args[0]), Path.of(args[1]), args.length > 2 ? args[2] : "voice");
            problems.forEach(p -> System.err.println("problem: " + p));
            System.err.printf("%5.1f s: done, %s%n", (System.currentTimeMillis() - start) / 1000.0, args[1]);
            System.exit(0);
        } catch (Throwable t) {
            t.printStackTrace();
            System.exit(1);
        }
    }
}
