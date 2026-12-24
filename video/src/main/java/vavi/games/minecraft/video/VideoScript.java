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

import com.google.gson.Gson;


/**
 * What to film (json).
 *
 * @param cast player name to performer
 * @param setup server commands to build the stage, run once before the recording
 * @param cameras name to camera
 * @param slides name to slide, shown on the item_display entity tagged {@code screen}
 *
 * @author <a href="mailto:umjammer@gmail.com">Naohide Sano</a> (nsano)
 * @version 0.00 2026-12-24 nsano initial version <br>
 */
public record VideoScript(String title, int width, int height, int fps, Map<String, Performer> cast,
                          List<String> setup, Map<String, Camera> cameras, Map<String, Slide> slides, List<Line> lines) {

    /**
     * @param name shown in the subtitles
     * @param skin png file, relative to the script
     * @param model wide or slim
     * @param voice AquesTalk10 voice
     * @param pitch voice pitch, 1 is original
     * @param tempo voice speed, 1 is original
     * @param color subtitle outline, e.g. {@code #c02020}
     * @param position x, y, z
     * @param point emote used for "point", depends on which side of the screen the performer is
     */
    public record Performer(String name, String skin, String model, String voice, double pitch, double tempo, String color,
                            double[] position, String point) {}

    /** moves from {@code from} to {@code to} while the shot lasts, @param to nullable, @param lookTo nullable */
    public record Camera(double[] from, double[] look, double[] to, double[] lookTo) {}

    /** every field is nullable, @param image png file, relative to the script */
    public record Slide(String title, List<String> body, List<String> code, String image) {}

    /**
     * nullable except who and text
     * @param yomi what to read when it's different from the text
     * @param emote emote of the speaker while speaking
     * @param reaction emote of the others
     * @param camera keeps the previous one if null
     * @param slide keeps the previous one if null
     * @param pause ms after the line
     * @param actions done when the line starts
     */
    public record Line(String who, String text, String yomi, String emote, String reaction, String camera, String slide,
                       Integer pause, List<Action> actions) {}

    /**
     * one of
     * <ul>
     *  <li>command ... server command</li>
     *  <li>bot + move ... walk to x, y, z</li>
     *  <li>bot + jump</li>
     *  <li>bot + build ... place {@code block} at each of the positions like the MCP tool build-blocks</li>
     * </ul>
     * @param delay ms from the start of the line
     */
    public record Action(int delay, String command, String bot, double[] move, boolean jump, String block, List<int[]> build) {}

    public static VideoScript load(Path file) throws IOException {
        VideoScript script = new Gson().fromJson(Files.readString(file), VideoScript.class);
        for (Line line : script.lines) {
            if (!script.cast.containsKey(line.who)) throw new IllegalArgumentException("unknown performer: " + line.who);
            if (line.camera != null && !script.cameras.containsKey(line.camera)) throw new IllegalArgumentException("unknown camera: " + line.camera);
            if (line.slide != null && !script.slides.containsKey(line.slide)) throw new IllegalArgumentException("unknown slide: " + line.slide);
        }
        if (script.lines.isEmpty() || script.lines.getFirst().camera == null) throw new IllegalArgumentException("the first line needs a camera");
        return script;
    }
}
