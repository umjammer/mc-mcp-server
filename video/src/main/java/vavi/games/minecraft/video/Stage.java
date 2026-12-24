/*
 * Copyright (c) 2026 by Naohide Sano, All rights reserved.
 *
 * Programmed by Naohide Sano
 */

package vavi.games.minecraft.video;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import com.google.gson.JsonParser;
import org.cloudburstmc.math.vector.Vector3d;
import org.cloudburstmc.math.vector.Vector3i;
import vavi.games.minecraft.mcp.MinecraftBot;
import vavi.games.minecraft.mcp.PluginLoader;
import vavi.games.minecraft.video.VideoScript.Action;
import vavi.games.minecraft.video.VideoScript.Performer;

import static java.lang.System.getLogger;


/**
 * Plays the script once on a local server while a client with ReplayMod records.
 *
 * @author <a href="mailto:umjammer@gmail.com">Naohide Sano</a> (nsano)
 * @version 0.00 2026-12-24 nsano initial version <br>
 */
class Stage {

    /** ms until a command is seen by the client, measured by slide changes */
    private static final int LATENCY = 150;

    private static final Logger logger = getLogger(Stage.class.getName());

    /** @param start position in the replay [ms] where the video starts */
    record Take(Path replay, int start) {}

    private final Config config;
    private final GameLauncher launcher;
    private final Path directory;
    private final Path log;

    private Process server;
    private OutputStream console;
    private final Map<String, MinecraftBot> bots = new HashMap<>();
    /** what the performers are doing */
    private final Map<String, String> emotes = new HashMap<>();
    private final List<String> problems = java.util.Collections.synchronizedList(new ArrayList<>());

    Stage(Config config, GameLauncher launcher) {
        this.config = config;
        this.launcher = launcher;
        this.directory = config.work().resolve("server");
        this.log = directory.resolve("server.log");
    }

    /** things that didn't go as written in the script, the take is usable though */
    List<String> problems() {
        return problems;
    }

    Take record(Timeline timeline) throws Exception {
        Process client = null;
        try {
            startServer(timeline.script());
            client = launcher.launch(timeline.script(), null, "127.0.0.1:" + config.port());
            Process c = client;
            waitFor("the camera", 90, () -> logContains(GameLauncher.CAMERA + " joined the game"), () -> c.isAlive());
            command("gamemode spectator " + GameLauncher.CAMERA);
            command("tp " + GameLauncher.CAMERA + " 0.5 -28 22.5 180 60"); // chunks around the stage are recorded, itself is out of sight

            for (Map.Entry<String, Performer> e : timeline.script().cast().entrySet()) {
                MinecraftBot bot = new MinecraftBot(PluginLoader.load(config.minecraft()), "127.0.0.1", config.port(), e.getKey());
                bots.put(e.getKey(), bot);
                bot.connect();
                double[] p = e.getValue().position();
                command("gamemode creative " + e.getKey());
                command("clear " + e.getKey());
                command("tp %s %s %s %s 0 0".formatted(e.getKey(), p[0], p[1], p[2]));
            }
            Thread.sleep(5000); // chunks and skins

            long start = System.currentTimeMillis() + 500;
            perform(timeline, start);

            checkCommands();
            for (MinecraftBot bot : bots.values()) bot.disconnect();
            command("kick " + GameLauncher.CAMERA + " cut");
            Path replay = waitForReplay(start, c);
            long recordingStart;
            try (var zip = new java.util.zip.ZipFile(replay.toFile()); InputStream in = zip.getInputStream(zip.getEntry("metaData.json"))) {
                recordingStart = JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject().get("date").getAsLong();
            }
            return new Take(replay, (int) (start - recordingStart) + LATENCY);
        } finally {
            for (MinecraftBot bot : bots.values()) bot.disconnect();
            if (client != null) stop(client);
            if (server != null) {
                if (server.isAlive()) command("stop");
                if (!server.waitFor(20, TimeUnit.SECONDS)) stop(server);
            }
        }
    }

    private void startServer(VideoScript script) throws Exception {
        if (!Files.exists(directory.resolve("eula.txt")) || !Files.readString(directory.resolve("eula.txt")).contains("eula=true")) {
            throw new IllegalStateException("eula is not accepted in " + directory);
        }
        Path emoteDirectory = Files.createDirectories(directory.resolve("emotes"));
        for (String emote : List.of("talk_a", "talk_b", "listen", "point_l", "point_r", "think", "proud", "surprise", "wave", "cheer")) {
            try (InputStream in = Stage.class.getResourceAsStream("/emotes/" + emote + ".json")) {
                Files.write(emoteDirectory.resolve(emote + ".json"), in.readAllBytes());
            }
        }
        server = Processes.start(directory, log, Map.of(),
                List.of(config.java().toString(), "-Xmx2G", "-jar", "fabric-server.jar", "nogui"), ProcessBuilder.Redirect.PIPE);
        console = server.getOutputStream();
        waitFor("the server", 60, () -> logContains("Done ("), server::isAlive);
        for (String rule : List.of("advance_time false", "advance_weather false", "show_advancement_messages false", "send_command_feedback false", "spawn_mobs false")) {
            command("gamerule " + rule);
        }
        command("forceload add -48 -48 47 47");
        Thread.sleep(2000);
        for (String c : script.setup()) command(c);
        Thread.sleep(1000);
    }

    /** command errors are only in the log */
    private void checkCommands() throws IOException {
        Files.readString(log).lines().filter(l -> l.contains("<--[HERE]") || l.contains("Not emote with name"))
                .map(l -> "wrong command: " + l.substring(l.indexOf("System chat: ") + 13)).distinct().forEach(problems::add);
    }

