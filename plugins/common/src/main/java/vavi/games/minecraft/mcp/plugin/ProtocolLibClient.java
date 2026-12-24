/*
 * Copyright (c) 2026 by Naohide Sano, All rights reserved.
 *
 * Programmed by Naohide Sano
 */

package vavi.games.minecraft.mcp.plugin;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.TranslationArgument;
import org.cloudburstmc.math.vector.Vector3d;
import org.cloudburstmc.math.vector.Vector3i;
import org.cloudburstmc.nbt.NbtMap;
import org.geysermc.mcprotocollib.network.ClientSession;
import org.geysermc.mcprotocollib.network.Session;
import org.geysermc.mcprotocollib.network.event.session.DisconnectedEvent;
import org.geysermc.mcprotocollib.network.event.session.SessionAdapter;
import org.geysermc.mcprotocollib.network.factory.ClientNetworkSessionFactory;
import org.geysermc.mcprotocollib.network.packet.Packet;
import org.geysermc.mcprotocollib.protocol.MinecraftProtocol;
import org.geysermc.mcprotocollib.protocol.codec.MinecraftTypes;
import org.geysermc.mcprotocollib.protocol.data.game.ClientCommand;
import org.geysermc.mcprotocollib.protocol.data.game.PlayerListEntry;
import org.geysermc.mcprotocollib.protocol.data.game.RegistryEntry;
import org.geysermc.mcprotocollib.protocol.data.game.chunk.ChunkSection;
import org.geysermc.mcprotocollib.protocol.data.game.entity.player.Hand;
import org.geysermc.mcprotocollib.protocol.data.game.entity.player.HandPreference;
import org.geysermc.mcprotocollib.protocol.data.game.entity.player.PlayerAction;
import org.geysermc.mcprotocollib.protocol.data.game.entity.player.PlayerSpawnInfo;
import org.geysermc.mcprotocollib.protocol.data.game.entity.player.PositionElement;
import org.geysermc.mcprotocollib.protocol.data.game.inventory.ContainerAction;
import org.geysermc.mcprotocollib.protocol.data.game.inventory.ContainerActionType;
import org.geysermc.mcprotocollib.protocol.data.game.inventory.MoveToHotbarAction;
import org.geysermc.mcprotocollib.protocol.data.game.inventory.ShiftClickItemAction;
import org.geysermc.mcprotocollib.protocol.data.game.item.ItemStack;
import org.geysermc.mcprotocollib.protocol.data.game.level.block.BlockChangeEntry;
import org.geysermc.mcprotocollib.protocol.data.game.level.notify.GameEvent;
import org.geysermc.mcprotocollib.protocol.data.game.setting.ChatVisibility;
import org.geysermc.mcprotocollib.protocol.data.game.setting.ParticleStatus;
import org.geysermc.mcprotocollib.protocol.data.game.setting.SkinPart;
import org.geysermc.mcprotocollib.protocol.packet.common.clientbound.ClientboundPingPacket;
import org.geysermc.mcprotocollib.protocol.packet.common.serverbound.ServerboundClientInformationPacket;
import org.geysermc.mcprotocollib.protocol.packet.common.serverbound.ServerboundPongPacket;
import org.geysermc.mcprotocollib.protocol.packet.configuration.clientbound.ClientboundRegistryDataPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.ClientboundLoginPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.ClientboundPlayerChatPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.ClientboundPlayerInfoUpdatePacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.ClientboundRespawnPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.ClientboundSystemChatPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.entity.ClientboundAddEntityPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.entity.ClientboundEntityPositionSyncPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.entity.ClientboundMoveEntityPosPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.entity.ClientboundMoveEntityPosRotPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.entity.ClientboundRemoveEntitiesPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.entity.ClientboundTeleportEntityPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.entity.player.ClientboundPlayerPositionPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.entity.player.ClientboundSetHealthPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.entity.player.ClientboundSetHeldSlotPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.inventory.ClientboundContainerSetContentPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.inventory.ClientboundContainerSetSlotPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.inventory.ClientboundSetPlayerInventoryPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.level.ClientboundBlockUpdatePacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.level.ClientboundChunkBatchFinishedPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.level.ClientboundForgetLevelChunkPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.level.ClientboundGameEventPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.level.ClientboundLevelChunkWithLightPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.level.ClientboundSectionBlocksUpdatePacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.ServerboundChatCommandSignedPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.ServerboundChatPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.ServerboundClientCommandPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.ServerboundClientTickEndPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.ServerboundPlayerLoadedPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.inventory.ServerboundContainerClickPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.level.ServerboundAcceptTeleportationPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.level.ServerboundChunkBatchReceivedPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.level.ServerboundPlayerInputPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.player.ServerboundMovePlayerPosRotPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.player.ServerboundMovePlayerRotPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.player.ServerboundPlayerActionPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.player.ServerboundSetCarriedItemPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.player.ServerboundUseItemOnPacket;
import vavi.games.minecraft.mcp.spi.DigAction;
import vavi.games.minecraft.mcp.spi.Direction;
import vavi.games.minecraft.mcp.spi.GameClient;
import vavi.games.minecraft.mcp.spi.GameListener;
import vavi.games.minecraft.mcp.spi.GameMode;
import vavi.games.minecraft.mcp.spi.Item;
import vavi.games.minecraft.mcp.spi.Relative;
import vavi.games.minecraft.mcp.spi.Section;

