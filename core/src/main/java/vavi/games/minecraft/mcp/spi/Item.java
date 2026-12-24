/*
 * Copyright (c) 2026 by Naohide Sano, All rights reserved.
 *
 * Programmed by Naohide Sano
 */

package vavi.games.minecraft.mcp.spi;


/**
 * an item stack
 *
 * @param id protocol id, the index in the plugin's {@code items.txt}
 */
public record Item(int id, int count) {}