    private synchronized void command(String command) throws IOException {
        console.write((command + "\n").getBytes(StandardCharsets.UTF_8));
        console.flush();
    }

    private boolean logContains(String s) {
        try {
            return Files.readString(log).contains(s);
        } catch (IOException e) {
            return false;
        }
    }

    private static void waitFor(String what, int seconds, BooleanSupplier condition, BooleanSupplier alive) throws InterruptedException {
        long until = System.currentTimeMillis() + seconds * 1000L;
        while (!condition.getAsBoolean()) {
            if (!alive.getAsBoolean()) throw new IllegalStateException("process died while waiting for " + what + ", see client.log and server.log in the work directory");
            if (System.currentTimeMillis() > until) throw new IllegalStateException("timed out waiting for " + what);
            Thread.sleep(200);
        }
    }

    private static void stop(Process process) throws InterruptedException {
        process.destroy();
        if (!process.waitFor(10, TimeUnit.SECONDS)) process.destroyForcibly();
    }

    /** ReplayMod writes the file after the disconnection */
    private Path waitForReplay(long since, Process client) throws Exception {
        Path[] found = new Path[1];
        waitFor("the replay file", 90, () -> {
            try (var files = Files.newDirectoryStream(launcher.replays(), "*.mcpr")) {
                for (Path f : files) if (Files.getLastModifiedTime(f).toMillis() > since) found[0] = f;
            } catch (IOException ignored) {
            }
            return found[0] != null;
        }, client::isAlive);
        for (long size = -1; size != Files.size(found[0]); Thread.sleep(1500)) size = Files.size(found[0]);
        return found[0];
    }

    // ----------------------------------------------------------------------------------------------------------------

    private interface Cue {
        void run() throws Exception;
    }

    private void perform(Timeline timeline, long start) throws Exception {
        try (ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);
             var actors = Executors.newVirtualThreadPerTaskExecutor()) {
            List<double[]> eyes = new ArrayList<>(); // where the camera is for each line
            for (Timeline.Cue cue : timeline.cues()) {
                String camera = cue.line().camera();
                eyes.add(camera != null ? timeline.script().cameras().get(camera).from() : eyes.getLast());
            }
            for (int i = 0; i < timeline.cues().size(); i++) {
                Timeline.Cue cue = timeline.cues().get(i);
                int index = i;
                at(scheduler, start + cue.start(), () -> begin(timeline.script(), cue, index, eyes.get(index)));
                at(scheduler, start + cue.end(), () -> emote(cue.line().who(), "listen"));
                for (Action action : cue.line().actions() != null ? cue.line().actions() : List.<Action>of()) {
                    at(scheduler, start + cue.start() + action.delay(), () -> actors.execute(() -> act(action)));
                }
            }
            for (String name : timeline.script().cast().keySet()) emote(name, "listen");
            Thread.sleep(Math.max(0, start + timeline.duration() + 500 - System.currentTimeMillis()));
            actors.shutdownNow();
        }
    }

    private void at(ScheduledExecutorService scheduler, long time, Cue cue) {
        scheduler.schedule(() -> {
            try {
                cue.run();
            } catch (Exception e) {
                problems.add(e.toString());
                logger.log(Level.WARNING, e.toString(), e);
            }
        }, time - System.currentTimeMillis(), TimeUnit.MILLISECONDS);
    }

    private void begin(VideoScript script, Timeline.Cue cue, int index, double[] eye) throws Exception {
        VideoScript.Line line = cue.line();
        if (line.slide() != null) {
            command("data modify entity @e[tag=screen,limit=1] item.components.\"minecraft:item_model\" set value \"" + GameLauncher.PACK + ":" + line.slide() + "\"");
        }
        String emote = line.emote() != null ? line.emote() : index % 2 == 0 ? "talk_a" : "talk_b";
        emote(line.who(), emote.equals("point") ? script.cast().get(line.who()).point() : emote);
        MinecraftBot speaker = bots.get(line.who());
        speaker.lookAt(Vector3d.from(eye[0], eye[1], eye[2]));
        for (Map.Entry<String, MinecraftBot> e : bots.entrySet()) {
            if (e.getKey().equals(line.who())) continue;
            emote(e.getKey(), line.reaction() != null ? line.reaction() : "listen");
            e.getValue().lookAt(speaker.getPosition().add(0, 1.62, 0));
        }
    }

    private synchronized void emote(String who, String emote) throws IOException {
        if (emote.equals(emotes.put(who, emote))) return;
        command("emotes play " + emote + " " + who + " true");
    }

    private void act(Action action) {
        try {
            if (action.command() != null) command(action.command());
            if (action.bot() == null) return;
            MinecraftBot bot = bots.get(action.bot());
            if (action.move() != null) {
                double[] p = action.move();
                bot.moveToPosition((int) Math.floor(p[0]), (int) Math.floor(p[1]), (int) Math.floor(p[2]), 0.3);
            }
            if (action.jump()) bot.jump();
            if (action.build() != null) {
                command("give " + action.bot() + " " + action.block() + " 64");
                Thread.sleep(300);
                var result = bot.buildBlocks(action.build().stream()
                        .map(b -> new MinecraftBot.Placement(Vector3i.from(b[0], b[1], b[2]), action.block())).toList(), "dirt", 60_000);
                command("clear " + action.bot()); // empty hands
                if (result.remaining() > 0) problems.add(action.bot() + " left " + result.remaining() + " blocks: " + result.problems());
            }
        } catch (InterruptedException e) {
            problems.add(action.bot() + " was still busy at the end");
        } catch (Exception e) {
            problems.add(action.bot() + ": " + e.getMessage());
            logger.log(Level.WARNING, e.toString(), e);
        }
    }
}
