package BuildMenu.modclass.packet;

import BuildMenu.modclass.sync.BuildMenuStorageSyncManager;
import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.client.Client;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;
import necesse.engine.world.worldData.SettlementsWorldData;
import necesse.level.maps.Level;
import necesse.level.maps.levelData.settlementData.ServerSettlementData;

public class PacketBuildMenuStorageSubscribeRequest extends Packet {

    public final int levelIdentifierHashCode;
    public final int tileX;
    public final int tileY;

    public PacketBuildMenuStorageSubscribeRequest(byte[] data) {
        super(data);
        PacketReader reader = new PacketReader(this);
        this.levelIdentifierHashCode = reader.getNextInt();
        this.tileX = reader.getNextInt();
        this.tileY = reader.getNextInt();
    }

    public PacketBuildMenuStorageSubscribeRequest(Level level, int tileX, int tileY) {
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
            BuildMenuStorageSyncManager.unsubscribe(client);
            return;
        }
        ServerSettlementData settlementData = SettlementsWorldData.getSettlementsData(server)
                .getOrLoadServerDataAtTile(level.getIdentifier(), this.tileX, this.tileY);
        if (settlementData == null) {
            BuildMenuStorageSyncManager.unsubscribe(client);
            return;
        }
        BuildMenuStorageSyncManager.subscribe(client, settlementData);
    }

    @Override
    public void processClient(NetworkPacket packet, Client client) {
    }
}