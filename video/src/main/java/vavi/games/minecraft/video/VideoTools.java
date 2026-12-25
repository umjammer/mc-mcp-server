/*
 * Copyright (c) 2026 by Naohide Sano, All rights reserved.
 *
 * Programmed by Naohide Sano
 */

package vavi.games.minecraft.video;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import io.modelcontextprotocol.server.McpServer;
import vavi.games.minecraft.mcp.ToolProvider;

import static vavi.games.minecraft.mcp.MinecraftBotMCP.createSchema;
import static vavi.games.minecraft.mcp.MinecraftBotMCP.handler;
import static vavi.games.minecraft.mcp.MinecraftBotMCP.tool;


/**
 * MCP tools {@code create-video} and {@code video-status}.
 *
 * @author <a href="mailto:umjammer@gmail.com">Naohide Sano</a> (nsano)
 * @version 0.00 2026-12-24 nsano initial version <br>
 */
public class VideoTools implements ToolProvider {

    /** one at a time, there is one stage */
    private Thread worker;
    private volatile String status = "No video has been made yet";

    @Override
    public void register(McpServer.AsyncSpecification<?> server) {
        server.toolCall(tool(
                        "create-video",
                        "Create an animation video (mp4): bots perform a script on a local stage, AquesTalk speaks the lines, " +
                                "ReplayMod renders it. It takes longer than the video itself, so this returns at once, ask video-status for the result.", createSchema(Map.of(
                        "script", Map.of("type", "string", "description", "Path of the video script (json)"),
                        "output", Map.of("type", "string", "description", "Path of the mp4 to write"),
                        "from", Map.of("type", "string", "enum", List.of("voice", "render", "edit"), "optional", true,
                                "description", "Reuse the last results before this step: render keeps the take (camera changes), edit keeps the picture too (default: voice, everything)"),
                        "config", Map.of("type", "string", "optional", true, "description", "Path of video.properties (default: in the working directory)")
                ))),
                handler(args -> () -> start(args)));
        server.toolCall(tool(
                        "video-status",
                        "Get the progress or the result of create-video", createSchema(null)),
                handler(args -> () -> status));
    }

    private synchronized String start(Map<String, Object> args) throws Exception {
        if (worker != null && worker.isAlive()) throw new IllegalStateException("Another video is in progress: " + status);
        for (String name : List.of("script", "output")) {
            if (args.get(name) == null) throw new IllegalArgumentException("'" + name + "' is required");
        }
        Path script = Path.of(args.get("script").toString()), output = Path.of(args.get("output").toString());
        if (!Files.exists(script)) throw new IllegalArgumentException(script + " doesn't exist");
        VideoScript.load(script); // fail early
        Config config = new Config(Path.of(args.getOrDefault("config", "video.properties").toString()));
        String from = args.getOrDefault("from", "voice").toString();
        status = "Started";
        worker = Thread.ofPlatform().daemon().name("video").start(() -> {
            try {
                List<String> problems = new VideoMaker(config, step -> status = "In progress: " + step).make(script, output, from);
                status = "Done: " + output.toAbsolutePath() + (problems.isEmpty() ? "" : "\nProblems:\n" + String.join("\n", problems));
            } catch (Throwable t) {
                StringWriter trace = new StringWriter();
                t.printStackTrace(new PrintWriter(trace));
                status = "Failed: " + trace;
            }
        });
        return "Started, ask video-status for the result";
    }
}
