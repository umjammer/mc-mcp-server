/*
 * Copyright (c) 2026 by Naohide Sano, All rights reserved.
 *
 * Programmed by Naohide Sano
 */

package vavi.games.minecraft.mcp.plugin;

import java.io.InputStream;

import org.geysermc.mcprotocollib.protocol.data.game.entity.player.PlayerAction;
import vavi.games.minecraft.mcp.spi.DigAction;
import vavi.games.minecraft.mcp.spi.GameClient;
import vavi.games.minecraft.mcp.spi.GameClientProvider;
import vavi.games.minecraft.mcp.spi.GameListener;


/**
 * The plugin for minecraft 26.4.
 *
 * @author <a href="mailto:umjammer@gmail.com">Naohide Sano</a> (nsano)
 * @version 0.00 2026-12-24 nsano initial version <br>
 */
public class Minecraft264Provider implements GameClientProvider {

    @Override
    public String version() {
        return "26.4";
    }

    @Override
    public InputStream gameData(String name) {
        return Minecraft264Provider.class.getResourceAsStream(name);
    }

    @Override
    public GameClient create(String host, int port, String username, int blockStateCount, GameListener listener) {
        return new ProtocolLibClient(host, port, username, blockStateCount, listener) {
            @Override
            PlayerAction toPlayerAction(DigAction action) {
                return switch (action) {
                    case START -> PlayerAction.START_DESTROY_BLOCK;
                    case STOP -> PlayerAction.STOP_DESTROY_BLOCK;
                    case ABORT -> PlayerAction.ABORT_DESTROY_BLOCK;
                };
            }
        };
    }
}