import static java.lang.System.getLogger;


/**
 * {@link GameClient} on mcprotocollib (offline mode).
 * <p>
 * This source is shared by the plugins and compiled against the mcprotocollib of each version,
 * what differs between the versions is abstract.
 *
 * @author <a href="mailto:umjammer@gmail.com">Naohide Sano</a> (nsano)
 * @version 0.00 2026-12-24 nsano initial version <br>
 */
abstract class ProtocolLibClient implements GameClient {

    private static final Logger logger = getLogger(ProtocolLibClient.class.getName());

    private static final int INVENTORY_SIZE = 46;
    /** [chunk] */
    private static final int RENDER_DISTANCE = 8;

    private final ClientSession session;
    private final GameListener listener;
    private final int blockStateCount;

    /** [min_y, height] of minecraft:dimension_type registry entries */
    private final List<int[]> dimensionTypes = new ArrayList<>();
    /** size of minecraft:worldgen/biome registry, needed to read the global biome palette */
    private int biomeCount = 64;
    /** height of the current dimension */
    private int height = 384;

    private volatile int inventoryStateId;
    /** block interaction sequence number */
    private final AtomicInteger sequence = new AtomicInteger();

    ProtocolLibClient(String host, int port, String username, int blockStateCount, GameListener listener) {
        this.listener = listener;
        this.blockStateCount = blockStateCount;
        session = ClientNetworkSessionFactory.factory()
                .setRemoteSocketAddress(new InetSocketAddress(host, port))
                .setProtocol(new MinecraftProtocol(username))
                .create();
        session.addListener(new SessionAdapter() {
            @Override
            public void packetReceived(Session session, Packet packet) {
                try {
                    handle(packet);
                } catch (Exception e) {
                    logger.log(Level.WARNING, "error handling " + packet.getClass().getSimpleName(), e);
                }
            }

            @Override
            public void disconnected(DisconnectedEvent event) {
                listener.disconnected(toPlainText(event.getReason()), event.getCause());
            }
        });
    }

    // version dependent

    abstract PlayerAction toPlayerAction(DigAction action);

    // ----------------------------------------------------------------------------------------------------------------
    // packet handling (netty thread)

