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
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;


/**
 * Minecraft client with ReplayMod, Emotecraft and the director mod in its own game directory.
 * <p>
 * It joins offline, and is mute twice: every volume is 0 and OpenAL gets the null driver.
 *
 * @author <a href="mailto:umjammer@gmail.com">Naohide Sano</a> (nsano)
 * @version 0.00 2026-12-24 nsano initial version <br>
 */
class GameLauncher {

    static final String CAMERA = "Camera";
    static final String PACK = "studio";

    private static final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    private final Config config;
    private final Path directory;

    GameLauncher(Config config) {
        this.config = config;
        this.directory = config.work().resolve("client");
    }

    Path replays() {
        return directory.resolve("replay_recordings");
    }

    Path log() {
        return directory.resolve("client.log");
    }

    /** slides and skins as a resource pack, and the settings */
    void prepare(VideoScript script, Path scriptDirectory) throws IOException {
        Path mods = Files.createDirectories(directory.resolve("mods"));
        try (var files = Files.newDirectoryStream(mods, "*.jar")) {
            Set<String> names = new LinkedHashSet<>();
            files.forEach(f -> names.add(f.getFileName().toString().toLowerCase()));
            for (String mod : List.of("replaymod", "emotecraft", "playeranimationlib", "fabric-api")) {
                if (names.stream().noneMatch(n -> n.startsWith(mod))) throw new IllegalStateException(mod + " is not in " + mods);
            }
        }
        Files.copy(config.directorJar(), mods.resolve("mc-mcp-director.jar"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);

        Path pack = directory.resolve("resourcepacks").resolve(PACK);
        Path assets = pack.resolve("assets").resolve(PACK);
        for (String d : List.of("items", "models/item", "textures/item", "textures/entity/player")) Files.createDirectories(assets.resolve(d));
        JsonObject version = JsonParser.parseString(new String(zipEntry(minecraftJar(), "version.json"))).getAsJsonObject().getAsJsonObject("pack_version");
        int format = version.get("resource_major").getAsInt();
        write(pack.resolve("pack.mcmeta"), Map.of("pack", Map.of("description", "mc-mcp-video", "min_format", format, "max_format", format)));
        for (Map.Entry<String, VideoScript.Performer> e : script.cast().entrySet()) {
            Files.copy(scriptDirectory.resolve(e.getValue().skin()), assets.resolve("textures/entity/player/" + e.getKey().toLowerCase() + ".png"),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
        for (Map.Entry<String, VideoScript.Slide> e : script.slides().entrySet()) {
            String name = e.getKey();
            Painter.slide(e.getValue(), scriptDirectory, assets.resolve("textures/item/" + name + ".png"));
            write(assets.resolve("items/" + name + ".json"), Map.of("model", Map.of("type", "minecraft:model", "model", PACK + ":item/" + name)));
            // a panel of 1x1 block, stretched to the aspect ratio by the display entity
            Map<String, Object> face = Map.of("uv", List.of(0, 0, 16, 16), "texture", "#0");
            write(assets.resolve("models/item/" + name + ".json"), Map.of(
                    "textures", Map.of("0", PACK + ":item/" + name, "particle", PACK + ":item/" + name),
                    "elements", List.of(Map.of("from", List.of(0, 0, 7.9), "to", List.of(16, 16, 8.1), "shade", false,
                            "faces", Map.of("north", face, "south", face)))));
        }

        // ReplayMod asks at the start what to do with recordings of a killed client, nobody can answer
        if (Files.exists(replays())) {
            try (var files = Files.newDirectoryStream(replays(), "*.mcpr.tmp")) {
                for (Path f : files) {
                    Files.move(f, Files.createDirectories(config.work().resolve("broken")).resolve(f.getFileName() + "." + System.currentTimeMillis()));
                }
            }
        }

        // merged, minecraft rewrites this file
        Map<String, String> options = new HashMap<>();
        Path file = directory.resolve("options.txt");
        if (Files.exists(file)) {
            for (String line : Files.readAllLines(file)) {
                int colon = line.indexOf(':');
                if (colon > 0) options.put(line.substring(0, colon), line.substring(colon + 1));
            }
        }
        for (String category : List.of("master", "music", "record", "weather", "block", "hostile", "neutral", "player", "ambient", "voice", "ui")) {
            options.put("soundCategory_" + category, "0.0");
        }
        options.putAll(Map.of("narrator", "0", "pauseOnLostFocus", "false", "onboardAccessibility", "false", "skipMultiplayerWarning", "true",
                "joinedFirstServer", "true", "tutorialStep", "none", "renderDistance", "10", "enableVsync", "false"));
        options.put("fov", "-0.5"); // 50 degrees
        options.put("resourcePacks", "[\"vanilla\",\"fabric\",\"file/" + PACK + "\"]");
        Files.write(file, options.entrySet().stream().map(e -> e.getKey() + ":" + e.getValue()).sorted().toList());

        Path replaymod = Files.createDirectories(directory.resolve("config")).resolve("replaymod.json");
        if (!Files.exists(replaymod)) {
            write(replaymod, Map.of("recording", Map.of("recordServer", true, "autoStartRecording", true, "renameDialog", false, "indicator", false)));
        }
    }

    /**
     * @param render null to record
     * @param server host:port to join, null to stay at the title screen
     */
    Process launch(VideoScript script, Map<String, Object> render, String server) throws IOException {
        Map<String, Object> skins = new HashMap<>();
        script.cast().forEach((name, p) -> skins.put(name, Map.of("texture", PACK + ":entity/player/" + name.toLowerCase(), "model", p.model())));
        Map<String, Object> job = new HashMap<>(Map.of("skins", skins));
        if (render != null) job.put("render", render);
        if (server != null) job.put("server", server);
        Path jobFile = directory.resolve("job.json");
        write(jobFile, job);

        JsonObject minecraft = meta("net.minecraft", config.minecraft());
        String lwjgl = minecraft.getAsJsonArray("requires").get(0).getAsJsonObject().get("suggests").getAsString();
        JsonObject loader = meta("net.fabricmc.fabric-loader", config.fabricLoader());
        Set<String> classpath = new LinkedHashSet<>();
        for (JsonObject component : List.of(loader, meta("org.lwjgl3", lwjgl), minecraft)) {
            for (JsonElement library : component.getAsJsonArray("libraries")) {
                if (allowed(library.getAsJsonObject())) classpath.add(library(library.getAsJsonObject()).toString());
            }
        }
        classpath.add(minecraftJar().toString());

        List<String> command = new ArrayList<>(List.of(config.java().toString(), "-XstartOnFirstThread", "-Xmx6G",
                "--enable-native-access=ALL-UNNAMED", "--sun-misc-unsafe-memory-access=allow",
                "-Ddirector.job=" + jobFile, "-Dfabric.skipMcProvider=false",
                "-cp", String.join(":", classpath), loader.get("mainClass").getAsString(),
                "--username", CAMERA, "--uuid", "00000000000000000000000000000000", "--accessToken", "0", "--version", config.minecraft(),
                "--gameDir", directory.toString(), "--assetsDir", config.prism().resolve("assets").toString(),
                "--assetIndex", minecraft.getAsJsonObject("assetIndex").get("id").getAsString(),
                "--width", "1280", "--height", "720"));
        return Processes.start(directory, log(), Map.of("ALSOFT_DRIVERS", "null"), command, ProcessBuilder.Redirect.from(new java.io.File("/dev/null")));
    }

    private JsonObject meta(String uid, String version) throws IOException {
        Path file = config.prism().resolve("meta").resolve(uid).resolve(version + ".json");
        if (!Files.exists(file)) throw new IllegalStateException(uid + " " + version + " is not in Prism Launcher, start an instance with it once");
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }

    private Path minecraftJar() {
        return library("com.mojang:minecraft:" + config.minecraft() + ":client");
    }

    /** Prism Launcher downloads libraries when it starts an instance, its metadata may be newer */
    private Path library(JsonObject library) throws IOException {
        String name = library.get("name").getAsString();
        Path file = library(name);
        if (Files.exists(file)) return file;
        if (!library.has("downloads")) throw new IllegalStateException(name + " is not in Prism Launcher, start an instance with it once");
        JsonObject artifact = library.getAsJsonObject("downloads").getAsJsonObject("artifact");
        Path own = config.work().resolve("libraries").resolve(file.getFileName());
        if (Files.exists(own)) return own;
        Files.createDirectories(own.getParent());
        byte[] jar;
        try (var in = java.net.URI.create(artifact.get("url").getAsString()).toURL().openStream()) {
            jar = in.readAllBytes();
        }
        try {
            String sha1 = java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-1").digest(jar));
            if (!sha1.equals(artifact.get("sha1").getAsString())) throw new IOException("wrong checksum: " + artifact.get("url").getAsString());
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
        Files.write(own, jar);
        return own;
    }

    /** @param name group:artifact:version[:classifier] */
    private Path library(String name) {
        String[] n = name.split(":");
        return config.prism().resolve("libraries").resolve(n[0].replace('.', '/')).resolve(n[1]).resolve(n[2])
                .resolve(n[1] + "-" + n[2] + (n.length > 3 ? "-" + n[3] : "") + ".jar");
    }

    private static boolean allowed(JsonObject library) {
        JsonArray rules = library.getAsJsonArray("rules");
        if (rules == null) return true;
        boolean allowed = false;
        for (JsonElement r : rules) {
            JsonObject rule = r.getAsJsonObject();
            if (!rule.has("os") || rule.getAsJsonObject("os").get("name").getAsString().equals("osx-arm64")) {
                allowed = rule.get("action").getAsString().equals("allow");
            }
        }
        return allowed;
    }

    private static byte[] zipEntry(Path zip, String name) throws IOException {
        try (var file = new java.util.zip.ZipFile(zip.toFile()); var in = file.getInputStream(file.getEntry(name))) {
            return in.readAllBytes();
        }
    }

    private static void write(Path file, Object json) throws IOException {
        Files.writeString(file, gson.toJson(json));
    }
}
