/*
 * Copyright (c) 2026 by Naohide Sano, All rights reserved.
 *
 * Programmed by Naohide Sano
 */

package vavi.games.minecraft.mcp.spi;


/** block states of a 16x16x16 chunk section, coordinates are relative to the section */
public interface Section {

    /** @return block state id */
    int getBlock(int x, int y, int z);

    void setBlock(int x, int y, int z, int state);
}
