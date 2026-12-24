/*
 * Copyright (c) 2026 by Naohide Sano, All rights reserved.
 *
 * Programmed by Naohide Sano
 */

package vavi.games.minecraft.mcp.spi;

import java.util.Set;
import java.util.UUID;


/**
 * Receives what happens in the game, called on the network thread.
 *
 * @author <a href="mailto:umjammer@gmail.com">Naohide Sano</a> (nsano)
 * @version 0.00 2026-12-24 nsano initial version <br>
 */
public interface GameListener {

    void disconnected(String reason, Throwable cause);

    /** joined a dimension (login, respawn, dimension change), all chunks and entities are discarded */
    void dimensionChanged(String name, int minY, int height);

    void gameModeChanged(GameMode gameMode);

    /** {@link GameClient#acceptTeleport} must be called */
    void teleported(int teleportId, double x, double y, double z, float yaw, float pitch, Set<Relative> relatives);

    void healthChanged(float health);

    /** @param sections from the bottom of the dimension */
    void chunkLoaded(int chunkX, int chunkZ, Section[] sections);

    void chunkUnloaded(int chunkX, int chunkZ);

    void blockChanged(int x, int y, int z, int state);

    /** @param item null for empty */
    void slotChanged(int slot, Item item);

    /** @param index 0 .. 8 */
    void hotbarSelected(int index);

    /** @param type entity type in lower case without namespace, e.g. "player" */
    void entityAdded(int id, UUID uuid, String type, double x, double y, double z);

    void entityMoved(int id, double dx, double dy, double dz);

    void entityTeleported(int id, double x, double y, double z, Set<Relative> relatives);

    void entityRemoved(int id);

    void playerNamed(UUID uuid, String name);

    void systemMessage(String message);

    /** @param name null when the server didn't send the display name */
    void playerMessage(UUID sender, String name, String message);
}