    private void handle(Packet packet) {
        if (packet instanceof ClientboundRegistryDataPacket p) {
            String registry = p.getRegistry().asString();
            if (registry.equals("minecraft:dimension_type")) {
                dimensionTypes.clear();
                for (RegistryEntry e : p.getEntries()) {
                    NbtMap data = e.getData() instanceof NbtMap m ? m : null;
                    dimensionTypes.add(data != null ? new int[] {data.getInt("min_y", -64), data.getInt("height", 384)} : new int[] {-64, 384});
                }
            } else if (registry.equals("minecraft:worldgen/biome")) {
                biomeCount = p.getEntries().size();
            }
        } else if (packet instanceof ClientboundLoginPacket p) {
            applySpawnInfo(p.getCommonPlayerSpawnInfo());
            // without this the server doesn't tell other players to show the outer skin layer, and sends only the nearest chunks
            send(new ServerboundClientInformationPacket("en_us", RENDER_DISTANCE, ChatVisibility.FULL, true,
                    List.of(SkinPart.VALUES), HandPreference.RIGHT_HAND, false, true, ParticleStatus.MINIMAL));
        } else if (packet instanceof ClientboundRespawnPacket p) {
            applySpawnInfo(p.getCommonPlayerSpawnInfo());
        } else if (packet instanceof ClientboundPlayerPositionPacket p) {
            listener.teleported(p.getId(), p.getPosition().getX(), p.getPosition().getY(), p.getPosition().getZ(),
                    p.getYRot(), p.getXRot(), toRelatives(p.getRelatives()));
        } else if (packet instanceof ClientboundLevelChunkWithLightPacket p) {
            listener.chunkLoaded(p.getX(), p.getZ(), readSections(p.getChunkData()));
        } else if (packet instanceof ClientboundForgetLevelChunkPacket p) {
            listener.chunkUnloaded(p.getX(), p.getZ());
        } else if (packet instanceof ClientboundChunkBatchFinishedPacket) {
            send(new ServerboundChunkBatchReceivedPacket(20));
        } else if (packet instanceof ClientboundBlockUpdatePacket p) {
            blockChanged(p.getEntry());
        } else if (packet instanceof ClientboundSectionBlocksUpdatePacket p) {
            for (BlockChangeEntry e : p.getEntries()) blockChanged(e);
        } else if (packet instanceof ClientboundPingPacket p) {
            send(new ServerboundPongPacket(p.getId()));
        } else if (packet instanceof ClientboundContainerSetContentPacket p) {
            if (p.getContainerId() == 0) {
                for (int i = 0; i < INVENTORY_SIZE && i < p.getItems().length; i++) listener.slotChanged(i, toItem(p.getItems()[i]));
                inventoryStateId = p.getStateId();
            }
        } else if (packet instanceof ClientboundContainerSetSlotPacket p) {
            if (p.getContainerId() == 0 && p.getSlot() >= 0 && p.getSlot() < INVENTORY_SIZE) {
                listener.slotChanged(p.getSlot(), toItem(p.getItem()));
                inventoryStateId = p.getStateId();
            }
        } else if (packet instanceof ClientboundSetPlayerInventoryPacket p) {
            int slot = toContainerSlot(p.getSlot());
            if (slot >= 0) listener.slotChanged(slot, toItem(p.getContents()));
        } else if (packet instanceof ClientboundSetHeldSlotPacket p) {
            listener.hotbarSelected(p.getSlot());
        } else if (packet instanceof ClientboundSetHealthPacket p) {
            listener.healthChanged(p.getHealth());
        } else if (packet instanceof ClientboundGameEventPacket p) {
            if (p.getNotification() == GameEvent.CHANGE_GAME_MODE &&
                    p.getValue() instanceof org.geysermc.mcprotocollib.protocol.data.game.entity.player.GameMode mode) {
                listener.gameModeChanged(GameMode.valueOf(mode.name()));
            }
        } else if (packet instanceof ClientboundAddEntityPacket p) {
            listener.entityAdded(p.getEntityId(), p.getUuid(), p.getType().name().toLowerCase(), p.getX(), p.getY(), p.getZ());
        } else if (packet instanceof ClientboundMoveEntityPosPacket p) {
            if (p.getSteps() == null) {
                listener.entityMoved(p.getEntityId(), p.getMoveX(), p.getMoveY(), p.getMoveZ());
            } else { // each step is relative to the previous one
                p.getSteps().forEach(step -> listener.entityMoved(p.getEntityId(), step.moveX(), step.moveY(), step.moveZ()));
            }
        } else if (packet instanceof ClientboundMoveEntityPosRotPacket p) {
            if (p.getSteps() == null) {
                listener.entityMoved(p.getEntityId(), p.getMoveX(), p.getMoveY(), p.getMoveZ());
            } else { // each step is relative to the previous one
                p.getSteps().forEach(step -> listener.entityMoved(p.getEntityId(), step.moveX(), step.moveY(), step.moveZ()));
            }
        } else if (packet instanceof ClientboundEntityPositionSyncPacket p) {
            if (p.isStepped() && p.getSteps().isEmpty()) return;
            Vector3d end = p.isStepped() ? p.getSteps().getLast().position() : p.getEndPosition();
            listener.entityTeleported(p.getId(), end.getX(), end.getY(), end.getZ(), Set.of());
        } else if (packet instanceof ClientboundTeleportEntityPacket p) {
            listener.entityTeleported(p.getId(), p.getPosition().getX(), p.getPosition().getY(), p.getPosition().getZ(), toRelatives(p.getRelatives()));
        } else if (packet instanceof ClientboundRemoveEntitiesPacket p) {
            for (int id : p.getEntityIds()) listener.entityRemoved(id);
        } else if (packet instanceof ClientboundPlayerInfoUpdatePacket p) {
            for (PlayerListEntry e : p.getEntries()) {
                if (e.getProfile() != null && e.getProfile().getName() != null) {
                    listener.playerNamed(e.getProfileId(), e.getProfile().getName());
                }
            }
        } else if (packet instanceof ClientboundSystemChatPacket p) {
            if (!p.isOverlay()) listener.systemMessage(toPlainText(p.getContent()));
        } else if (packet instanceof ClientboundPlayerChatPacket p) {
            listener.playerMessage(p.getSender(), p.getName() != null ? toPlainText(p.getName()) : null,
                    p.getContent() != null ? p.getContent() : toPlainText(p.getUnsignedContent()));
        }
    }

