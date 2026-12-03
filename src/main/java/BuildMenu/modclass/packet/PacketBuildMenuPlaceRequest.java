package BuildMenu.modclass.packet;

import java.awt.geom.Line2D;
import java.util.ArrayList;
import java.util.List;
import BuildMenu.modclass.tool.BuildMenuPlacementUtil;
import BuildMenu.modclass.tool.BuildMenuPlacementUtil.PlacementResult;
import BuildMenu.modclass.util.BuildMenuCraftUtil;
import BuildMenu.modclass.util.BuildMenuInventoryUtil;
import BuildMenu.modclass.util.BuildMenuRequestDedupUtil;
import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.client.Client;
import necesse.engine.network.gameNetworkData.GNDItemMap;
import necesse.engine.network.packet.PacketPlaceObject;
import necesse.engine.network.packet.PacketPlaceTile;
import necesse.engine.network.packet.PacketPlayerPlaceItem;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;
import necesse.engine.registries.ItemRegistry;
import necesse.engine.util.GameMath;
import necesse.entity.Entity;
import necesse.entity.mobs.PlayerMob;
import necesse.inventory.InventoryItem;
import necesse.inventory.InventoryRange;
import necesse.inventory.item.Item;
import necesse.inventory.item.placeableItem.PlaceableItem;
import necesse.inventory.item.placeableItem.objectItem.ObjectItem;
import necesse.inventory.item.placeableItem.tileItem.TileItem;
import necesse.level.gameTile.GameTile;
import necesse.level.maps.Level;

public class PacketBuildMenuPlaceRequest extends Packet {

    public final long requestID;
    public final int levelIdentifierHashCode;
    public final String itemStringID;
    public final int x;
    public final int y;
    public final int rotation;
    public final boolean noCrafting;

    public PacketBuildMenuPlaceRequest(byte[] data) {
        super(data);
        PacketReader reader = new PacketReader(this);
        this.requestID = reader.getNextLong();
        this.levelIdentifierHashCode = reader.getNextInt();
        this.itemStringID = reader.getNextStringLong();
        this.x = reader.getNextInt();
        this.y = reader.getNextInt();
        this.rotation = reader.getNextByteUnsigned();
        this.noCrafting = reader.getNextBoolean();
    }

    public PacketBuildMenuPlaceRequest(long requestID, Level level, String itemStringID, int x, int y, int rotation, boolean noCrafting) {
        this.requestID = requestID;
        this.levelIdentifierHashCode = level.getIdentifierHashCode();
        this.itemStringID = itemStringID;
        this.x = x;
        this.y = y;
        this.rotation = rotation;
        this.noCrafting = noCrafting;
        PacketWriter writer = new PacketWriter(this);
        writer.putNextLong(requestID);
        writer.putNextInt(this.levelIdentifierHashCode);
        writer.putNextStringLong(itemStringID);
        writer.putNextInt(x);
        writer.putNextInt(y);
        writer.putNextByteUnsigned(rotation);
        writer.putNextBoolean(noCrafting);
    }

    @Override
    public void processServer(NetworkPacket packet, Server server, ServerClient client) {
        if (!BuildMenuRequestDedupUtil.isProcessed(client, this.requestID)) {
            this.handlePlacement(server, client);
            BuildMenuRequestDedupUtil.markProcessed(client, this.requestID, 0L);
        }
        client.sendPacket(new PacketBuildMenuRequestAck(this.requestID));
    }

    private void handlePlacement(Server server, ServerClient client) {
        Level level = server.world.getLevel(client);
        if (level == null || level.getIdentifierHashCode() != this.levelIdentifierHashCode) {
            return;
        }
        Item baseItem = ItemRegistry.getItem(this.itemStringID);
        if (baseItem == null) {
            return;
        }
        InventoryItem item = baseItem.getDefaultItem(null, 1);
        PlayerMob player = client.playerMob;

        if (baseItem instanceof ObjectItem) {
            this.placeObject(level, player, client, (ObjectItem) baseItem, item);
        } else if (baseItem instanceof TileItem) {
            this.placeTile(level, player, client, (TileItem) baseItem, item);
        } else if (baseItem instanceof PlaceableItem) {
            this.placeGeneric(level, player, client, (PlaceableItem) baseItem, item);
        }
    }

