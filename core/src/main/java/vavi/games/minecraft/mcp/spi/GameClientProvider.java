/*
 * Copyright (c) 2026 by Naohide Sano, All rights reserved.
 *
 * Programmed by Naohide Sano
 */

package vavi.games.minecraft.mcp.spi;

import java.io.InputStream;


/**
 * Entry point of a plugin that supports one minecraft version, found by {@link java.util.ServiceLoader}.
 *
 * @author <a href="mailto:umjammer@gmail.com">Naohide Sano</a> (nsano)
 * @version 0.00 2026-12-24 nsano initial version <br>
 */
public interface GameClientProvider {

    /** @return minecraft version, e.g. "26.3" */
    String version();

    /**
     * Static game data of the version.
     * @param name {@code blocks.tsv} or {@code items.txt}
     * @return null when not found
     */
    InputStream gameData(String name);

    /**
     * Creates a client which is not connected yet.
     * @param blockStateCount the size of the block state registry
     * @param listener called on the network thread
     */
    GameClient create(String host, int port, String username, int blockStateCount, GameListener listener);
}
