package BuildMenu.modclass.packet;

import java.awt.Point;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Optional;
import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.client.Client;
import necesse.engine.network.packet.PacketRegionData;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;
import necesse.entity.Entity;
import necesse.entity.mobs.PlayerMob;
import necesse.inventory.InventoryItem;
import necesse.level.maps.Level;
import necesse.level.maps.LevelObject;
import necesse.level.maps.multiTile.MultiTile;
import necesse.level.maps.regionSystem.Region;

public class PacketBuildMenuDeleteRequest extends Packet {

    public final int levelIdentifierHashCode;
    public final int layerID;
    public final int tileX;
    public final int tileY;

    public PacketBuildMenuDeleteRequest(byte[] data) {
        super(data);
        PacketReader reader = new PacketReader(this);
        this.levelIdentifierHashCode = reader.getNextInt();
        this.layerID = reader.getNextByteUnsigned();
        this.tileX = reader.getNextInt();
        this.tileY = reader.getNextInt();
    }

    public PacketBuildMenuDeleteRequest(Level level, int layerID, int tileX, int tileY) {
        this.levelIdentifierHashCode = level.getIdentifierHashCode();
        this.layerID = layerID;
        this.tileX = tileX;
        this.tileY = tileY;
        PacketWriter writer = new PacketWriter(this);
        writer.putNextInt(this.levelIdentifierHashCode);
        writer.putNextByteUnsigned(layerID);
        writer.putNextInt(tileX);
        writer.putNextInt(tileY);
    }

    @Override
    public void processServer(NetworkPacket packet, Server server, ServerClient client) {
        Level level = server.world.getLevel(client);
        if (level == null || level.getIdentifierHashCode() != this.levelIdentifierHashCode) {
            return;
        }
        LevelObject picked = new LevelObject(level, this.layerID, this.tileX, this.tileY);
        if (picked.object.getID() == 0) {
            return;
        }
        if (!picked.isPlayerPlaced) {
            return;
        }
        PlayerMob player = client.playerMob;

        MultiTile clickedMultiTile = picked.getMultiTile();
        Optional<Point> masterPos = clickedMultiTile.getMasterTilePos(picked.tileX, picked.tileY);
        int masterTileX = masterPos.isPresent() ? masterPos.get().x : picked.tileX;
        int masterTileY = masterPos.isPresent() ? masterPos.get().y : picked.tileY;
        LevelObject master = (masterTileX == picked.tileX && masterTileY == picked.tileY)
                ? picked
                : new LevelObject(level, this.layerID, masterTileX, masterTileY);

        ArrayList<InventoryItem> drops = master.object.getCombinedDroppedItems(
                level, master.layerID, master.tileX, master.tileY, "buildmenudelete");

        MultiTile masterMultiTile = master.getMultiTile();

        level.startDirtyRegionTracking();

        master.object.onDestroyed(level, master.layerID, master.tileX, master.tileY, null, null, null);

        HashSet<Region> touchedRegions = new HashSet<>();
        touchedRegions.add(level.regionManager.getRegionByTile(master.tileX, master.tileY, true));
        masterMultiTile.streamObjects(master.tileX, master.tileY).forEach(e -> {
            if (e.tileX == master.tileX && e.tileY == master.tileY) {
                return;
            }
            if (master.layerID == 0) {
                level.setObject(e.tileX, e.tileY, 0);
            } else {
                level.objectLayer.setObject(master.layerID, e.tileX, e.tileY, 0);
            }
            touchedRegions.add(level.regionManager.getRegionByTile(e.tileX, e.tileY, true));
        });

        for (Region region : touchedRegions) {
            level.addDirtyRegion(region);
        }
        level.runDirtyRegionSync();
        for (Region region : touchedRegions) {
            level.getServer().network.sendPacket(new PacketRegionData(region), client);
        }

        for (InventoryItem drop : drops) {
            if (drop == null || drop.item == null || drop.getAmount() <= 0) {
                continue;
            }
            player.getInv().addItemsDropRemaining(drop, "buildmenudelete", (Entity) player, false, false);
        }
    }

    @Override
    public void processClient(NetworkPacket packet, Client client) {
    }
}