    private void placeObject(Level level, PlayerMob player, ServerClient client, ObjectItem objectItem, InventoryItem item) {
        PlacementResult result = BuildMenuPlacementUtil.resolveServerPlacement(objectItem, level, this.x, this.y, item, player, this.rotation);
        if (result == null) {
            return;
        }

        List<InventoryRange> ranges = BuildMenuInventoryUtil.buildAvailabilityRanges(level, player, result.po.tileX, result.po.tileY);
        if (!BuildMenuCraftUtil.tryDeductOneUnit(level, player, objectItem, ranges, this.noCrafting)) {
            return;
        }

        result.po.object.placeObject(level, result.layerID, result.po.tileX, result.po.tileY, result.po.rotation, true);
        level.getServer().network.sendToClientsWithTile(
                new PacketPlaceObject(level, client, result.layerID, result.po.tileX, result.po.tileY,
                        result.po.object.getID(), result.po.rotation, true, true),
                level, result.po.tileX, result.po.tileY);
    }

    private void placeTile(Level level, PlayerMob player, ServerClient client, TileItem tileItem, InventoryItem item) {
        String error = BuildMenu.modclass.tool.BuildMenuTilePlacementUtil.canPlaceIgnoringRange(tileItem, level, this.x, this.y, player, item);
        if (error != null) {
            return;
        }
        int tileX = GameMath.getTileCoordinate(this.x);
        int tileY = GameMath.getTileCoordinate(this.y);
        List<InventoryRange> ranges = BuildMenuInventoryUtil.buildAvailabilityRanges(level, player, tileX, tileY);
        if (!BuildMenuCraftUtil.tryDeductOneUnit(level, player, tileItem, ranges, this.noCrafting)) {
            return;
        }

        GameTile oldTile = level.getTile(tileX, tileY);
        boolean isReplacement = oldTile.getID() != tileItem.getTile().getID()
                && level.tileLayer.isPlayerPlaced(tileX, tileY);
        ArrayList<InventoryItem> refundDrops = isReplacement ? oldTile.getDroppedItems(level, tileX, tileY) : null;

        if (isReplacement) {
            oldTile.onDestroyed(level, tileX, tileY, null, client, null);
        }

        tileItem.getTile().placeTile(level, tileX, tileY, true);
        level.tileLayer.setIsPlayerPlaced(tileX, tileY, true);
        level.getServer().network.sendToClientsWithTile(
                new PacketPlaceTile(level, client, tileItem.tileID, tileX, tileY),
                level, tileX, tileY);

        if (refundDrops != null) {
            for (InventoryItem drop : refundDrops) {
                if (drop == null || drop.item == null || drop.getAmount() <= 0) {
                    continue;
                }
                player.getInv().addItemsDropRemaining(drop, "buildmenutilereplace", (Entity) player, false, false);
            }
        }
    }

    private void placeGeneric(Level level, PlayerMob player, ServerClient client, PlaceableItem placeableItem, InventoryItem item) {
        GNDItemMap mapContent = new GNDItemMap();
        placeableItem.setupAttackMapContent(mapContent, level, this.x, this.y, player, -1, item);

        int tileX = GameMath.getTileCoordinate(this.x);
        int tileY = GameMath.getTileCoordinate(this.y);
        if (player.isServerClient()) {
            level.checkTileAndObjectsHashGNDMap(client, mapContent, tileX, tileY, true);
        }

        Line2D placePositionLine = new Line2D.Double(this.x, this.y, this.x, this.y);
        String error = placeableItem.canPlace(level, this.x, this.y, player, placePositionLine, item, mapContent);
        if (error != null) {
            return;
        }

        List<InventoryRange> ranges = BuildMenuInventoryUtil.buildAvailabilityRanges(level, player, tileX, tileY);
        if (!BuildMenuCraftUtil.tryDeductOneUnit(level, player, placeableItem, ranges, this.noCrafting)) {
            return;
        }

        placeableItem.onPlace(level, this.x, this.y, player, -1, item, mapContent);

        if (placeableItem.shouldSendToOtherClients(level, this.x, this.y, player, item, null, mapContent)) {
            level.getServer().network.sendToClientsWithEntityExcept(
                    new PacketPlayerPlaceItem(level, client, item, this.x, this.y, null, mapContent),
                    client.playerMob, client);
        }
    }

    @Override
    public void processClient(NetworkPacket packet, Client client) {
    }
}