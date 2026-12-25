/*
 * Copyright (c) 2026 by Naohide Sano, All rights reserved.
 *
 * Programmed by Naohide Sano
 */

package vavi.games.minecraft.mcp.spi;

import org.cloudburstmc.math.vector.Vector3i;


/**
 * A connection to a minecraft server, hides the protocol of a minecraft version.
 * <p>
 * Protocol housekeeping (ping, chunk batches, sequence numbers ...) is done by the implementation.
 * Inventory slots are the ones of the player inventory container (0 .. 45).
 *
 * @author <a href="mailto:umjammer@gmail.com">Naohide Sano</a> (nsano)
 * @version 0.00 2026-12-24 nsano initial version <br>
 */
public interface GameClient {

    void connect();

    boolean isConnected();

    void disconnect(String reason);

    /** replies to {@link GameListener#teleported} with the resulting position */
    void acceptTeleport(int teleportId, double x, double y, double z, float yaw, float pitch);

    /** tells the server that the player has finished loading the world */
    void playerLoaded();

    void respawn();

    void move(boolean onGround, double x, double y, double z, float yaw, float pitch);

    void rotate(boolean onGround, float yaw, float pitch);

    void sneak(boolean sneaking);

    /** @param index 0 .. 8 */
    void selectHotbar(int index);

    /** @param index 0 .. 8 */
    void swapWithHotbar(int slot, int index);

    void swapWithOffHand(int slot);

    /** shift + click */
    void quickMove(int slot);

    /**
     * uses the item in the main hand on a block
     * @param cursorX clicked point relative to the block
     */
    void useItemOn(Vector3i block, Direction face, float cursorX, float cursorY, float cursorZ);

    void dig(DigAction action, Vector3i block, Direction face);

    void chat(String message);

    /** @param command without the leading '/' */
    void command(String command);
}
