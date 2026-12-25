/*
 * Copyright (c) 2026 by Naohide Sano, All rights reserved.
 *
 * Programmed by Naohide Sano
 */

package vavi.games.minecraft.mcp;

import java.util.Set;

import vavi.games.minecraft.mcp.spi.GameClient;
import vavi.games.minecraft.mcp.spi.GameClientProvider;
import vavi.games.minecraft.mcp.spi.GameListener;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;


/**
 * Plugins are loaded side by side with their own mcprotocollib and game data.
 *
 * @author <a href="mailto:umjammer@gmail.com">Naohide Sano</a> (nsano)
 * @version 0.00 2026-12-24 nsano initial version <br>
 */
class PluginTest {

    static final String CODEC = "org.geysermc.mcprotocollib.protocol.codec.MinecraftCodec";

    /** the protocol version the plugin's mcprotocollib speaks */
    static int protocolVersion(GameClientProvider provider) throws Exception {
        Object codec = provider.getClass().getClassLoader().loadClass(CODEC).getField("CODEC").get(null);
        return (int) codec.getClass().getMethod("getProtocolVersion").invoke(codec);
    }

    @Test
    void isolated() throws Exception {
        GameClientProvider p263 = PluginLoader.load("26.3");
        GameClientProvider p264 = PluginLoader.load("26.4");
        assertEquals("26.3", p263.version());
        assertEquals("26.4", p264.version());
        assertNotSame(p263.getClass().getClassLoader(), p264.getClass().getClassLoader());
        assertEquals(777, protocolVersion(p263));
        assertEquals(778, protocolVersion(p264));
    }

    @Test
    void gameData() {
        GameData d263 = new GameData(PluginLoader.load("26.3"));
        GameData d264 = new GameData(PluginLoader.load("26.4"));
        assertEquals(-1, d263.itemId("snow_bricks"));
        assertTrue(d264.itemId("minecraft:snow_bricks") > 0);
        assertFalse(d263.blockStateCount() == d264.blockStateCount());
        for (GameData d : Set.of(d263, d264)) {
            assertEquals("stone", d.blockName(1));
            assertTrue(d.isAir(0));
            assertEquals(1.5f, d.collisionHeight(d.block("oak_fence").defaultStateId()));
        }
    }

    @Test
    void createClient() {
        for (String version : Set.of("26.3", "26.4")) {
            GameListener listener = (GameListener) java.lang.reflect.Proxy.newProxyInstance(
                    getClass().getClassLoader(), new Class<?>[] {GameListener.class}, (_, _, _) -> null);
            GameClient client = PluginLoader.load(version).create("localhost", 1, "test", 1, listener);
            assertFalse(client.isConnected());
        }
    }

    @Test
    void unknownVersion() {
        assertThrows(IllegalArgumentException.class, () -> PluginLoader.load("1.0"));
        assertThrows(IllegalArgumentException.class, () -> PluginLoader.load("../26.3"));
    }
}
