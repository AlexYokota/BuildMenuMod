package BuildMenu.modclass.packet;

import java.util.ArrayList;
import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.client.Client;
import necesse.engine.network.packet.PacketRegionData;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;
import necesse.engine.registries.TileRegistry;
import necesse.entity.Entity;
import necesse.entity.mobs.PlayerMob;
import necesse.inventory.InventoryItem;
import necesse.level.gameTile.GameTile;
import necesse.level.maps.Level;
import necesse.level.maps.regionSystem.Region;

public class PacketBuildMenuTileDeleteRequest extends Packet {

    public final int levelIdentifierHashCode;
    public final int tileX;
    public final int tileY;

    public PacketBuildMenuTileDeleteRequest(byte[] data) {
        super(data);
        PacketReader reader = new PacketReader(this);
        this.levelIdentifierHashCode = reader.getNextInt();
        this.tileX = reader.getNextInt();
        this.tileY = reader.getNextInt();
    }

    public PacketBuildMenuTileDeleteRequest(Level level, int tileX, int tileY) {
        this.levelIdentifierHashCode = level.getIdentifierHashCode();
        this.tileX = tileX;
        this.tileY = tileY;
        PacketWriter writer = new PacketWriter(this);
        writer.putNextInt(this.levelIdentifierHashCode);
        writer.putNextInt(tileX);
        writer.putNextInt(tileY);
    }

    @Override
    public void processServer(NetworkPacket packet, Server server, ServerClient client) {
        Level level = server.world.getLevel(client);
        if (level == null || level.getIdentifierHashCode() != this.levelIdentifierHashCode) {
            return;
        }
        if (!level.tileLayer.isPlayerPlaced(this.tileX, this.tileY)) {
            return;
        }
        GameTile tile = level.getTile(this.tileX, this.tileY);
        if (tile.getID() == TileRegistry.emptyID) {
            return;
        }
        PlayerMob player = client.playerMob;

        ArrayList<InventoryItem> drops = tile.getDroppedItems(level, this.tileX, this.tileY);

        level.startDirtyRegionTracking();

        tile.onDestroyed(level, this.tileX, this.tileY, null, client, null);
        level.tileLayer.setIsPlayerPlaced(this.tileX, this.tileY, false);

        Region region = level.regionManager.getRegionByTile(this.tileX, this.tileY, true);
        level.addDirtyRegion(region);
        level.runDirtyRegionSync();
        level.getServer().network.sendPacket(new PacketRegionData(region), client);

        for (InventoryItem drop : drops) {
            if (drop == null || drop.item == null || drop.getAmount() <= 0) {
                continue;
            }
            player.getInv().addItemsDropRemaining(drop, "buildmenutiledelete", (Entity) player, false, false);
        }
    }

    @Override
    public void processClient(NetworkPacket packet, Client client) {
    }
}