    private void applySpawnInfo(PlayerSpawnInfo info) {
        int[] dimension = info.getDimension() < dimensionTypes.size() ? dimensionTypes.get(info.getDimension()) : new int[] {-64, 384};
        height = dimension[1];
        listener.gameModeChanged(GameMode.valueOf(info.getGameMode().name()));
        listener.dimensionChanged(info.getWorldName().asString(), dimension[0], dimension[1]);
    }

    private void blockChanged(BlockChangeEntry e) {
        listener.blockChanged(e.getPosition().getX(), e.getPosition().getY(), e.getPosition().getZ(), e.getBlock());
    }

    private record SectionAdapter(ChunkSection section) implements Section {
        @Override public int getBlock(int x, int y, int z) { return section.getBlock(x, y, z); }
        @Override public void setBlock(int x, int y, int z, int state) { section.setBlock(x, y, z, state); }
    }

    private Section[] readSections(byte[] data) {
        ByteBuf buf = Unpooled.wrappedBuffer(data);
        List<Section> sections = new ArrayList<>();
        int count = height >> 4;
        for (int i = 0; i < count && buf.isReadable(); i++) {
            sections.add(new SectionAdapter(MinecraftTypes.readChunkSection(buf, blockStateCount, biomeCount)));
        }
        return sections.toArray(Section[]::new);
    }

    private static Item toItem(ItemStack stack) {
        return stack != null ? new Item(stack.getId(), stack.getAmount()) : null;
    }

    private static Set<Relative> toRelatives(List<PositionElement> elements) {
        Set<Relative> relatives = EnumSet.noneOf(Relative.class);
        if (elements.contains(PositionElement.X)) relatives.add(Relative.X);
        if (elements.contains(PositionElement.Y)) relatives.add(Relative.Y);
        if (elements.contains(PositionElement.Z)) relatives.add(Relative.Z);
        if (elements.contains(PositionElement.Y_ROT)) relatives.add(Relative.YAW);
        if (elements.contains(PositionElement.X_ROT)) relatives.add(Relative.PITCH);
        return relatives;
    }

    /** player inventory index (0-8 hotbar, 9-35 main, 36-39 armor, 40 offhand) to container 0 slot */
    private static int toContainerSlot(int index) {
        if (index >= 0 && index <= 8) return 36 + index;
        if (index >= 9 && index <= 35) return index;
        if (index >= 36 && index <= 39) return 8 - (index - 36);
        if (index == 40) return 45;
        return -1;
    }

    private static String toPlainText(Component component) {
        if (component == null) return "";
        StringBuilder sb = new StringBuilder();
        appendPlainText(component, sb);
        return sb.toString();
    }

