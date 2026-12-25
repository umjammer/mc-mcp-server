/*
 * Copyright (c) 2026 by Naohide Sano, All rights reserved.
 *
 * Programmed by Naohide Sano
 */

package vavi.games.minecraft.director;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import com.google.gson.Gson;


/**
 * What this client has to do, written by the studio (mc-mcp-video) as json,
 * the file is given by the system property {@code director.job}.
 *
 * @param skins player name to skin
 * @param server host:port to join (and record), nullable
 * @param render nullable
 */
public record Job(Map<String, Skin> skins, String server, Render render) {

    /** @param texture e.g. {@code studio:entity/player/reimu}, @param model wide or slim */
    public record Skin(String texture, String model) {}

    /** @param time ms from the start of the video */
    public record Shot(int time, double x, double y, double z, float yaw, float pitch) {}

    /**
     * @param start position in the replay [ms] where the video starts
     * @param duration length of the video [ms]
     * @param shots camera keyframes, linearly interpolated. two keyframes 1 ms apart make a cut
     */
    public record Render(String replay, String output, String ffmpeg, String ffmpegArguments,
                         int width, int height, int fps, int antiAliasing, int start, int duration, List<Shot> shots) {}

    private static Job instance;

    public static synchronized Job get() {
        if (instance == null) {
            String file = System.getProperty("director.job");
            try {
                instance = file == null ? new Job(Map.of(), null, null) : new Gson().fromJson(Files.readString(Path.of(file)), Job.class);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return instance;
    }
}
