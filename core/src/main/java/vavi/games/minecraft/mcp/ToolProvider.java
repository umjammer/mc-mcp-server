/*
 * Copyright (c) 2026 by Naohide Sano, All rights reserved.
 *
 * Programmed by Naohide Sano
 */

package vavi.games.minecraft.mcp;

import io.modelcontextprotocol.server.McpServer;


/**
 * Adds MCP tools of another module to the server, found by {@link java.util.ServiceLoader}.
 *
 * @author <a href="mailto:umjammer@gmail.com">Naohide Sano</a> (nsano)
 * @version 0.00 2026-12-24 nsano initial version <br>
 * @see MinecraftBotMCP#tool
 * @see MinecraftBotMCP#createSchema
 * @see MinecraftBotMCP#handler
 */
public interface ToolProvider {

    void register(McpServer.AsyncSpecification<?> server);
}