    private static void appendPlainText(Component component, StringBuilder sb) {
        if (component instanceof TextComponent t) {
            sb.append(t.content());
        } else if (component instanceof TranslatableComponent t) {
            List<String> args = t.arguments().stream().map(TranslationArgument::asComponent).map(ProtocolLibClient::toPlainText).toList();
            // no language file is bundled, so render known patterns and "key: args" for the rest
            if (t.key().equals("chat.type.text") && args.size() == 2) {
                sb.append('<').append(args.get(0)).append("> ").append(args.get(1));
            } else if (t.key().equals("chat.square_brackets") && args.size() == 1) {
                sb.append('[').append(args.get(0)).append(']');
            } else if (t.fallback() != null) {
                sb.append(t.fallback());
            } else if (args.isEmpty() && t.key().matches("(block|item|entity)\\.minecraft\\.[a-z0-9_]+")) {
                sb.append(t.key().substring(t.key().lastIndexOf('.') + 1));
            } else {
                sb.append(t.key());
                if (!args.isEmpty()) sb.append(": ").append(String.join(", ", args));
            }
        }
        for (Component child : component.children()) appendPlainText(child, sb);
    }

    // ----------------------------------------------------------------------------------------------------------------
    // actions

    private void send(Packet packet) {
        session.send(packet);
    }

    @Override
    public void connect() {
        session.connect(true);
    }

    @Override
    public boolean isConnected() {
        return session.isConnected();
    }

    @Override
    public void disconnect(String reason) {
        session.disconnect(reason);
    }

    @Override
    public void acceptTeleport(int teleportId, double x, double y, double z, float yaw, float pitch) {
        send(new ServerboundAcceptTeleportationPacket(teleportId, x, y, z, yaw, pitch));
    }

    @Override
    public void playerLoaded() {
        send(ServerboundPlayerLoadedPacket.INSTANCE);
    }

    @Override
    public void respawn() {
        send(new ServerboundClientCommandPacket(ClientCommand.PERFORM_RESPAWN));
    }

    @Override
    public void move(boolean onGround, double x, double y, double z, float yaw, float pitch) {
        send(new ServerboundMovePlayerPosRotPacket(onGround, false, x, y, z, yaw, pitch));
        // the server disconnects players who send a 2nd position in a tick, this ends the tick
        send(ServerboundClientTickEndPacket.INSTANCE);
    }

    @Override
    public void rotate(boolean onGround, float yaw, float pitch) {
        send(new ServerboundMovePlayerRotPacket(onGround, false, yaw, pitch));
    }

    @Override
    public void sneak(boolean sneaking) {
        send(new ServerboundPlayerInputPacket(false, false, false, false, false, sneaking, false));
    }

    @Override
    public void selectHotbar(int index) {
        send(new ServerboundSetCarriedItemPacket(index));
    }

    @Override
    public void swapWithHotbar(int slot, int index) {
        click(slot, ContainerActionType.MOVE_TO_HOTBAR_SLOT, MoveToHotbarAction.from(index));
    }

    @Override
    public void swapWithOffHand(int slot) {
        click(slot, ContainerActionType.MOVE_TO_HOTBAR_SLOT, MoveToHotbarAction.OFF_HAND);
    }

    @Override
    public void quickMove(int slot) {
        click(slot, ContainerActionType.SHIFT_CLICK_ITEM, ShiftClickItemAction.LEFT_CLICK);
    }

    private void click(int slot, ContainerActionType type, ContainerAction action) {
        // changed slots are not predicted, the server resyncs the inventory
        send(new ServerboundContainerClickPacket(0, inventoryStateId, slot, type, action, null, Map.of()));
    }

    private static org.geysermc.mcprotocollib.protocol.data.game.entity.object.Direction toDirection(Direction direction) {
        return org.geysermc.mcprotocollib.protocol.data.game.entity.object.Direction.valueOf(direction.name());
    }

    @Override
    public void useItemOn(Vector3i block, Direction face, float cursorX, float cursorY, float cursorZ) {
        send(new ServerboundUseItemOnPacket(block, toDirection(face), Hand.MAIN_HAND, cursorX, cursorY, cursorZ,
                false, false, sequence.incrementAndGet()));
    }

    @Override
    public void dig(DigAction action, Vector3i block, Direction face) {
        send(new ServerboundPlayerActionPacket(toPlayerAction(action), block, toDirection(face), sequence.incrementAndGet()));
    }

    @Override
    public void chat(String message) {
        send(new ServerboundChatPacket(message, System.currentTimeMillis(), 0L, null, 0, new BitSet(20), 0));
    }

    @Override
    public void command(String command) {
        // signed variant with no signatures is accepted for any command from offline profiles
        send(new ServerboundChatCommandSignedPacket(command, System.currentTimeMillis(), 0L, List.of(), 0, new BitSet(20), (byte) 0));
    }
}
