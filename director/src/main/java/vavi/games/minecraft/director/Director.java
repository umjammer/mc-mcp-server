/*
 * Copyright (c) 2026 by Naohide Sano, All rights reserved.
 *
 * Programmed by Naohide Sano
 */

package vavi.games.minecraft.director;

import java.io.File;
import java.nio.file.Path;

import com.replaymod.core.ReplayMod;
import com.replaymod.render.RenderSettings;
import com.replaymod.render.rendering.VideoRenderer;
import com.replaymod.replay.ReplayHandler;
import com.replaymod.replay.ReplayModReplay;
import com.replaymod.simplepathing.InterpolatorType;
import com.replaymod.simplepathing.SPTimeline;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/**
 * Joins the server of the {@link Job} (ReplayMod records it), or renders the replay of the job and quits.
 *
 * @author <a href="mailto:umjammer@gmail.com">Naohide Sano</a> (nsano)
 * @version 0.00 2026-12-24 nsano initial version <br>
 */
public class Director implements ClientModInitializer {

    private static final Logger logger = LoggerFactory.getLogger("director");

    /** ticks to wait at the title screen, ReplayMod tidies up its recordings then and must not find a running one */
    private static final int SETTLE = 60;

    /** the camera is an entity, its position is at the feet */
    private static final double EYE_HEIGHT = 1.62;

    private int ticks;
    private boolean started;

    @Override
    public void onInitializeClient() {
        Job.Render render = Job.get().render();
        String server = Job.get().server();
        if (render == null && server == null) return;
        ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
            if (started || minecraft.gui.overlay() != null || !(minecraft.gui.screen() instanceof TitleScreen)) return;
            if (ticks++ < SETTLE) return;
            started = true;
            if (render == null) {
                ConnectScreen.startConnecting(minecraft.gui.screen(), minecraft, ServerAddress.parseString(server),
                        new ServerData("stage", server, ServerData.Type.OTHER), false, null);
                return;
            }
            // not inside of a tick
            ReplayMod.instance.runLater(() -> {
                int status = 1;
                try {
                    if (render(minecraft, render)) status = 0;
                } catch (Throwable t) {
                    logger.error("rendering failed", t);
                }
                logger.info("DIRECTOR finished, status {}", status);
                Runtime.getRuntime().halt(status); // nothing to save, don't hang on some mod's shutdown
            });
        });
    }

    private static boolean render(Minecraft minecraft, Job.Render job) throws Throwable {
        ReplayModReplay module = ReplayModReplay.instance;
        ReplayHandler handler = module.startReplay(ReplayMod.instance.files.open(Path.of(job.replay())), false, false);
        logger.info("DIRECTOR replay is {} ms", handler.getReplayDuration());
        if (minecraft.level == null) handler.getReplaySender().sendPacketsTill(job.start());
        if (minecraft.level == null) throw new IllegalStateException("no world in the replay");

        SPTimeline timeline = new SPTimeline();
        timeline.setDefaultInterpolatorType(InterpolatorType.LINEAR);
        timeline.addTimeKeyframe(0, job.start());
        timeline.addTimeKeyframe(job.duration(), job.start() + job.duration());
        for (Job.Shot s : job.shots()) {
            timeline.addPositionKeyframe(s.time(), s.x(), s.y() - EYE_HEIGHT, s.z(), s.yaw(), s.pitch(), 0, -1);
        }

        RenderSettings settings = new RenderSettings(
                RenderSettings.RenderMethod.DEFAULT, RenderSettings.EncodingPreset.MP4_CUSTOM,
                job.width(), job.height(), job.fps(), 20 << 20, new File(job.output()),
                false, // name tags
                false, false, false, false, // alpha, stabilize yaw, pitch, roll
                null, // chroma key
                360, 180, false, false, false, // spherical, depth map, camera path
                RenderSettings.AntiAliasing.valueOf(job.antiAliasing() > 1 ? "X" + job.antiAliasing() : "NONE"),
                job.ffmpeg(), job.ffmpegArguments(), false);
        return new VideoRenderer(settings, handler, timeline.getTimeline()).renderVideo();
    }
}
